package fun.shpak.util.player;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.FindItemResult;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import lombok.Generated;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.AttributeModifiersComponent.Entry;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BedItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.NotNull;

public final class InventoryItemSearch implements IMinecraft {
   public static int savedHotbarSlot = -1;

   public static int countItems(Item item) {
      if (IMinecraft.mc.player == null) {
         return 0;
      }

      int result = 0;

      for (int index = 0; index < IMinecraft.mc.player.getInventory().size(); index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (inventory.isOf(item)) {
            result += inventory.getCount();
         }
      }

      return result;
   }

   public static FindItemResult findAxe() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof AxeItem, false);
   }

   public static FindItemResult findHotbarAxe() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof AxeItem, true);
   }

   public static FindItemResult findPickaxe() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof PickaxeItem, false);
   }

   public static FindItemResult findHotbarPickaxeAlias() {
      return findHotbarPickaxe();
   }

   public static FindItemResult findHotbarPickaxe() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof PickaxeItem, true);
   }

   public static FindItemResult findSword() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof SwordItem, false);
   }

   public static FindItemResult findHotbarSword() {
      return findBestMatchingItem(itemStack -> itemStack.getItem() instanceof SwordItem, true);
   }

   public static FindItemResult findSkull() {
      return findMatchingItem(
         itemStack -> itemStack.isOf(Items.SKELETON_SKULL)
            || itemStack.isOf(Items.WITHER_SKELETON_SKULL)
            || itemStack.isOf(Items.CREEPER_HEAD)
            || itemStack.isOf(Items.PLAYER_HEAD)
            || itemStack.isOf(Items.ZOMBIE_HEAD)
      );
   }

   public static int findUsableElytraSlot() {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (ItemStack itemStack : IMinecraft.mc.player.getInventory().armor) {
         if (itemStack.isOf(Items.ELYTRA) && itemStack.getDamage() < itemStack.getMaxDamage() - 1) {
            return -2;
         }
      }

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (inventory.isOf(Items.ELYTRA) && inventory.getDamage() < inventory.getMaxDamage() - 1) {
            return index < 9 ? index + 36 : index;
         }
      }

      return -1;
   }

   public static FindItemResult findMatchingItem(fun.shpak.util.player.ItemSearcher.ItemPredicate itemPredicate) {
      if (IMinecraft.mc.player != null) {
         if (itemPredicate.matches(IMinecraft.mc.player.getOffHandStack())) {
            return FindItemResult.inOffhand(IMinecraft.mc.player.getOffHandStack());
         }

         for (int index = 0; index < 9; index++) {
            ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
            if (itemPredicate.matches(inventory)) {
               return new FindItemResult(index, true, inventory);
            }
         }
      }

      return FindItemResult.notFound();
   }

   public static FindItemResult findAnyItem(List<Item> entries) {
      return findMatchingItem(itemStack -> entries.contains(itemStack.getItem()));
   }

   public static FindItemResult findItemArray(Item... itemArray) {
      return findAnyItem(Arrays.asList(itemArray));
   }

   public static FindItemResult findLastMatchingItem(fun.shpak.util.player.ItemSearcher.ItemPredicate itemPredicate) {
      if (IMinecraft.mc.player != null) {
         for (int index = 35; index >= 0; index--) {
            ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
            if (itemPredicate.matches(inventory)) {
               return new FindItemResult(index, true, inventory);
            }
         }
      }

      return FindItemResult.notFound();
   }

   public static FindItemResult findLastAnyItem(List<Item> entries) {
      return findLastMatchingItem(itemStack -> entries.contains(itemStack.getItem()));
   }

   public static FindItemResult findLastItemArray(Item... itemArray) {
      return findLastAnyItem(Arrays.asList(itemArray));
   }

   public static FindItemResult findBlockItem(@NotNull List<Block> notNullList) {
      return findAnyItem(notNullList.stream().<Item>map(Block::asItem).toList());
   }

   public static FindItemResult findBlockArray(Block... blockArray) {
      return findAnyItem(Arrays.stream(blockArray).<Item>map(Block::asItem).toList());
   }

   public static FindItemResult findLastBlockItem(@NotNull List<Block> notNullList) {
      return findLastAnyItem(notNullList.stream().<Item>map(Block::asItem).toList());
   }

   public static FindItemResult findLastBlockArray(Block... blockArray) {
      return findLastAnyItem(Arrays.stream(blockArray).<Item>map(Block::asItem).toList());
   }

   public static void rememberHotbarSlot() {
      if (IMinecraft.mc.player != null) {
         savedHotbarSlot = IMinecraft.mc.player.getInventory().selectedSlot;
      }
   }

   public static void restoreHotbarSlot() {
      if (savedHotbarSlot != -1) {
         selectHotbarSlot(savedHotbarSlot);
      }

      savedHotbarSlot = -1;
   }

   public static void switchAndRememberSlot(int index) {
      rememberHotbarSlot();
      selectHotbarSlot(index);
   }

   public static void selectHotbarSlot(int index) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.getNetworkHandler() != null && index >= 0 && index <= 8) {
         if (IMinecraft.mc.player.getInventory().selectedSlot != index) {
            IMinecraft.mc.player.getInventory().selectedSlot = index;
            IMinecraft.mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(index));
         }
      }
   }

   public static void sendHotbarSlot(int index) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.getNetworkHandler() != null && index >= 0 && index <= 8) {
         IMinecraft.mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(index));
      }
   }

   public static FindItemResult findBestWeapon() {
      if (IMinecraft.mc.player == null) {
         return FindItemResult.notFound();
      }

      Item mainHandStack = IMinecraft.mc.player.getMainHandStack().getItem();
      return !(mainHandStack instanceof SwordItem) && !(mainHandStack instanceof PickaxeItem) && !(mainHandStack instanceof AxeItem) && !(mainHandStack instanceof ShovelItem)
         ? findMatchingItem(
            itemStack -> itemStack.getItem() instanceof SwordItem
               || itemStack.getItem() instanceof PickaxeItem
               || itemStack.getItem() instanceof AxeItem
               || itemStack.getItem() instanceof ShovelItem
         )
         : new FindItemResult(IMinecraft.mc.player.getInventory().selectedSlot, true, IMinecraft.mc.player.getMainHandStack());
   }

   public static float estimateDamageAgainstPlayer(@NotNull ItemStack notNullItemStack, PlayerEntity player) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         float amount = getAttackDamage(notNullItemStack);
         if (IMinecraft.mc.player.fallDistance > 0.0F) {
            amount += amount / 2.0F;
         }

         if (IMinecraft.mc.player.hasStatusEffect(StatusEffects.STRENGTH)) {
            int index = Objects.requireNonNull(IMinecraft.mc.player.getStatusEffect(StatusEffects.STRENGTH)).getAmplifier() + 1;
            amount += 3.0F * index;
         }

         return DamageUtil.getDamageLeft(
            player, amount, IMinecraft.mc.world.getDamageSources().generic(), player.getArmor(), (float)player.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS)
         );
      } else {
         return 0.0F;
      }
   }

   public static FindItemResult findBed() {
      return findMatchingItem(itemStack -> itemStack.getItem() instanceof BedItem);
   }

   public static FindItemResult findLastBed() {
      return findLastMatchingItem(itemStack -> itemStack.getItem() instanceof BedItem);
   }

   public static Item resolveItemName(String text) {
      if (text == null) {
         return Items.AIR;
      }

      String computedText = text.toLowerCase();

      for (Block block : Registries.BLOCK) {
         if (block.getTranslationKey().replace("block.minecraft.", "").equals(computedText)) {
            return Item.fromBlock(block);
         }
      }

      for (Item item : Registries.ITEM) {
         if (item.getTranslationKey().replace("item.minecraft.", "").equals(computedText)) {
            return item;
         }
      }

      return Items.DIRT;
   }

   public static int countEmptySlots() {
      if (IMinecraft.mc.player == null) {
         return 0;
      }

      int result = 0;

      for (int index = 0; index < IMinecraft.mc.player.getInventory().size(); index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (inventory.getItem() instanceof BedItem) {
            result += inventory.getCount();
         }
      }

      return result;
   }

   public static FindItemResult findBestMatchingItem(fun.shpak.util.player.ItemSearcher.ItemPredicate itemPredicate, boolean enabled) {
      if (IMinecraft.mc.player == null) {
         return FindItemResult.notFound();
      }

      int slot = -1;
      float amount = 0.0F;
      int index = enabled ? 8 : 35;

      for (int computedIndex = 0; computedIndex <= index; computedIndex++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(computedIndex);
         if (itemPredicate.matches(inventory)) {
            float computedAmount = getAttackDamage(inventory);
            if (computedAmount > amount) {
               amount = computedAmount;
               slot = computedIndex;
            }
         }
      }

      return slot == -1 ? FindItemResult.notFound() : new FindItemResult(slot, true, IMinecraft.mc.player.getInventory().getStack(slot));
   }

   public static float getAttackDamage(ItemStack itemStack) {
      AttributeModifiersComponent orDefault = (AttributeModifiersComponent)itemStack.getOrDefault(
         DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT
      );
      double result = 1.0;

      for (Entry entry : orDefault.modifiers()) {
         if (entry.attribute().equals(EntityAttributes.ATTACK_DAMAGE)) {
            result += entry.modifier().value();
         }
      }

      return (float)result;
   }

   public static boolean isHeldInEitherHand(Item item) {
      return IMinecraft.mc.player != null && (IMinecraft.mc.player.getMainHandStack().isOf(item) || IMinecraft.mc.player.getOffHandStack().isOf(item));
   }

   public static Hand getHoldingHand(Item item) {
      if (IMinecraft.mc.player == null) {
         return null;
      } else if (IMinecraft.mc.player.getOffHandStack().isOf(item)) {
         return Hand.OFF_HAND;
      } else {
         return IMinecraft.mc.player.getMainHandStack().isOf(item) ? Hand.MAIN_HAND : null;
      }
   }

   @Generated
   public InventoryItemSearch() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
