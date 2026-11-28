package fun.shpak.module.combat;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.AutoSwapQueueController;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.setting.TextSetting;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;

public class AutoTotemModule extends Module {
   public static final AutoTotemModule INSTANCE = new AutoTotemModule();

   public final SliderSetting healthThresholdSetting = new SliderSetting("Порог здоровья", 6.0F, 1.0F, 20.0F, 0.5F);
   public final fun.shpak.setting.MultiToggleSetting totemMode = new fun.shpak.setting.MultiToggleSetting(
      "Дополнительные опции",
      new BooleanSetting("Возвращать предмет", true),
      new BooleanSetting("Сначала обычные тотемы", true),
      new BooleanSetting("Не во время еды", false),
      new BooleanSetting("Булава", true)
   );
   public final BooleanSetting swapBackSetting = new BooleanSetting("Умное перемещение", true);
   public final BooleanSetting autoEquipSetting = new BooleanSetting("Брать зачарованный с сохранением", false);
   public final fun.shpak.setting.TextSetting textInput = new fun.shpak.setting.TextSetting("Название тотема", "Тирана", 32).setVisibility(this.autoEquipSetting::get);
   public final float[] totemFloats = new float[20];
   public long milliTimer;
   public int totemDelay = -1;
   public int healthThreshold;
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public final Map<Integer, Double> fallDistances = new HashMap<>();
   public final Set<Integer> activeTotemSlots = new HashSet<>();
   public final Map<Integer, Integer> totemPopCounts = new HashMap<>();
   public int switchTicks = -1;
   public boolean swapActive;

   public AutoTotemModule() {
      super("AutoTotem", "Берёт тотем в руку при падении здоровья ниже порога", Category.COMBAT);
      this.addSettings(this.healthThresholdSetting, this.totemMode, this.swapBackSetting, this.autoEquipSetting, this.textInput);
   }

   public boolean isPreservedTotem(ItemStack itemStack) {
      return this.isEnabled()
         && this.autoEquipSetting.get()
         && !this.textInput.getValue().isEmpty()
         && itemStack.isOf(Items.TOTEM_OF_UNDYING)
         && this.matchesCustomName(itemStack);
   }

   public boolean isActive() {
      return this.autoEquipSetting.get()
         && !this.textInput.getValue().isEmpty()
         && this.totemFloats[0] <= this.healthThresholdSetting.getNumberValue().floatValue();
   }

   public boolean isCustomTotem(ItemStack itemStack) {
      return itemStack.isOf(Items.TOTEM_OF_UNDYING) && itemStack.hasEnchantments() && !isDonItem(itemStack) && this.matchesCustomName(itemStack);
   }

   public int findTotemSlot() {
      for (int totemSlot = 0; totemSlot < 36; totemSlot++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(totemSlot);
         if (this.isCustomTotem(inventory) && !IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(inventory)) {
            return totemSlot;
         }
      }

      return -1;
   }

   public void restorePreviousSlot() {
      if (this.switchTicks != -1) {
         AutoSwapQueueController.INSTANCE.tick(this.switchTicks, 40);
         this.switchTicks = -1;
      }
   }

   public boolean isEating() {
      ItemStack activeItem = IMinecraft.mc.player.getActiveItem();
      return IMinecraft.mc.player.isUsingItem() && !activeItem.isEmpty() && activeItem.get(DataComponentTypes.FOOD) != null;
   }

   public void resetSwapState() {
      float health = IMinecraft.mc.player == null ? 0.0F : IMinecraft.mc.player.getHealth() + IMinecraft.mc.player.getAbsorptionAmount();
      Arrays.fill(this.totemFloats, health);
   }

   public int findTotemSlot(boolean inputEnabled) {
      for (int value = 0; value < 36; value++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(value);
         if (inventory.isOf(Items.TOTEM_OF_UNDYING) && (!inputEnabled || !this.isSpecialTotem(inventory))) {
            return value;
         }
      }

      return -1;
   }

