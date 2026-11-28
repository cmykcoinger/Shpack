package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.util.system.KeyNameUtil;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.item.Items;

public class AutoExpModule extends Module {
   public static final AutoExpModule INSTANCE = new AutoExpModule();

   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Опыт под себя", -1);
   public int expStage = 0;
   public int throwTicks;
   public int previousExpSlot = -1;
   public int expSlot = -1;
   public int bottleSlot = -1;
   public int heldItemSlot = -1;
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();

   public AutoExpModule() {
      super("AutoExp", "Бросок пузырьков опыта под себя (silent pitch)", Category.PLAYER);
      this.addSettings(this.keybindSetting);
   }

   public boolean canThrowExperience() {
      if (IMinecraft.mc.player.isOnGround() && !IMinecraft.mc.player.isSprinting() && !ItemUsageManager.isOnGround()) {
         return --this.throwTicks <= 0;
      }

      this.throwTicks = 2;
      return false;
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         int keyCode = this.keybindSetting.getKeyCode() != -1 ? this.keybindSetting.getKeyCode() : this.getKey();
         int index = IMinecraft.mc.currentScreen == null && keyCode != -1 && KeyNameUtil.isKeyDown(keyCode) ? 1 : 0;
         switch (this.expStage) {
            case 0:
               if (index != 0) {
                  this.equipExp();
               }
               break;
            case 1:
               IMinecraft.mc.player.setSprinting(false);
               if (index == 0) {
                  this.previousExpSlot = -1;
                  this.inventoryGridHelper.clearGrid();
                  this.expStage = 0;
                  return;
               }

               if (!this.canThrowExperience()) {
                  return;
               }

               InventoryClickUtil.swapSlots(this.previousExpSlot, this.expSlot);
               if (this.expSlot != this.bottleSlot) {
                  InventoryClickUtil.swapToHotbar(this.expSlot);
               }

               this.inventoryGridHelper.clearGrid();
               this.expStage = 2;
               break;
            case 2:
               if (index == 0 || !InventoryClickUtil.hasItem(Items.EXPERIENCE_BOTTLE)) {
                  this.finishExp();
                  return;
               }

               ItemUsageManager.flushPendingUse();
               break;
            case 3:
               IMinecraft.mc.player.setSprinting(false);
               if (!this.canThrowExperience()) {
                  return;
               }

               if (this.expSlot != this.bottleSlot) {
                  InventoryClickUtil.swapToHotbar(this.bottleSlot);
               }

               InventoryClickUtil.swapSlots(this.previousExpSlot, this.expSlot);
               this.previousExpSlot = -1;
               this.inventoryGridHelper.clearGrid();
               this.expStage = 0;
               if (index != 0) {
                  this.equipExp();
               } else {
                  this.restoreHeldItem();
               }
         }
      }
   }

   public void finishExp() {
      if (this.previousExpSlot != -1) {
         this.inventoryGridHelper.updateSlots();
         this.throwTicks = 2;
         this.expStage = 3;
      } else {
         this.restoreHeldItem();
         this.expStage = 0;
      }
   }

   public void restoreHeldItem() {
      if (this.heldItemSlot != -1) {
         InventoryClickUtil.clickSlot(this.heldItemSlot);
         this.heldItemSlot = -1;
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput event) {
      if (IMinecraft.mc.player != null && (this.expStage == 1 || this.expStage == 3)) {
         IMinecraft.mc.player.setSprinting(false);
         event.setForward(0.0F);
         event.setStrafe(0.0F);
         event.setJump(false);
         event.setSneak(false);
      }
   }

   public void equipExp() {
      if (!ItemUsageManager.isBusy()) {
         if (InventoryClickUtil.hasItem(Items.EXPERIENCE_BOTTLE)) {
            this.previousExpSlot = -1;
            this.expStage = 2;
         } else {
            int computedPreviousExpSlot = InventoryClickUtil.findItemHandlerSlot(Items.EXPERIENCE_BOTTLE);
            if (computedPreviousExpSlot != -1) {
               if (InventoryClickUtil.isValidHotbarSlot(computedPreviousExpSlot)) {
                  if (this.heldItemSlot == -1) {
                     this.heldItemSlot = InventoryClickUtil.findEmptySlot();
                  }

                  InventoryClickUtil.clickSlot(computedPreviousExpSlot);
                  this.expStage = 2;
               } else {
                  this.previousExpSlot = computedPreviousExpSlot;
                  this.bottleSlot = InventoryClickUtil.findEmptySlot();
                  this.expSlot = ItemUsageManager.isSpookyTimeAlias() ? ItemUsageManager.getAdjacentHotbarSlot(this.bottleSlot) : this.bottleSlot;
                  this.inventoryGridHelper.updateSlots();
                  this.throwTicks = 2;
                  this.expStage = 1;
               }
            }
         }
      }
   }

   @Override
   public void onDisable() {
      if (this.previousExpSlot != -1 && this.expStage != 1) {
         if (this.expSlot != this.bottleSlot) {
            InventoryClickUtil.swapToHotbar(this.bottleSlot);
         }

         InventoryClickUtil.swapSlots(this.previousExpSlot, this.expSlot);
      }

      this.previousExpSlot = -1;
      this.restoreHeldItem();
      this.expStage = 0;
      this.throwTicks = 0;
      this.inventoryGridHelper.clearGrid();
      super.onDisable();
   }

   public static boolean isActive() {
      return INSTANCE.isEnabled() && INSTANCE.expStage != 0;
   }
}
