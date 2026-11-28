package fun.shpak.module.misc;
import fun.shpak.util.player.ItemActionFeedback;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.combat.AutoSwapModule;
import fun.shpak.util.player.ArmorEvaluationUtil;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.util.system.TextFormatParser;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemActionTask;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket.Mode;
import net.minecraft.screen.slot.SlotActionType;

public class ElytraSwapModule extends Module {
   public static final ElytraSwapModule INSTANCE = new ElytraSwapModule();
   public final fun.shpak.setting.KeybindSetting elytraKeybind = new fun.shpak.setting.KeybindSetting("Бинд элитры", -1);
   public final fun.shpak.setting.KeybindSetting chestplateKeybind = new fun.shpak.setting.KeybindSetting("Бинд фейерверка", -1);
   public final BooleanSetting preferChestplateSetting = new BooleanSetting("Брать из мешка", true);
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public int swapTicks;
   public int elytraSlot;
   public int chestplateSlot = -1;
   public boolean swapInProgress;
   public int swapCooldownTicks;
   public int equipDelay;

   public ElytraSwapModule() {
      super("ElytraSwap", "Автоматический свап элитр", Category.MISC);
      this.addSettings(this.elytraKeybind, this.chestplateKeybind, this.preferChestplateSetting);
   }

   public void resetState() {
      this.chestplateSlot = -1;
      this.swapInProgress = false;
      this.swapTicks = 0;
      this.elytraSlot = 0;
      this.swapCooldownTicks = 0;
      this.equipDelay = 0;
      this.inventoryGridHelper.clearGrid();
   }

