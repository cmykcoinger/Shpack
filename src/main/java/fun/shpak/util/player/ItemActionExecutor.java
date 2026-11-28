package fun.shpak.util.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.mixin.ClientPlayerInteractionManagerInvoker;
import fun.shpak.module.movement.InventoryWalkModule;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.InventoryGridHelper;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public final class ItemActionExecutor implements IMinecraft {
   public static final fun.shpak.util.player.ItemActionExecutor INSTANCE = new fun.shpak.util.player.ItemActionExecutor();

   public final Map<String, Long> cooldownMap = new HashMap<>();
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public ItemActionTask pendingTask;
   public ItemActionTask currentTask;
   public fun.shpak.util.player.ItemActionExecutor.State state = fun.shpak.util.player.ItemActionExecutor.State.IDLE;
   public int switchDelay;
   public int transitionDelayTicks;
   public int groundWaitTicks;
   public int taskStep;
   public ItemStack originalStack = ItemStack.EMPTY;
   public int sourceSlot = -1;
   public int stagingSlot = -1;
   public int targetSlot = -1;
   public int backupSlot = -1;

   public static boolean usesGrimInventoryWalk() {
      InventoryWalkModule inventoryWalkModule = InventoryWalkModule.INSTANCE;
      return inventoryWalkModule != null && inventoryWalkModule.isEnabled() && inventoryWalkModule.walkModeSetting.is("Grim");
   }

   public static void setPendingTask(ItemActionTask inputPendingTask) {
      if (inputPendingTask != null && !isBusy()) {
         INSTANCE.pendingTask = inputPendingTask;
      }
   }

   public static boolean isBusy() {
      return INSTANCE.state != fun.shpak.util.player.ItemActionExecutor.State.IDLE || INSTANCE.pendingTask != null;
   }

   public static void reset() {
      INSTANCE.resetPendingTask();
      INSTANCE.cooldownMap.clear();
   }

   public void tickState() {
      switch (this.state) {
         case SELECT:
            if (--this.switchDelay > 0) {
               return;
            }

            this.useSelectedItem();
            this.setState(fun.shpak.util.player.ItemActionExecutor.State.HOLD, 2);
            break;
         case HOLD:
            if (--this.switchDelay > 0) {
               return;
            }

            this.selectTaskSlot(this.sourceSlot);
            this.resetPendingTask();
            break;
         case SWAP_IN:
            if (!this.canContinueSlotSwap()) {
               return;
            }

            this.originalStack = IMinecraft.mc.player.getInventory().getStack(this.sourceSlot).copy();
            if (this.targetSlot != -1) {
               this.restoreBundleSelection();
            }

            InventoryClickUtil.swapSlots(this.stagingSlot, this.sourceSlot);
            this.useSelectedItem();
            this.beginInventoryTransition(fun.shpak.util.player.ItemActionExecutor.State.SWAP_BACK, 1);
            break;
         case SWAP_BACK:
            if (!this.canContinueSlotSwap()) {
               return;
            }

            InventoryClickUtil.swapSlots(this.stagingSlot, this.sourceSlot);
            this.inventoryGridHelper.clearGrid();
            this.setState(fun.shpak.util.player.ItemActionExecutor.State.VERIFY, 1);
            break;
         case VERIFY:
            if (this.hasSwapCompleted()) {
               if (this.taskStep++ < 2) {
                  this.setState(fun.shpak.util.player.ItemActionExecutor.State.SWAP_BACK);
               } else {
                  this.resetPendingTask();
               }

               return;
            }

            if (--this.switchDelay <= 0) {
               this.resetPendingTask();
            }
            break;
         default:
            this.resetPendingTask();
      }
   }

   public void resetPendingTask() {
      this.pendingTask = null;
      this.currentTask = null;
      this.state = fun.shpak.util.player.ItemActionExecutor.State.IDLE;
      this.switchDelay = this.transitionDelayTicks = this.groundWaitTicks = this.taskStep = 0;
      this.originalStack = ItemStack.EMPTY;
      this.sourceSlot = this.stagingSlot = this.targetSlot = this.backupSlot = -1;
      this.inventoryGridHelper.clearGrid();
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player == null || IMinecraft.mc.world == null) {
         this.resetPendingTask();
      } else if (this.state != fun.shpak.util.player.ItemActionExecutor.State.IDLE) {
         this.tickState();
      } else if (this.pendingTask != null && IMinecraft.mc.interactionManager != null) {
         ItemActionTask computedPendingTask = this.pendingTask;
         this.pendingTask = null;
         this.prepareTask(computedPendingTask);
      }
   }

   public boolean isItemCoolingDown(ItemActionTask itemActionTask, ItemStack itemStack) {
      if (!itemStack.isEmpty() && IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(itemStack)) {
         itemActionTask.feedback().cooling();
         return true;
      } else {
         return false;
      }
   }

   public void setState(fun.shpak.util.player.ItemActionExecutor.State inputTotemState) {
      this.beginInventoryTransition(inputTotemState, 2);
   }

   public void setState(fun.shpak.util.player.ItemActionExecutor.State inputTotemState, int count) {
      this.state = inputTotemState;
      this.switchDelay = count;
   }

   public void beginInventoryTransition(fun.shpak.util.player.ItemActionExecutor.State inputTotemState, int count) {
      this.inventoryGridHelper.updateSlots();
      this.state = inputTotemState;
      this.transitionDelayTicks = count;
      this.groundWaitTicks = 0;
   }

   public boolean isOnTaskCooldown(ItemActionTask itemActionTask) {
      Long longValue = this.cooldownMap.get(itemActionTask.key());
      return longValue != null && System.currentTimeMillis() - longValue < itemActionTask.cooldownMs();
   }

   public boolean prepareBundleTask(ItemActionTask inputCurrentTask) {
      int count = InventoryClickUtil.findMatchingBundleSlot(inputCurrentTask.match());
      if (count == -1) {
         return false;
      }

      int count2 = InventoryClickUtil.bundleContainsMatchingItem(IMinecraft.mc.player.getInventory().getStack(count), inputCurrentTask.match());
      if (count2 == -1) {
         return false;
      }

      int count3 = InventoryClickUtil.findEmptySlot(9, 35);
      if (count3 == -1) {
         count3 = InventoryClickUtil.findEmptySlot(0, 8);
      }

      if (count3 == -1) {
         inputCurrentTask.feedback().noSpace();
         return true;
      } else {
         this.currentTask = inputCurrentTask;
         this.sourceSlot = InventoryClickUtil.findEmptySlot();
         this.stagingSlot = count3;
         this.targetSlot = count;
         this.backupSlot = count2;
         this.setState(fun.shpak.util.player.ItemActionExecutor.State.SWAP_IN);
         return true;
      }
   }

   public void usePreparedItem(ItemActionTask itemActionTask, Hand hand, ItemStack itemStack) {
      if (itemActionTask.holdAttack()) {
         ItemUsageManager.tickItemUsage();
      }

      float pitch = itemActionTask.throwDown() ? 90.0F : IMinecraft.mc.player.getPitch();
      this.syncSelectedSlot();
      ((ClientPlayerInteractionManagerInvoker)IMinecraft.mc.interactionManager)
         .whylol$sendSequencedPacket(IMinecraft.mc.world, index -> new PlayerInteractItemC2SPacket(hand, index, IMinecraft.mc.player.getYaw(), pitch));
      this.cooldownMap.put(itemActionTask.key(), System.currentTimeMillis());
      itemActionTask.feedback().used(itemStack);
   }

   public void prepareTask(ItemActionTask inputCurrentTask) {
      if (!this.isOnTaskCooldown(inputCurrentTask)) {
         ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
         if (inputCurrentTask.match().test(mainHandStack)) {
            if (!this.isItemCoolingDown(inputCurrentTask, mainHandStack)) {
               this.usePreparedItem(inputCurrentTask, Hand.MAIN_HAND, mainHandStack.copy());
            }
         } else {
            int computedActiveTotemSlot = InventoryClickUtil.findSlot(inputCurrentTask.match());
            if (computedActiveTotemSlot != -1) {
               if (!this.isItemCoolingDown(inputCurrentTask, IMinecraft.mc.player.getInventory().getStack(computedActiveTotemSlot))) {
                  this.currentTask = inputCurrentTask;
                  this.sourceSlot = InventoryClickUtil.findEmptySlot();
                  this.stagingSlot = computedActiveTotemSlot;
                  if (InventoryClickUtil.isValidHotbarSlot(computedActiveTotemSlot)) {
                     this.selectTaskSlot(computedActiveTotemSlot);
                     this.setState(fun.shpak.util.player.ItemActionExecutor.State.SELECT, 1);
                  } else {
                     this.setState(fun.shpak.util.player.ItemActionExecutor.State.SWAP_IN);
                  }
               }
            } else {
               ItemStack offHandStack = IMinecraft.mc.player.getOffHandStack();
               if (inputCurrentTask.match().test(offHandStack)) {
                  if (!this.isItemCoolingDown(inputCurrentTask, offHandStack)) {
                     this.usePreparedItem(inputCurrentTask, Hand.OFF_HAND, offHandStack.copy());
                  }
               } else if (!inputCurrentTask.searchBundle() || !this.prepareBundleTask(inputCurrentTask)) {
                  inputCurrentTask.feedback().missing();
               }
            }
         }
      }
   }

   public boolean isSwappingSlots() {
      return this.state == fun.shpak.util.player.ItemActionExecutor.State.SWAP_IN || this.state == fun.shpak.util.player.ItemActionExecutor.State.SWAP_BACK;
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null && this.currentTask != null && this.currentTask.bypassMove()) {
         if (this.isSwappingSlots()) {
            IMinecraft.mc.player.setSprinting(false);
            movementInput.setForward(0.0F);
            movementInput.setStrafe(0.0F);
            movementInput.setJump(false);
            movementInput.setSneak(false);
         }
      }
   }

   public void selectTaskSlot(int index) {
      if (InventoryClickUtil.clickSlot(index)) {
         this.syncSelectedSlot();
      }
   }

   public void useSelectedItem() {
      if (InventoryClickUtil.hasMatchingItem(this.currentTask.match())) {
         this.usePreparedItem(this.currentTask, Hand.MAIN_HAND, IMinecraft.mc.player.getMainHandStack().copy());
      } else {
         this.currentTask.feedback().missing();
      }
   }

   public boolean hasSwapCompleted() {
      ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(this.sourceSlot);
      ItemStack computedInventory = IMinecraft.mc.player.getInventory().getStack(this.stagingSlot);
      return !ItemStack.areItemsEqual(inventory, this.originalStack) && ItemStack.areItemsEqual(computedInventory, this.originalStack);
   }

   public boolean canContinueSlotSwap() {
      if (!this.currentTask.bypassMove()) {
         return true;
      }

      IMinecraft.mc.player.setSprinting(false);
      int index = !IMinecraft.mc.player.isOnGround() && !IMinecraft.mc.player.isGliding() && this.groundWaitTicks++ < 2 ? 1 : 0;
      if (index == 0 && !IMinecraft.mc.player.isSprinting()) {
         return --this.transitionDelayTicks <= 0;
      }

      this.transitionDelayTicks = 2;
      return false;
   }

   public void restoreBundleSelection() {
      int count = InventoryClickUtil.toScreenSlot(this.targetSlot);
      IMinecraft.mc.player.playerScreenHandler.selectBundleStack(count, this.backupSlot);
      InventoryClickUtil.selectBundleItem(this.targetSlot, this.backupSlot);
      IMinecraft.mc.interactionManager.clickSlot(0, count, 1, SlotActionType.PICKUP, IMinecraft.mc.player);
      IMinecraft.mc.interactionManager.clickSlot(0, InventoryClickUtil.toScreenSlot(this.stagingSlot), 0, SlotActionType.PICKUP, IMinecraft.mc.player);
   }

   public void syncSelectedSlot() {
      ((ClientPlayerInteractionManagerInvoker)IMinecraft.mc.interactionManager).whylol$syncSelectedSlot();
   }

   public static boolean isInventoryTransitionActive() {
      fun.shpak.util.player.ItemActionExecutor.State state = INSTANCE.state;
      return state == fun.shpak.util.player.ItemActionExecutor.State.SWAP_IN || state == fun.shpak.util.player.ItemActionExecutor.State.SWAP_BACK || state == fun.shpak.util.player.ItemActionExecutor.State.VERIFY;
   }

   public enum State {
      IDLE,
      SELECT,
      HOLD,
      SWAP_IN,
      SWAP_BACK,
      VERIFY;
   }
}
