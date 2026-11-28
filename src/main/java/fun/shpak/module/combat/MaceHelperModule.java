package fun.shpak.module.combat;
import fun.shpak.module.combat.*;
import fun.shpak.module.movement.*;
import fun.shpak.module.render.*;
import fun.shpak.module.player.*;
import fun.shpak.module.misc.*;
import fun.shpak.command.*;
import fun.shpak.config.*;
import fun.shpak.friend.*;
import fun.shpak.lang.*;
import fun.shpak.macro.*;
import fun.shpak.notification.*;
import fun.shpak.manager.rotation.*;
import fun.shpak.rpc.*;
import fun.shpak.setting.*;
import fun.shpak.util.player.ItemActionFeedback;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.util.math.Vec3i;

import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.mixin.ILivingEntity;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.util.player.InventoryClickUtil;

import fun.shpak.util.player.SpecialItemRegistry;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemActionTask;
import fun.shpak.util.player.ItemCooldownTracker;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.util.system.KeyNameUtil;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;

public class MaceHelperModule extends Module {
   public static final MaceHelperModule INSTANCE = new MaceHelperModule();

   public static final int swordSwapDelayTicks = (int)Math.max(1L, Math.round(1.0));

   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Бинд заряда ветра", -1);
   public final BooleanSetting autoTakeMaceSetting = new BooleanSetting("Автоматически брать булаву", true);
   public final BooleanSetting swordAfterHitSetting = new BooleanSetting("Меч после удара", true);
   public final SliderSetting jumpDelaySetting = new SliderSetting("Задержка прыжка", 1.0F, 0.0F, 3.0F, 1.0F);
   public final BooleanSetting maxDamageSetting = new BooleanSetting("Максимальный урон", true);
   public int maceStage = 0;
   public int jumpTicks;
   public int maceChargeTicks;
   public int maceSlotIndex = -1;
   public int swordSlotIndex;
   public int windChargeSlotIndex;
   public int chargeTicks;
   public static boolean maceAttackReady;
   public boolean hasHitTarget;
   public int jumpCounter;
   public boolean chargeActive;
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public int maceDelay;

   public MaceHelperModule() {
      super("MaceHelper", "Автоматическое использование булавы и заряда ветра", Category.COMBAT);
      this.addSettings(this.keybindSetting, this.autoTakeMaceSetting, this.swordAfterHitSetting, this.jumpDelaySetting, this.maxDamageSetting);
   }

   public void notifyWindChargeResult(String inputText, String name) {
      String desc = fun.shpak.util.player.SpecialItemRegistry.formatItemName("заряд ветра", Items.WIND_CHARGE);
      String text = Formatting.RESET.toString();
      AlertTimer.showAlert(Formatting.WHITE + "Предмет " + desc + " " + text + inputText, null);
      AlertTimer.playSound(name);
   }

   public void setMaceStage() {
      this.maceStage = 0;
      this.maceSlotIndex = -1;
      this.swordSlotIndex = 0;
      this.windChargeSlotIndex = 0;
      this.maceChargeTicks = 0;
      this.inventoryGridHelper.clearGrid();
   }

