package fun.shpak.util.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.movement.InventoryWalkModule;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.util.system.PacketQueueManager;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.BundleItemSelectedC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientTickEndC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public final class ItemUsageManager implements IMinecraft {
   public static final ItemUsageManager INSTANCE = new ItemUsageManager();

   public final Map<String, Long> stringMap = new HashMap<>();
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public ItemActionTask currentTask;
   public int useCooldown;
   public int taskStageIndex;
   public int taskDelay = -1;
   public ItemActionTask activeTask;
   public boolean taskActive;
   public int previousSlot = -1;
   public int actionStep = -1;
   public long itemUseStartTime;
   public int interactDelay;
   public boolean isSwitching;
   public int packetSequenceId;

   public static void cancelCurrentTask() {
      INSTANCE.clearCurrentTask();
      INSTANCE.stringMap.clear();
      fun.shpak.util.player.ItemActionExecutor.reset();
   }

   public static boolean isBusy() {
      return INSTANCE.useCooldown != 0 || fun.shpak.util.player.ItemActionExecutor.isBusy();
   }

   public static void useItem(ItemActionTask inputCurrentTask) {
      if (inputCurrentTask != null && !isBusy()) {
         if (fun.shpak.util.player.ItemActionExecutor.usesGrimInventoryWalk()) {
            fun.shpak.util.player.ItemActionExecutor.setPendingTask(inputCurrentTask);
         } else {
            INSTANCE.currentTask = inputCurrentTask;
         }
      }
   }

   public static void flushPendingUse() {
      INSTANCE.tickTasks();
      INSTANCE.interactDelay = 2;
      InventoryClickUtil.syncInventory();
   }

   public static int getAdjacentHotbarSlot(int slotIndex) {
      return slotIndex < 8 ? slotIndex + 1 : slotIndex - 1;
   }

   public static boolean isOnGround() {
      return isSpookyTime() && INSTANCE.isSwitching;
   }

   public static boolean isSpookyTimeAlias() {
      return isSpookyTime();
   }

   public void startTask(ItemActionTask itemActionTask) {
      this.stringMap.put(itemActionTask.key(), System.currentTimeMillis());
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.interactDelay > 0) {
            this.interactDelay--;
         }

         if (this.useCooldown != 0) {
            this.abortTasks();
         } else if (this.currentTask != null && IMinecraft.mc.interactionManager != null) {
            if (!isSpookyTime() || !this.isUsingItem()) {
               ItemActionTask computedCurrentTask = this.currentTask;
               this.currentTask = null;
               this.completeTask(computedCurrentTask);
            }
         }
      } else {
         this.clearCurrentTask();
      }
   }

   public void prepareTask(ItemActionTask itemActionTask) {
      if (itemActionTask.throwDown()) {
         this.tickTasks();
      }

      if (itemActionTask.holdAttack()) {
         this.interactDelay = 2;
      }
   }

   public static int findEmptyInventorySlot() {
      int emptySlot = InventoryClickUtil.findEmptySlot(9, 35);
      return emptySlot != -1 ? emptySlot : InventoryClickUtil.findEmptySlot(0, 8);
   }

   public void queueTask(ItemActionTask itemActionTask, int count) {
      InventoryClickUtil.quickMoveSlot(count);
      if (InventoryClickUtil.hasMatchingItem(itemActionTask.match())) {
         ItemStack itemStack = IMinecraft.mc.player.getMainHandStack().copy();
         this.applyItemAction(itemActionTask);
         this.startTask(itemActionTask);
         itemActionTask.feedback().used(itemStack);
      } else {
         itemActionTask.feedback().missing();
      }

      InventoryClickUtil.quickMoveSlot(count);
   }

   public void switchSlot(int count) {
      this.inventoryGridHelper.updateSlots();
      this.taskStageIndex = 1;
      this.useCooldown = count;
   }

   public boolean isUsingItem() {
      if (!this.isSwitching) {
         this.packetSequenceId = 0;
         return false;
      }

      if (++this.packetSequenceId <= 10) {
         return true;
      }

      this.packetSequenceId = 0;
      return false;
   }

   public boolean canUseItemInHand(ItemActionTask itemActionTask, ItemStack itemStack, Hand hand) {
      if (itemStack == null || itemStack.isEmpty() || !itemActionTask.match().test(itemStack)) {
         return false;
      }

      if (this.isMatchingItem(itemStack)) {
         itemActionTask.feedback().cooling();
         return true;
      }

      ItemStack itemStack3 = itemStack.copy();
      this.prepareTask(itemActionTask);
      if (hand == Hand.OFF_HAND) {
         InventoryClickUtil.interactItem(Hand.OFF_HAND);
      } else {
         InventoryClickUtil.syncInventory();
      }

      this.startTask(itemActionTask);
      itemActionTask.feedback().used(itemStack3);
      return true;
   }

   public static boolean isSpookyTime() {
      InventoryWalkModule inventoryWalkModule = InventoryWalkModule.INSTANCE;
      return inventoryWalkModule != null && inventoryWalkModule.isEnabled() && inventoryWalkModule.walkModeSetting.is("SpookyTime");
   }

   public void onOutgoingPacket(EventPacket event) {
      if (!event.isCancelled()) {
         Packet packet = event.getPacket();
         if (!(packet instanceof PlayerMoveC2SPacket) && !(packet instanceof ClientTickEndC2SPacket)) {
            if (packet instanceof ClientCommandC2SPacket clientCommandC2SPacket) {
               switch (clientCommandC2SPacket.getMode()) {
                  case START_SPRINTING:
                  case STOP_SPRINTING:
                  case PRESS_SHIFT_KEY:
                  case RELEASE_SHIFT_KEY:
                     this.isSwitching = true;
               }
            }
         } else {
            this.isSwitching = false;
         }
      }
   }

   public static void tickItemUsage() {
      INSTANCE.interactDelay = 2;
   }

   public boolean isMatchingItem(ItemStack itemStack) {
      return IMinecraft.mc.player != null && itemStack != null && !itemStack.isEmpty() && IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(itemStack);
   }

   public void clearCurrentTask() {
      this.currentTask = null;
      this.useCooldown = 0;
      this.taskStageIndex = 0;
      this.taskDelay = -1;
      this.activeTask = null;
      this.taskActive = false;
      this.previousSlot = this.actionStep = -1;
      this.itemUseStartTime = 0L;
      this.isSwitching = false;
      this.packetSequenceId = 0;
      this.inventoryGridHelper.clearGrid();
   }

   public void tickTasks() {
      this.itemUseStartTime = System.currentTimeMillis() + 500L;
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.SEND) {
         this.onOutgoingPacket(event);
         if (IMinecraft.mc.player != null && System.currentTimeMillis() < this.itemUseStartTime) {
            if (event.getPacket() instanceof PlayerInteractItemC2SPacket playerInteractItemC2SPacket) {
               this.itemUseStartTime = 0L;
               event.cancel();
               PacketQueueManager.sendPacket(new PlayerInteractItemC2SPacket(playerInteractItemC2SPacket.getHand(), playerInteractItemC2SPacket.getSequence(), playerInteractItemC2SPacket.getYaw(), 90.0F));
            }
         }
      }
   }

   public void executeTask(ItemActionTask itemActionTask, int index) {
      ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
      if (this.isMatchingItem(inventory)) {
         itemActionTask.feedback().cooling();
      } else {
         int emptySlot = InventoryClickUtil.findEmptySlot();
         InventoryClickUtil.swapToHotbar(index);
         this.prepareTask(itemActionTask);
         InventoryClickUtil.syncInventory();
         InventoryClickUtil.swapToHotbar(emptySlot);
         this.startTask(itemActionTask);
         itemActionTask.feedback().used(inventory);
      }
   }

   public boolean isTaskActive(ItemActionTask inputActiveTask) {
      int computedTaskDelay = InventoryClickUtil.findMatchingBundleSlot(inputActiveTask.match());
      if (computedTaskDelay == -1) {
         return false;
      } else {
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(computedTaskDelay);
         int computedPreviousSlot = InventoryClickUtil.bundleContainsMatchingItem(inventory, inputActiveTask.match());
         if (computedPreviousSlot == -1) {
            return false;
         } else {
            BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)inventory.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (bundleContentsComponent == null || computedPreviousSlot >= bundleContentsComponent.size()) {
               return false;
            } else if (this.isMatchingItem(bundleContentsComponent.get(computedPreviousSlot))) {
               inputActiveTask.feedback().cooling();
               return true;
            } else {
               int computedActionStep = findEmptyInventorySlot();
               if (computedActionStep == -1) {
                  inputActiveTask.feedback().noSpace();
                  return true;
               } else {
                  this.activeTask = inputActiveTask;
                  this.taskDelay = computedTaskDelay;
                  this.taskActive = true;
                  this.previousSlot = computedPreviousSlot;
                  this.actionStep = computedActionStep;
                  if (!isSpookyTime()) {
                     this.useBundleItem();
                     this.setActiveTask();
                     return true;
                  } else {
                     this.switchSlot(1);
                     return true;
                  }
               }
            }
         }
      }
   }

   public void abortTasks() {
      switch (this.useCooldown) {
         case 1:
            IMinecraft.mc.player.setSprinting(false);
            if (this.isUsingItem()) {
               return;
            }

            if (--this.taskStageIndex > 0) {
               return;
            }

            if (this.taskActive) {
               this.useBundleItem();
               this.switchSlot(2);
               return;
            }

            if (this.hasActiveTasks()) {
               this.resetQueue();
               this.switchSlot(2);
               return;
            }

            this.queueTask(this.activeTask, this.taskDelay);
            this.switchSlot(2);
            break;
         case 2:
            IMinecraft.mc.player.setSprinting(false);
            if (--this.taskStageIndex > 0) {
               return;
            }

            this.inventoryGridHelper.clearGrid();
            this.clearCurrentTask();
            break;
         default:
            this.clearCurrentTask();
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (this.useCooldown != 0 && IMinecraft.mc.player != null && this.activeTask != null && this.activeTask.bypassMove()) {
         IMinecraft.mc.player.setSprinting(false);
         movementInput.setForward(0.0F);
         movementInput.setStrafe(0.0F);
         movementInput.setJump(false);
         movementInput.setSneak(false);
      }
   }

   public void completeTask(ItemActionTask inputActiveTask) {
      if (!this.isTaskValid(inputActiveTask)) {
         if (!this.canUseItemInHand(inputActiveTask, IMinecraft.mc.player.getMainHandStack(), Hand.MAIN_HAND)) {
            int computedTaskDelay = InventoryClickUtil.findSlot(inputActiveTask.match());
            if (InventoryClickUtil.isValidHotbarSlot(computedTaskDelay)) {
               this.executeTask(inputActiveTask, computedTaskDelay);
            } else if (computedTaskDelay != -1) {
               ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(computedTaskDelay);
               if (this.isMatchingItem(inventory)) {
                  inputActiveTask.feedback().cooling();
               } else if (!isSpookyTime()) {
                  this.queueTask(inputActiveTask, computedTaskDelay);
               } else {
                  this.activeTask = inputActiveTask;
                  this.taskDelay = computedTaskDelay;
                  this.taskActive = false;
                  this.switchSlot(1);
               }
            } else if (!this.canUseItemInHand(inputActiveTask, IMinecraft.mc.player.getOffHandStack(), Hand.OFF_HAND)) {
               if (!inputActiveTask.searchBundle() || !this.isTaskActive(inputActiveTask)) {
                  inputActiveTask.feedback().missing();
               }
            }
         }
      }
   }

   public boolean isTaskValid(ItemActionTask itemActionTask) {
      Long longValue = this.stringMap.get(itemActionTask.key());
      return longValue != null && System.currentTimeMillis() - longValue < itemActionTask.cooldownMs();
   }

   public void useBundleItem() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null && IMinecraft.mc.getNetworkHandler() != null) {
         int index = IMinecraft.mc.player.getInventory().selectedSlot;
         int computedIndex = InventoryClickUtil.toScreenSlot(this.taskDelay);
         int firstIndex = InventoryClickUtil.toScreenSlot(this.actionStep);
         ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(this.taskDelay);
         BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)inventory.get(DataComponentTypes.BUNDLE_CONTENTS);
         ItemStack size = bundleContentsComponent != null && this.previousSlot >= 0 && this.previousSlot < bundleContentsComponent.size() ? bundleContentsComponent.get(this.previousSlot).copy() : null;
         IMinecraft.mc.player.playerScreenHandler.selectBundleStack(computedIndex, this.previousSlot);
         IMinecraft.mc.getNetworkHandler().sendPacket(new BundleItemSelectedC2SPacket(computedIndex, this.previousSlot));
         IMinecraft.mc.interactionManager.clickSlot(0, computedIndex, 1, SlotActionType.PICKUP, IMinecraft.mc.player);
         IMinecraft.mc.interactionManager.clickSlot(0, firstIndex, 0, SlotActionType.PICKUP, IMinecraft.mc.player);
         if (this.actionStep < 9) {
            IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
            InventoryClickUtil.swapToHotbar(this.actionStep);
            this.applyItemAction(this.activeTask);
            InventoryClickUtil.swapToHotbar(index);
         } else {
            IMinecraft.mc.interactionManager.clickSlot(0, firstIndex, index, SlotActionType.SWAP, IMinecraft.mc.player);
            this.applyItemAction(this.activeTask);
            IMinecraft.mc.interactionManager.clickSlot(0, firstIndex, index, SlotActionType.SWAP, IMinecraft.mc.player);
            IMinecraft.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
         }

         this.startTask(this.activeTask);
         this.activeTask.feedback().used(size);
      }
   }

   public void resetQueue() {
      int emptySlot = InventoryClickUtil.findEmptySlot();
      if (emptySlot == -1) {
         this.activeTask.feedback().missing();
      } else {
         int index = getAdjacentHotbarSlot(emptySlot);
         if (!InventoryClickUtil.swapSlots(this.taskDelay, index)) {
            this.activeTask.feedback().missing();
         } else {
            ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(index);
            if (this.activeTask.match().test(inventory)) {
               this.executeTask(this.activeTask, index);
            } else {
               this.activeTask.feedback().missing();
            }

            InventoryClickUtil.swapSlots(this.taskDelay, index);
         }
      }
   }

   public void setActiveTask() {
      this.activeTask = null;
      this.taskDelay = -1;
      this.taskActive = false;
      this.previousSlot = this.actionStep = -1;
   }

   public boolean hasActiveTasks() {
      return isSpookyTime();
   }

   public void applyItemAction(ItemActionTask itemActionTask) {
      this.prepareTask(itemActionTask);
      InventoryClickUtil.syncInventory();
   }

   public static boolean isInteractionDelayed() {
      return INSTANCE.interactDelay > 0;
   }
}