   public void performSwap() {
      if (this.chestplateSlot != -1 && IMinecraft.mc.player != null) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(this.chestplateSlot);
         String text = AutoSwapModule.getFormattedItemName(inventory);
         if (text.isEmpty()) {
            text = !inventory.isEmpty() ? inventory.getName().getString() : "Предмет";
         }

         boolean of = inventory.isOf(Items.ELYTRA);
         this.swapSlot(this.chestplateSlot);
         if (of) {
            this.swapCooldownTicks = 2;
            this.equipDelay = 0;
         }

         String computedText = TextFormatParser.resetColorTag();
         AlertTimer.sendAlert(text + " " + computedText + "успешно свапнут!");
         this.chestplateSlot = -1;
      }
   }

   public void swapChestplate() {
      boolean equippedStack = IMinecraft.mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
      int computedChestplateSlot = equippedStack ? this.findBestChestplateSlot() : this.findBestElytraSlot();
      if (computedChestplateSlot == -1) {
         AlertTimer.sendAlert(equippedStack ? "Нагрудник не найден!" : "Элитра не найдена!");
      } else {
         this.chestplateSlot = computedChestplateSlot;
         if (this.isStationary()) {
            this.performSwap();
            this.elytraSlot = 2;
         } else {
            this.inventoryGridHelper.updateSlots();
            this.swapTicks = 2;
            this.elytraSlot = 2;
         }
      }
   }

   public int findBestChestplateSlot() {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      int bestChestplateSlot = -1;
      double amount = -1.0;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (!inventory.isEmpty() && !inventory.isOf(Items.ELYTRA)) {
            int chestplateTier = this.getChestplateTier(inventory.getItem());
            if (chestplateTier > 0) {
               int enchantmentLevel = ArmorEvaluationUtil.getEnchantmentLevel(inventory, Enchantments.PROTECTION);
               int computedEnchantmentLevel = ArmorEvaluationUtil.getEnchantmentLevel(inventory, Enchantments.UNBREAKING);
               int firstEnchantmentLevel = ArmorEvaluationUtil.getEnchantmentLevel(inventory, Enchantments.MENDING);
               int maxDamage = inventory.getMaxDamage();
               int damage = inventory.getDamage();
               double computedAmount = maxDamage == 0 ? 1.0 : (double)(maxDamage - damage) / maxDamage;
               double firstAmount = chestplateTier * 10000.0 + enchantmentLevel * 100.0 + computedEnchantmentLevel * 10.0 + (firstEnchantmentLevel > 0 ? 5.0 : 0.0) + computedAmount * 10.0;
               if (firstAmount > amount) {
                  amount = firstAmount;
                  bestChestplateSlot = index;
               }
            }
         }
      }

      return bestChestplateSlot;
   }

   public int findBestElytraSlot() {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      int bestElytraSlot = -1;
      double amount = -1.0;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (inventory.isOf(Items.ELYTRA) && this.isUsableElytra(inventory)) {
            int enchantmentLevel = ArmorEvaluationUtil.getEnchantmentLevel(inventory, Enchantments.UNBREAKING);
            int computedEnchantmentLevel = ArmorEvaluationUtil.getEnchantmentLevel(inventory, Enchantments.MENDING);
            int maxDamage = inventory.getMaxDamage();
            int damage = inventory.getDamage();
            double computedAmount = maxDamage == 0 ? 1.0 : (double)(maxDamage - damage) / maxDamage;
            double firstAmount = enchantmentLevel * 10.0 + (computedEnchantmentLevel > 0 ? 5.0 : 0.0) + computedAmount * 10.0;
            if (firstAmount > amount) {
               amount = firstAmount;
               bestElytraSlot = index;
            }
         }
      }

      return bestElytraSlot;
   }

   public void swapSlot(int index) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         ItemStack equippedStack = IMinecraft.mc.player.getEquippedStack(EquipmentSlot.CHEST);
         int computedIndex = InventoryClickUtil.toScreenSlot(index);
         if (equippedStack.isEmpty()) {
            IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 0, SlotActionType.QUICK_MOVE, IMinecraft.mc.player);
         } else if (index < 9) {
            IMinecraft.mc.interactionManager.clickSlot(0, 6, index, SlotActionType.SWAP, IMinecraft.mc.player);
         } else {
            IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
            IMinecraft.mc.interactionManager.clickSlot(0, 6, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
            IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
         }

         if (IMinecraft.mc.player.networkHandler != null) {
            IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
         }
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (this.swapTicks > 0 && IMinecraft.mc.player != null) {
         IMinecraft.mc.player.setSprinting(false);
         movementInput.setForward(0.0F);
         movementInput.setStrafe(0.0F);
         movementInput.setJump(false);
         movementInput.setSneak(false);
      }
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.currentScreen == null && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getKeyCode() == this.elytraKeybind.getKeyCode() && this.elytraSlot == 0) {
            this.swapInProgress = true;
         }

         if (event.getKeyCode() == this.chestplateKeybind.getKeyCode()) {
            this.useFirework();
         }
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.elytraSlot > 0) {
            this.elytraSlot--;
         }

         if (this.equipDelay > 0 && --this.equipDelay == 0) {
            IMinecraft.mc.player.networkHandler.sendChatCommand("speed 10");
         }

         if (this.swapCooldownTicks > 0 && --this.swapCooldownTicks == 0) {
            IMinecraft.mc.player.networkHandler.sendChatCommand("fly");
            this.equipDelay = 1;
         }

         if (this.swapTicks > 0) {
            IMinecraft.mc.player.setSprinting(false);
            this.swapTicks--;
            if (this.swapTicks == 1) {
               this.performSwap();
            }

            if (this.swapTicks == 0) {
               this.inventoryGridHelper.clearGrid();
            }
         } else {
            if (this.swapInProgress && this.chestplateSlot == -1) {
               this.swapInProgress = false;
               this.swapChestplate();
            }
         }
      }
   }

   public boolean isStationary() {
      if (IMinecraft.mc.player == null) {
         return false;
      }

      double velocitySq = IMinecraft.mc.player.getVelocity().x * IMinecraft.mc.player.getVelocity().x
         + IMinecraft.mc.player.getVelocity().z * IMinecraft.mc.player.getVelocity().z;
      return velocitySq < 5.0E-4
         && IMinecraft.mc.player.input.movementForward == 0.0F
         && IMinecraft.mc.player.input.movementSideways == 0.0F
         && !IMinecraft.mc.player.isSprinting();
   }

   public boolean isUsableElytra(ItemStack itemStack) {
      return !itemStack.isEmpty() && itemStack.getDamage() < itemStack.getMaxDamage() - 1;
   }

   public void useFirework() {
      if (IMinecraft.mc.player != null && !ItemUsageManager.isBusy()) {
         if (!IMinecraft.mc.player.isGliding()) {
            ItemStack equippedStack = IMinecraft.mc.player.getEquippedStack(EquipmentSlot.CHEST);
            if (!equippedStack.isOf(Items.ELYTRA) || !this.isUsableElytra(equippedStack) || IMinecraft.mc.player.isOnGround()) {
               return;
            }

            IMinecraft.mc.player.startGliding();
            IMinecraft.mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(IMinecraft.mc.player, Mode.START_FALL_FLYING));
         }

         ItemUsageManager.useItem(ItemActionTask.of("Фейерверк", itemStack -> itemStack != null && itemStack.isOf(Items.FIREWORK_ROCKET), new ItemActionFeedback() {
            @Override
            public void used(ItemStack itemStack) {
               String text = itemStack != null && !itemStack.isEmpty() ? AutoSwapModule.getFormattedItemName(itemStack) : "Фейерверк";
               if (text.isEmpty()) {
                  text = "Фейерверк";
               }

               AlertTimer.showAlert(text + " " + TextFormatParser.resetColorTag() + "успешно использован!", null);
               AlertTimer.playSound("gui_boolean3_enable.wav");
            }

            @Override
            public void missing() {
               AlertTimer.showAlert("Фейерверк не найден!", null);
               AlertTimer.playSound("gui_boolean3_disable.wav");
            }

            @Override
            public void noSpace() {
               AlertTimer.showAlert("Мешок: " + TextFormatParser.resetColorTag() + "нет свободного слота под предмет из мешка", null);
               AlertTimer.playSound("gui_boolean3_disable.wav");
            }
         }).searchBundle(this.preferChestplateSetting.get()).bypassMove(true).cooldownMs(100L));
      }
   }

   public int getChestplateTier(Item item) {
      if (item == Items.NETHERITE_CHESTPLATE) {
         return 6;
      } else if (item == Items.DIAMOND_CHESTPLATE) {
         return 5;
      } else if (item == Items.IRON_CHESTPLATE) {
         return 4;
      } else if (item == Items.CHAINMAIL_CHESTPLATE) {
         return 3;
      } else if (item == Items.GOLDEN_CHESTPLATE) {
         return 2;
      } else {
         return item == Items.LEATHER_CHESTPLATE ? 1 : 0;
      }
   }

   @Override
   public void onDisable() {
      this.resetState();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.resetState();
      super.onEnable();
   }
}