   public static boolean isDonItem(ItemStack itemStack) {
      return itemStack.isOf(Items.TOTEM_OF_UNDYING)
         && !((NbtComponent)itemStack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT))
            .copyNbt()
            .getCompound("PublicBukkitValues")
            .getString("minecraft:don-item")
            .isEmpty();
   }

   public boolean shouldSwapTotem() {
      ItemStack offHandStack = IMinecraft.mc.player.getOffHandStack();
      boolean computedEnabled = this.totemMode.get("Сначала обычные тотемы");
      int computedTotemDelay = !this.isActive() || this.isActive(offHandStack) && this.isCustomTotem(offHandStack) ? -1 : this.findTotemSlot();
      if (computedTotemDelay == -1) {
         if (this.isActive(offHandStack) && (!computedEnabled || !this.isSpecialTotem(offHandStack))) {
            return false;
         }

         computedTotemDelay = computedEnabled ? this.findTotemSlot(true) : -1;
         if (computedTotemDelay == -1 && !this.isActive(offHandStack)) {
            computedTotemDelay = this.findTotemSlot(false);
         }

         if (computedTotemDelay == -1) {
            return false;
         }
      }

      if (this.totemMode.get("Возвращать предмет") && this.totemDelay == -1 && !offHandStack.isEmpty()) {
         this.totemDelay = computedTotemDelay;
      }

      this.setSwitchTicks(computedTotemDelay);
      return true;
   }

   public boolean isEnemyThreat(PlayerEntity player) {
      if (player.isOnGround() && !(Math.abs(player.getY() - player.prevY) > 0.001)) {
         Box boundingBox = player.getBoundingBox();
         Box computedBoundingBox = new Box(boundingBox.minX, boundingBox.minY - 0.05, boundingBox.minZ, boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
         return !IMinecraft.mc.world.isSpaceEmpty(player, computedBoundingBox);
      } else {
         return false;
      }
   }

   public boolean isActive(ItemStack itemStack) {
      return !itemStack.isEmpty() && itemStack.isOf(Items.TOTEM_OF_UNDYING);
   }

   @EventHandler(priority = 100)
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null) {
         if (this.healthThreshold > 0) {
            IMinecraft.mc.player.setSprinting(false);
            this.healthThreshold--;
            if (this.healthThreshold == 1) {
               this.restorePreviousSlot();
            }

            if (this.healthThreshold == 0) {
               this.inventoryGridHelper.clearGrid();
            }
         } else {
            System.arraycopy(this.totemFloats, 0, this.totemFloats, 1, 19);
            this.totemFloats[0] = IMinecraft.mc.player.getHealth()
               + (IMinecraft.mc.player.hasStatusEffect(StatusEffects.ABSORPTION) ? IMinecraft.mc.player.getAbsorptionAmount() : 0.0F);
            if (!this.totemMode.get("Не во время еды") || !this.isEating()) {
               Boolean computedSwapActive = this.evaluateTotemRequirement();
               if (computedSwapActive != null) {
                  this.swapActive = computedSwapActive;
                  if (computedSwapActive) {
                     if (System.currentTimeMillis() - this.milliTimer >= 400L && this.shouldSwapTotem()) {
                        this.milliTimer = System.currentTimeMillis();
                     }
                  } else {
                     this.swapToTotem();
                  }
               }
            }

            this.swapActive = this.swapActive & !(this.switchTicks == -1 && !this.isActive(IMinecraft.mc.player.getOffHandStack()));
         }
      }
   }

   public boolean isSpecialTotem(ItemStack itemStack) {
      return this.autoEquipSetting.get() && !this.textInput.getValue().isEmpty() && !isDonItem(itemStack) && this.matchesCustomName(itemStack)
         ? false
         : isDonItem(itemStack) || itemStack.hasEnchantments();
   }

   public boolean matchesCustomName(ItemStack itemStack) {
      return itemStack.getName().getString().toLowerCase().contains(this.textInput.getValue().toLowerCase());
   }

   public void swapToTotem() {
      ItemStack itemStack = IMinecraft.mc.player.getOffHandStack();
      if (this.totemMode.get("Возвращать предмет") && this.totemDelay != -1 && (itemStack.isEmpty() || this.isActive(itemStack))) {
         this.setSwitchTicks(this.totemDelay);
      }

      this.totemDelay = -1;
   }

   public void setSwitchTicks(int count) {
      this.switchTicks = count;
      this.inventoryGridHelper.updateSlots();
      this.healthThreshold = 2;
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (this.healthThreshold > 0 && IMinecraft.mc.player != null) {
         IMinecraft.mc.player.setSprinting(false);
         movementInput.setForward(0.0F);
         movementInput.setStrafe(0.0F);
         movementInput.setJump(false);
         movementInput.setSneak(false);
      }
   }

   public Boolean evaluateTotemRequirement() {
      if (IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(Items.TOTEM_OF_UNDYING.getDefaultStack())) {
         return Boolean.FALSE;
      }

      if (this.totemMode.get("Булава") && this.isSafeToSwap()) {
         return Boolean.TRUE;
      }

      ItemStack activeItem = IMinecraft.mc.player.getActiveItem();
      if (this.swapBackSetting.get() && this.isEating() && activeItem.getItem().getMaxUseTime(activeItem, IMinecraft.mc.player) > 5) {
         int itemUseTimeLeft = IMinecraft.mc.player.getItemUseTimeLeft();
         if (itemUseTimeLeft < 10) {
            return null;
         }

         if (itemUseTimeLeft < 30 && (this.totemFloats[19] - this.totemFloats[0]) / 20.0F * itemUseTimeLeft < this.totemFloats[0]) {
            return null;
         }
      }

      float numberValue = this.healthThresholdSetting.getNumberValue().floatValue();
      if (this.totemFloats[0] <= numberValue) {
         return Boolean.TRUE;
      } else {
         return this.totemFloats[0] >= numberValue + 0.5F ? Boolean.FALSE : null;
      }
   }

   public boolean isSafeToSwap() {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         double x = IMinecraft.mc.player.getX();
         double y = IMinecraft.mc.player.getY();
         double z = IMinecraft.mc.player.getZ();
         byte byteValue = 0;
         HashMap entries = new HashMap();
         HashSet computedEntries = new HashSet();
         HashMap firstEntries = new HashMap();

         for (PlayerEntity player : IMinecraft.mc.world.getPlayers()) {
            if (player != IMinecraft.mc.player
               && player.isAlive()
               && !player.isSpectator()
               && !Shpak.INSTANCE.friendStorage.isFriend(player.getName().getString())) {
               int id = player.getId();
               double computedY = player.getY() - y;
               double computedX = player.getX() - x;
               double computedZ = player.getZ() - z;
               double amount = computedX * computedX + computedZ * computedZ;
               int index = !player.getMainHandStack().isOf(Items.MACE) && !player.getOffHandStack().isOf(Items.MACE) ? 0 : 1;
               double computedAmount = 0.0;
               if (!player.isOnGround()) {
                  double orDefault = Math.max(this.fallDistances.getOrDefault(id, player.getY()), player.getY());
                  entries.put(id, orDefault);
                  computedAmount = orDefault - player.getY();
               }

               byte computedByteValue = (byte)(this.activeTotemSlots.contains(id) ? 1 : 0);
               if (index != 0 && amount <= 25.0 && computedY <= 40.0 && (computedY > 1.5 || computedAmount >= 1.5 && computedY >= -1.0)) {
                  computedByteValue = 1;
               }

               int computedIndex = this.isEnemyThreat(player) ? this.totemPopCounts.getOrDefault(id, 0) + 1 : 0;
               firstEntries.put(id, computedIndex);
               double firstAmount = 5.5;
               if (index == 0 || computedIndex >= 3 && computedY <= 1.5 || amount > firstAmount * firstAmount) {
                  computedByteValue = 0;
               }

               if (computedByteValue != 0) {
                  computedEntries.add(id);
                  byteValue = 1;
               }
            }
         }

         this.fallDistances.clear();
         this.fallDistances.putAll(entries);
         this.activeTotemSlots.clear();
         this.activeTotemSlots.addAll(computedEntries);
         this.totemPopCounts.clear();
         this.totemPopCounts.putAll(firstEntries);
         return (((byteValue) & 1) != 0);
      } else {
         return false;
      }
   }

   @Override
   public void onDisable() {
      this.totemDelay = -1;
      this.switchTicks = -1;
      this.healthThreshold = 0;
      this.swapActive = false;
      this.inventoryGridHelper.clearGrid();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.totemDelay = -1;
      this.resetSwapState();
      super.onEnable();
   }
}
