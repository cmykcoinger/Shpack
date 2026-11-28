package fun.shpak.util.math;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.movement.SprintModule;
import fun.shpak.util.IMinecraft;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BundleItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.BundleItemSelectedC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.Vec3d;

public final class AutoSwapQueueController implements IMinecraft {
   public static final AutoSwapQueueController INSTANCE = new AutoSwapQueueController();

   public final Deque<AutoSwapQueueController.SwapAction> swapQueue = new ArrayDeque<>();
   public int currentActionSlot = -1;
   public boolean queueExecuting;
   public boolean isSlotActionQueued;

   public void tick(int from, int to) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null && from != -1 && to != -1) {
         this.performQueuedSwap(new AutoSwapQueueController.SwapAction(from, to, 0, false, -1, -1));
      }
   }

   public void queueSwap(int count, int count2, int count3) {
      this.addSwapAction(new AutoSwapQueueController.SwapAction(count, count2, count3, false, -1, -1));
   }

   public void addSwapAction(AutoSwapQueueController.SwapAction swapAction) {
      if (swapAction.from() != -1 && swapAction.to() != -1) {
         if (this.swapQueue.isEmpty() && swapAction.bypass() > 0) {
            this.setCurrentActionSlot(swapAction.bypass());
         }

         this.swapQueue.addLast(swapAction);
      }
   }

   public int findInventoryItem(Item item) {
      if (IMinecraft.mc.player == null) {
         return -1;
      }

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
         if (!inventory.isEmpty() && inventory.getItem() == item) {
            return index;
         }
      }

      return -1;
   }

   public boolean isSlotLocked(int count) {
      ItemStack itemStack = IMinecraft.mc.player.playerScreenHandler.getSlot(count).getStack();
      return itemStack.contains(DataComponentTypes.BUNDLE_CONTENTS);
   }

   @EventHandler(priority = -200)
   public void onMovementInput(EventMovementInput movementInput) {
      if (this.currentActionSlot >= 0 && IMinecraft.mc.player != null) {
         IMinecraft.mc.player.setSprinting(false);
         movementInput.setForward(0.0F);
         movementInput.setStrafe(0.0F);
         movementInput.setJump(false);
         movementInput.setSneak(false);
         if (IMinecraft.mc.player.isOnGround()) {
            Vec3d velocity = IMinecraft.mc.player.getVelocity();
            IMinecraft.mc.player.setVelocity(0.0, velocity.y, 0.0);
         }
      }
   }

   public int getTarget(int index) {
      return index >= 0 && index <= 8 ? index + 36 : index;
   }

   public void queueHotbarSwap(int from, int to, int bundleStashSlot, int bypass) {
      if (bundleStashSlot != -1) {
         this.addSwapAction(new AutoSwapQueueController.SwapAction(from, to, bypass, false, bundleStashSlot, -1));
      }
   }

   public void handleSlotAction(int index, AutoSwapQueueController.SwapAction swapAction, int inputIndex, int firstIndex) {
      int value = this.resolveHotbarOrOffhandSlot(swapAction.to(), firstIndex);
      if (value != -1) {
         this.queueSlotAction(index, inputIndex, value, SlotActionType.SWAP);
      } else {
         int computedValue = this.resolveHotbarOrOffhandSlot(swapAction.from(), inputIndex);
         if (computedValue != -1) {
            this.queueSlotAction(index, firstIndex, computedValue, SlotActionType.SWAP);
         } else {
            if (inputIndex != firstIndex) {
               this.queueSlotAction(index, inputIndex, 0, SlotActionType.SWAP);
               this.queueSlotAction(index, firstIndex, 0, SlotActionType.SWAP);
               this.queueSlotAction(index, inputIndex, 0, SlotActionType.SWAP);
            }
         }
      }
   }

   public void queueItemSwap(Item item, int count, int count2) {
      int count3 = this.findInventoryItem(item);
      if (count3 != -1) {
         this.addSwapAction(new AutoSwapQueueController.SwapAction(count3, count, count2, false, -1, -1));
      }
   }

   public void queueWindowClick(int from, int to, int bundleStashSlot, int bundledIndex, int bypass) {
      if (bundleStashSlot != -1 && bundledIndex != -1) {
         this.addSwapAction(new AutoSwapQueueController.SwapAction(from, to, bypass, false, bundleStashSlot, bundledIndex));
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (this.currentActionSlot > 0) {
         this.currentActionSlot--;
      } else if (this.currentActionSlot == 0) {
         this.currentActionSlot = -1;
         this.clearQueue();
      }

      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null && !this.swapQueue.isEmpty()) {
         AutoSwapQueueController.SwapAction swapAction = this.swapQueue.peekFirst();
         if (this.currentActionSlot < swapAction.bypass()) {
            this.performQueuedSwap(swapAction);
            this.swapQueue.pollFirst();
            AutoSwapQueueController.SwapAction computedSwapAction = this.swapQueue.peekFirst();
            if (computedSwapAction != null && computedSwapAction.bypass() > 0) {
               this.setCurrentActionSlot(computedSwapAction.bypass());
            }
         }
      }
   }

   public void swapSlots(int count, int count2, int count3) {
      this.queueSlotAction(count, count2, 1, SlotActionType.PICKUP);
      this.queueSlotAction(count, count3, 0, SlotActionType.PICKUP);
      if (!IMinecraft.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
         this.queueSlotAction(count, count2, 0, SlotActionType.PICKUP);
      }
   }

   public void executeSwapAction(int index, AutoSwapQueueController.SwapAction swapAction, int inputIndex, int firstIndex) {
      int target = this.getTarget(swapAction.bundleStashSlot());
      int value = this.resolveHotbarOrOffhandSlot(swapAction.to(), firstIndex);
      if (swapAction.bundledIndex() == -1) {
         this.queueSlotAction(index, target, value, SlotActionType.SWAP);
      } else if (IMinecraft.mc.player.getInventory().getStack(swapAction.bundleStashSlot()).isEmpty()
         && IMinecraft.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
         if (BundleItem.getSelectedStackIndex(IMinecraft.mc.player.playerScreenHandler.getSlot(inputIndex).getStack()) != swapAction.bundledIndex()) {
            IMinecraft.mc.player.playerScreenHandler.selectBundleStack(inputIndex, swapAction.bundledIndex());
            IMinecraft.mc.player.networkHandler.sendPacket(new BundleItemSelectedC2SPacket(inputIndex, swapAction.bundledIndex()));
         }

         this.queueSlotAction(index, inputIndex, 1, SlotActionType.PICKUP);
         this.queueSlotAction(index, target, 0, SlotActionType.PICKUP);
         this.queueSlotAction(index, target, value, SlotActionType.SWAP);
      }
   }

   public int resolveHotbarOrOffhandSlot(int index, int inputIndex) {
      if (index == 40 || index == 45 || inputIndex == 45) {
         return 40;
      } else {
         return inputIndex >= 36 && inputIndex <= 44 ? inputIndex - 36 : -1;
      }
   }

   public void clearQueue() {
      if (this.queueExecuting) {
         this.queueExecuting = false;
         SprintModule.resumeSprint();
      }
   }

   public void setCurrentActionSlot(int inputCurrentActionSlot) {
      this.currentActionSlot = inputCurrentActionSlot;
      if (!this.queueExecuting) {
         this.queueExecuting = true;
         SprintModule.pauseSprint(1000L);
      }
   }

   public void performQueuedSwap(AutoSwapQueueController.SwapAction swapAction) {
      this.isSlotActionQueued = false;
      int index = IMinecraft.mc.player.playerScreenHandler.syncId;
      int target = this.getTarget(swapAction.from());
      int computedTarget = swapAction.rawTarget() ? swapAction.to() : this.getTarget(swapAction.to());
      if (swapAction.bundleStashSlot() != -1) {
         this.executeSwapAction(index, swapAction, target, computedTarget);
      } else if (this.isSlotLocked(target)) {
         this.swapSlots(index, target, computedTarget);
      } else {
         this.handleSlotAction(index, swapAction, target, computedTarget);
      }

      IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(IMinecraft.mc.player.currentScreenHandler.syncId));
   }

   public void queueSlotAction(int index, int inputIndex, int firstIndex, SlotActionType slotActionType) {
      if (inputIndex != -1 && firstIndex != -1) {
         if (this.isSlotActionQueued) {
            IMinecraft.mc.player.playerScreenHandler.nextRevision();
         }

         this.isSlotActionQueued = true;
         IMinecraft.mc.interactionManager.clickSlot(index, inputIndex, firstIndex, slotActionType, IMinecraft.mc.player);
      }
   }

   public void tickQueue() {
      this.swapQueue.clear();
      this.currentActionSlot = -1;
      this.clearQueue();
   }

   public void queueInventorySwap(int count, int count2, int count3) {
      this.addSwapAction(new AutoSwapQueueController.SwapAction(count, 5 + count2, count3, true, -1, -1));
   }

   public boolean hasQueuedActions() {
      return !this.swapQueue.isEmpty();
   }

   public record SwapAction(int from, int to, int bypass, boolean rawTarget, int bundleStashSlot, int bundledIndex) {
   }
}