   public void setWindChargeSlotIndex() {
      this.windChargeSlotIndex = 20;
      this.maceStage = 2;
      ItemUsageManager.useItem(ItemActionTask.of("Заряд ветра", itemStack -> itemStack != null && itemStack.isOf(Items.WIND_CHARGE), new ItemActionFeedback() {
         @Override
         public void used(ItemStack itemStack) {
            MaceHelperModule.this.onWindChargeUsed(MaceHelperModule.this.maceStage == 2);
         }

         @Override
         public void missing() {
            MaceHelperModule.this.notifyWindChargeResult(Formatting.RED + "не найден!", "gui_boolean3_disable.wav");
            if (MaceHelperModule.this.maceStage == 2) {
               MaceHelperModule.this.setMaceStage();
            }
         }

         @Override
         public void cooling() {
            MaceHelperModule.this.swapToMace();
            if (MaceHelperModule.this.maceStage == 2) {
               MaceHelperModule.this.setMaceStage();
            }
         }
      }).searchBundle(false).throwDown(true).bypassMove(true).holdAttack(true).cooldownMs(0L));
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         this.checkMaceTarget();
         this.tickMaceDelay();
         if (this.jumpTicks > 0 && --this.jumpTicks == 0) {
            this.jump();
         }

         if (this.maceStage != 0) {
            this.swapBack();
         } else {
            int keyCode = this.keybindSetting.getKeyCode();
            if (keyCode == -1) {
               keyCode = this.getKey();
            }

            int index = IMinecraft.mc.currentScreen == null && keyCode != -1 && KeyNameUtil.isKeyDown(keyCode) ? 1 : 0;
            if (index != 0 && !this.chargeActive) {
               this.chargeActive = true;
               if (this.canSmashAttack()) {
                  return;
               }
            }

            if (index == 0) {
               this.chargeActive = false;
            }
         }
      }
   }

   public void swapBack() {
      switch (this.maceStage) {
         case 1:
            if (--this.swordSlotIndex > 0) {
               return;
            }

            this.setWindChargeSlotIndex();
            break;
         case 2:
            if (--this.windChargeSlotIndex <= 0) {
               this.setMaceStage();
            }
            break;
         case 3:
         case 4:
         default:
            this.setMaceStage();
            break;
         case 5:
            if (ItemUsageManager.isBusy()) {
               return;
            }

            if (!this.autoTakeMaceSetting.get() || InventoryClickUtil.hasItem(Items.MACE)) {
               this.setMaceStage();
               return;
            }

            int computedMaceSlotIndex = InventoryClickUtil.findItemHandlerSlot(Items.MACE);
            if (computedMaceSlotIndex != -1 && computedMaceSlotIndex >= 9) {
               this.maceSlotIndex = computedMaceSlotIndex;
               this.inventoryGridHelper.updateSlots();
               this.maceChargeTicks = 1;
               this.maceStage = 6;
               break;
            }

            if (computedMaceSlotIndex != -1) {
               InventoryClickUtil.clickSlot(computedMaceSlotIndex);
            }

            this.setMaceStage();
            return;
         case 6:
            if (--this.maceChargeTicks > 0) {
               return;
            }

            InventoryClickUtil.quickMoveSlot(this.maceSlotIndex);
            this.inventoryGridHelper.clearGrid();
            this.setMaceStage();
      }
   }

   public void tickMaceDelay() {
      if (this.maceDelay > 0) {
         if (this.maceDelay > 1) {
            this.maceDelay--;
         } else if (this.maceStage == 0 && !ItemUsageManager.isBusy()) {
            this.maceDelay = 0;
            int slot = InventoryClickUtil.findSlot(itemStack -> itemStack.isIn(ItemTags.SWORDS));
            if (slot != -1) {
               if (InventoryClickUtil.isValidHotbarSlot(slot)) {
                  InventoryClickUtil.clickSlot(slot);
               } else {
                  InventoryClickUtil.quickMoveSlot(slot);
               }
            }
         }
      }
   }

   public boolean isMaximumDamageEnabled() {
      return this.maxDamageSetting.get();
   }

   public boolean isSmashReady() {
      Box playerBox = IMinecraft.mc.player.getBoundingBox();
      Box spaceAboveBox = new Box(playerBox.minX, playerBox.maxY, playerBox.minZ, playerBox.maxX, playerBox.maxY + 2.0, playerBox.maxZ);
      return !IMinecraft.mc.world.isSpaceEmpty(IMinecraft.mc.player, spaceAboveBox);
   }

   public void resetMaceState() {
      if (this.maceStage == 2) {
         ItemUsageManager.cancelCurrentTask();
      }

      this.chargeTicks = 0;
      this.jumpTicks = 0;
      this.maceDelay = 0;
      this.resetMaceAttack();
      this.setMaceStage();
   }

   public void swapToMace() {
      float amount = InterfaceModule.interfaceModule != null && InterfaceModule.interfaceModule.getCooldownOverlay() != null
         ? InterfaceModule.interfaceModule.getCooldownOverlay().getRemainingCooldownSeconds(Items.WIND_CHARGE)
         : -1.0F;
      Object object = amount > 0.0F ? "в кулдауне еще " + ItemCooldownTracker.formatDurationDescription(amount) : "в кулдауне";
      this.notifyWindChargeResult(Formatting.YELLOW.toString() + object, "gui_boolean3_disable.wav");
   }

   @EventHandler
   public void onEntityHit(EventEntityHit event) {
      if (IMinecraft.mc.player != null) {
         if (this.swordAfterHitSetting.get()) {
            if (InventoryClickUtil.hasItem(Items.MACE)) {
               boolean computedEnabled = AttackAuraModule.INSTANCE.isEnabled();
               boolean firstEnabled = TriggerBotModule.INSTANCE.isEnabled();
               if (computedEnabled || firstEnabled) {
                  this.maceDelay = 3;
               }
            }
         }
      }
   }

   public void onWindChargeUsed(boolean inputEnabled) {
      this.notifyWindChargeResult(Formatting.GREEN + "успешно использован!", "gui_boolean3_enable.wav");
      maceAttackReady = true;
      this.hasHitTarget = false;
      this.jumpCounter = 20;
      if (inputEnabled) {
         this.jumpTicks = (int)this.jumpDelaySetting.getNumberValue().floatValue();
         if (this.jumpTicks <= 0) {
            this.jump();
         }

         this.windChargeSlotIndex = 0;
         this.maceStage = 5;
      }
   }

   public void checkMaceTarget() {
      if (maceAttackReady) {
         if (!IMinecraft.mc.player.isOnGround()) {
            this.hasHitTarget = true;
         } else {
            if (this.hasHitTarget || --this.jumpCounter <= 0) {
               this.resetMaceAttack();
            }
         }
      }
   }

   public void resetMaceAttack() {
      maceAttackReady = false;
      this.hasHitTarget = false;
      this.jumpCounter = 0;
   }

   public void jump() {
      if (IMinecraft.mc.player.isOnGround()) {
         ((ILivingEntity)IMinecraft.mc.player).setJumpingCooldown(0);
         this.chargeTicks = Math.max(this.chargeTicks, 1);
      }
   }

   @EventHandler(priority = -200)
   public void onMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null) {
         if (this.maceStage == 1 || this.maceStage == 2 || this.maceStage == 6) {
            IMinecraft.mc.player.setSprinting(false);
            movementInput.setForward(0.0F);
            movementInput.setStrafe(0.0F);
            movementInput.setSneak(false);
            movementInput.setJump(false);
         }

         if (this.chargeTicks > 0) {
            this.chargeTicks--;
            movementInput.setJump(true);
         }
      }
   }

   public boolean canSmashAttack() {
      if (ItemUsageManager.isBusy()) {
         return false;
      } else if (this.isSmashReady()) {
         AlertTimer.showAlert(Formatting.RED + "Прыжок запрещен", null);
         AlertTimer.playSound("gui_boolean3_disable.wav");
         return false;
      } else if (IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(new ItemStack(Items.WIND_CHARGE))) {
         this.swapToMace();
         return false;
      } else if (!InventoryClickUtil.hasItem(Items.WIND_CHARGE) && InventoryClickUtil.findItemHandlerSlot(Items.WIND_CHARGE) == -1) {
         this.notifyWindChargeResult(Formatting.RED + "не найден!", "gui_boolean3_disable.wav");
         return false;
      } else {
         this.swordSlotIndex = swordSwapDelayTicks;
         this.maceStage = 1;
         return true;
      }
   }

   @Override
   public void onDisable() {
      this.resetMaceState();
      super.onDisable();
   }

   public static boolean isOnGround() {
      return maceAttackReady;
   }

}
