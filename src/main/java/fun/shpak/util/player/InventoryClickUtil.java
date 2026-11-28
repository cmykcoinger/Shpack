package fun.shpak.util.player;

import fun.shpak.mixin.ClientPlayerInteractionManagerInvoker;
import fun.shpak.util.IMinecraft;
import java.util.function.Predicate;
import lombok.Generated;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.BundleItemSelectedC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public final class InventoryClickUtil implements IMinecraft {

   public static int findEmptySlot() {
      return IMinecraft.mc.player == null ? -1 : IMinecraft.mc.player.getInventory().selectedSlot;
   }

   public static boolean hasItem(Item item) {
      return hasMatchingItem(itemStack -> itemStack.isOf(item));
   }

   public static boolean hasMatchingItem(Predicate<ItemStack> predicate) {
      return IMinecraft.mc.player != null && predicate.test(IMinecraft.mc.player.getMainHandStack());
   }

   public static int findItemHandlerSlot(Item item) {
      return findSlot(itemStack -> itemStack.isOf(item));
   }

   public static int findSlot(Predicate<ItemStack> predicate) {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (int slot = 0; slot < 36; slot++) {
         if (predicate.test(IMinecraft.mc.player.getInventory().getStack(slot))) {
            return slot;
         }
      }

      return -1;
   }

   public static boolean clickSlot(int index) {
      if (IMinecraft.mc.player != null && isValidHotbarSlot(index)) {
         IMinecraft.mc.player.getInventory().selectedSlot = index;
         return true;
      } else {
         return false;
      }
   }

   public static boolean swapToHotbar(int index) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.getNetworkHandler() != null && isValidHotbarSlot(index)) {
         IMinecraft.mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(index));
         IMinecraft.mc.player.getInventory().selectedSlot = index;
         return true;
      } else {
         return false;
      }
   }

   public static boolean quickMoveSlot(int slotIndex) {
      return swapSlots(slotIndex, findEmptySlot());
   }

   public static boolean swapSlots(int index, int inputIndex) {
      if (IMinecraft.mc.player == null || IMinecraft.mc.interactionManager == null) {
         return false;
      } else if (index >= 0 && index <= 35 && isValidHotbarSlot(inputIndex) && index != inputIndex) {
         IMinecraft.mc.interactionManager.clickSlot(0, toScreenSlot(index), inputIndex, SlotActionType.SWAP, IMinecraft.mc.player);
         IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
         return true;
      } else {
         return false;
      }
   }

   public static boolean hasMatchingItem(Item item) {
      return hasMatchingStack(itemStack -> itemStack.isOf(item));
   }

   public static boolean hasMatchingStack(Predicate<ItemStack> predicate) {
      if (hasMatchingItem(predicate)) {
         return true;
      }

      int count = findSlot(predicate);
      return count != -1 && quickMoveSlot(count);
   }

   public static int findMatchingBundleSlot(Predicate<ItemStack> predicate) {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (int value2 = 0; value2 < 36; value2++) {
         if (bundleContainsMatchingItem(IMinecraft.mc.player.getInventory().getStack(value2), predicate) != -1) {
            return value2;
         }
      }

      return -1;
   }

   public static int bundleContainsMatchingItem(ItemStack itemStack, Predicate<ItemStack> predicate) {
      if (itemStack != null && !itemStack.isEmpty()) {
         BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)itemStack.get(DataComponentTypes.BUNDLE_CONTENTS);
         if (bundleContentsComponent == null) {
            return -1;
         }

         for (int value3 = 0; value3 < bundleContentsComponent.size(); value3++) {
            if (predicate.test(bundleContentsComponent.get(value3))) {
               return value3;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static boolean selectBundleItem(int index, int inputIndex) {
      if (IMinecraft.mc.player == null || IMinecraft.mc.getNetworkHandler() == null) {
         return false;
      } else if (index >= 0 && index <= 35 && inputIndex >= 0) {
         IMinecraft.mc.getNetworkHandler().sendPacket(new BundleItemSelectedC2SPacket(toScreenSlot(index), inputIndex));
         return true;
      } else {
         return false;
      }
   }

   public static void syncInventory() {
      interactItem(Hand.MAIN_HAND);
   }

   public static void interactItem(Hand hand) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         IMinecraft.mc.interactionManager.interactItem(IMinecraft.mc.player, hand);
      }
   }

   public static void sendSequencedItemUse(Hand hand) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null && IMinecraft.mc.world != null) {
         ((ClientPlayerInteractionManagerInvoker)IMinecraft.mc.interactionManager)
            .whylol$sendSequencedPacket(
               IMinecraft.mc.world, index -> new PlayerInteractItemC2SPacket(hand, index, IMinecraft.mc.player.getYaw(), IMinecraft.mc.player.getPitch())
            );
      }
   }

   public static boolean isValidHotbarSlot(int count) {
      return count >= 0 && count < 9;
   }

   public static int findEmptySlot(int index, int inputIndex) {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (int emptySlot = index; emptySlot <= inputIndex; emptySlot++) {
         if (IMinecraft.mc.player.getInventory().getStack(emptySlot).isEmpty()) {
            return emptySlot;
         }
      }

      return -1;
   }

   public static int toScreenSlot(int count) {
      if (count < 0) {
         return -1;
      } else {
         return count < 9 ? count + 36 : count;
      }
   }

   @Generated
   public InventoryClickUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
