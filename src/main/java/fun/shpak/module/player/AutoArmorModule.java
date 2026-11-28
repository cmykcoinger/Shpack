package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.InventoryGridHelper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.BundleItemSelectedC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;

public class AutoArmorModule extends Module {
   public static final AutoArmorModule INSTANCE = new AutoArmorModule();
   public final SliderSetting delaySetting = new SliderSetting("Задержка", 25.0F, 1.0F, 1000.0F, 1.0F);
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public long milliTimer;
   public int armorSlot;
   public Runnable pendingAction;

   public AutoArmorModule() {
      super("AutoArmor", "Автоматически одевает броню", Category.PLAYER);
      this.addSettings(this.delaySetting);
   }

   public void equipArmor(int index, int inputIndex, int firstIndex) {
      int value = this.findEmptyInventorySlot();
      if (value != -1 && IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null && IMinecraft.mc.getNetworkHandler() != null) {
         int computedIndex = InventoryClickUtil.toScreenSlot(index);
         int secondIndex = InventoryClickUtil.toScreenSlot(value);
         IMinecraft.mc.player.playerScreenHandler.selectBundleStack(computedIndex, inputIndex);
         IMinecraft.mc.getNetworkHandler().sendPacket(new BundleItemSelectedC2SPacket(computedIndex, inputIndex));
         IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 1, SlotActionType.PICKUP, IMinecraft.mc.player);
         IMinecraft.mc.interactionManager.clickSlot(0, secondIndex, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
         this.equipArmorByScreenSlot(secondIndex, firstIndex);
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (this.armorSlot > 0 && IMinecraft.mc.player != null) {
         IMinecraft.mc.player.setSprinting(false);
         movementInput.setForward(0.0F);
         movementInput.setStrafe(0.0F);
         movementInput.setJump(false);
         movementInput.setSneak(false);
      }
   }

   public boolean isPlayerStationary() {
      if (IMinecraft.mc.player == null) {
         return false;
      }

      double amount = IMinecraft.mc.player.getVelocity().x * IMinecraft.mc.player.getVelocity().x
         + IMinecraft.mc.player.getVelocity().z * IMinecraft.mc.player.getVelocity().z;
      return amount < 5.0E-4
         && IMinecraft.mc.player.input.movementForward == 0.0F
         && IMinecraft.mc.player.input.movementSideways == 0.0F
         && !IMinecraft.mc.player.isSprinting();
   }

   public boolean isEmpty(ItemStack itemStack) {
      if (!itemStack.isEmpty() && itemStack.isDamageable()) {
         int maxDamage = itemStack.getMaxDamage();
         return maxDamage > 0 && (float)(maxDamage - itemStack.getDamage()) / maxDamage <= 0.03F;
      } else {
         return false;
      }
   }

   public void equipArmorByInvSlot(int invSlot, int armorType) {
      this.equipArmorByScreenSlot(InventoryClickUtil.toScreenSlot(invSlot), armorType);
   }

   public boolean isBetterArmor(ItemStack itemStack, ItemStack inputItemStack) {
      if (itemStack.isEmpty()) {
         return false;
      }

      if (inputItemStack.isEmpty()) {
         return true;
      }

      boolean empty = this.isEmpty(itemStack);
      boolean computedEmpty = this.isEmpty(inputItemStack);
      if (empty != computedEmpty) {
         return !empty;
      }

      int armorScore = this.getArmorScore(itemStack) - this.getArmorScore(inputItemStack);
      return armorScore != 0 ? armorScore > 0 : itemStack.getMaxDamage() - itemStack.getDamage() > inputItemStack.getMaxDamage() - inputItemStack.getDamage();
   }

   public int findEmptyInventorySlot() {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (int value = 9; value < 36; value++) {
         if (IMinecraft.mc.player.getInventory().getStack(value).isEmpty()) {
            return value;
         }
      }

      for (int computedValue = 0; computedValue < 9; computedValue++) {
         if (IMinecraft.mc.player.getInventory().getStack(computedValue).isEmpty()) {
            return computedValue;
         }
      }

      return -1;
   }

   public boolean isEmpty(int armorType, ItemStack itemStack, boolean inputEnabled) {
      ItemStack computedItemStack = ItemStack.EMPTY;
      Runnable computedPendingAction = null;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (this.isArmorUpgrade(inventory, armorType, itemStack) && this.isBetterArmor(inventory, computedItemStack)) {
            computedItemStack = inventory;
            int invSlot = index;
            computedPendingAction = () -> this.equipArmorByInvSlot(invSlot, armorType);
         }
      }

      if (this.findEmptyInventorySlot() != -1) {
         for (int computedIndex = 0; computedIndex < 36; computedIndex++) {
            ItemStack computedInventory = IMinecraft.mc.player.getInventory().getStack(computedIndex);
            BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)computedInventory.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (bundleContentsComponent != null && !bundleContentsComponent.isEmpty()) {
               for (int firstIndex = 0; firstIndex < bundleContentsComponent.size(); firstIndex++) {
                  ItemStack firstItemStack = bundleContentsComponent.get(firstIndex);
                  if (this.isArmorUpgrade(firstItemStack, armorType, itemStack) && this.isBetterArmor(firstItemStack, computedItemStack)) {
                     computedItemStack = firstItemStack;
                     int secondIndex = computedIndex;
                     int thirdIndex = firstIndex;
                     computedPendingAction = () -> this.equipArmor(secondIndex, thirdIndex, armorType);
                  }
               }
            }
         }
      }

      if (computedPendingAction != null) {
         this.queueArmorTask(computedPendingAction, inputEnabled);
         return true;
      } else {
         return false;
      }
   }

   public void queueArmorTask(Runnable runnable, boolean enabled) {
      if (enabled) {
         runnable.run();
      } else {
         this.pendingAction = runnable;
         this.inventoryGridHelper.updateSlots();
         this.armorSlot = 2;
      }
   }

   public void equipArmorByScreenSlot(int index, int inputIndex) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getArmorStack(inputIndex);
         if (inventory.isEmpty()) {
            IMinecraft.mc.interactionManager.clickSlot(0, index, 0, SlotActionType.QUICK_MOVE, IMinecraft.mc.player);
         } else {
            int computedIndex = 8 - inputIndex;
            IMinecraft.mc.interactionManager.clickSlot(0, index, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
            IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
            IMinecraft.mc.interactionManager.clickSlot(0, index, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
         }

         if (IMinecraft.mc.player.networkHandler != null) {
            IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
         }

         this.milliTimer = System.currentTimeMillis();
      }
   }

   public boolean isArmorUpgrade(ItemStack itemStack, int index, ItemStack inputItemStack) {
      if (!itemStack.isEmpty() && !itemStack.isOf(Items.ELYTRA)) {
         if (this.getArmorSlotIndex(itemStack) != index) {
            return false;
         } else {
            return this.isEmpty(itemStack) ? false : inputItemStack.isEmpty() || this.isBetterArmor(itemStack, inputItemStack);
         }
      } else {
         return false;
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.armorSlot > 0) {
            IMinecraft.mc.player.setSprinting(false);
            this.armorSlot--;
            if (this.armorSlot == 1 && this.pendingAction != null) {
               this.pendingAction.run();
               this.pendingAction = null;
            }

            if (this.armorSlot == 0) {
               this.inventoryGridHelper.clearGrid();
            }
         } else if (IMinecraft.mc.currentScreen == null) {
            if (IMinecraft.mc.player.currentScreenHandler == null || IMinecraft.mc.player.currentScreenHandler.getCursorStack().isEmpty()) {
               boolean computedEnabled = this.isPlayerStationary();
               long currentTimeMillis = System.currentTimeMillis();
               if (computedEnabled || !((float)(currentTimeMillis - this.milliTimer) < this.delaySetting.getValue())) {
                  for (int index = 0; index < 4; index++) {
                     ItemStack inventory = IMinecraft.mc.player.getInventory().getArmorStack(index);
                     if ((inventory.isEmpty() || this.isEmpty(inventory)) && this.isEmpty(index, inventory, computedEnabled)) {
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   public int getArmorScore(ItemStack itemStack) {
      String item = itemStack.getItem().getTranslationKey();
      if (item.contains("netherite")) {
         return 6;
      } else if (item.contains("diamond")) {
         return 5;
      } else if (item.contains("iron")) {
         return 4;
      } else if (item.contains("chainmail")) {
         return 3;
      } else if (item.contains("golden") || item.contains("gold")) {
         return 2;
      } else {
         return item.contains("leather") ? 1 : 0;
      }
   }
   public int getArmorSlotIndex(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty() && !itemStack.isOf(Items.ELYTRA)) {
         EquippableComponent equippableComponent = (EquippableComponent)itemStack.get(DataComponentTypes.EQUIPPABLE);
         if (equippableComponent == null) {
            return -1;
         }

         return switch (equippableComponent.slot()) {
            case HEAD -> 3;
            case CHEST -> 2;
            case LEGS -> 1;
            case FEET -> 0;
            default -> -1;
         };
      } else {
         return -1;
      }
   }

   @Override
   public void onDisable() {
      this.pendingAction = null;
      this.armorSlot = 0;
      this.inventoryGridHelper.clearGrid();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.pendingAction = null;
      this.armorSlot = 0;
      super.onEnable();
   }
}
