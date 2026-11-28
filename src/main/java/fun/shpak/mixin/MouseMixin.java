package fun.shpak.mixin;

import fun.shpak.event.EventManager;
import fun.shpak.event.EventMotion;
import fun.shpak.module.player.AutoExpModule;
import fun.shpak.util.input.MouseMotionTracker;
import fun.shpak.util.player.ItemActionExecutor;
import fun.shpak.util.system.KeyNameUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.util.math.Smoother;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {
   @Shadow
   @Final
   private MinecraftClient client;
   @Shadow
   private double cursorDeltaX;
   @Shadow
   private double cursorDeltaY;
   @Shadow
   private Smoother cursorXSmoother;
   @Shadow
   private Smoother cursorYSmoother;

   @Inject(method = "onMouseButton(JIII)V", at = @At("HEAD"), cancellable = false)
   private void onMouseButton(long timestamp, int button, int action, int index, CallbackInfo callback) {
      try {
         if (this.client.player == null) {
            return;
         }

         int computedButton = button;
         int computedIndex = action == 1 ? 1 : 0;
         KeyNameUtil.onMouseButton(computedButton, computedIndex);
      } catch (Exception exception) {
      }
   }

   @Inject(method = "onMouseScroll(JDD)V", at = @At("HEAD"), cancellable = true)
   private void onMouseScroll(long timestamp, double amount, double inputAmount, CallbackInfo callbackInfo) {
      if (timestamp == this.client.getWindow().getHandle()
         && this.client.currentScreen == null
         && this.client.player != null
         && (AutoExpModule.isActive() || fun.shpak.util.player.ItemActionExecutor.isInventoryTransitionActive())) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "updateMouse(D)V", at = @At("HEAD"), cancellable = true)
   private void onUpdateMouse(double amount, CallbackInfo callback) {
      try {
         if (this.client.player == null) {
            return;
         }

         double computedAmount = (Double)this.client.options.getMouseSensitivity().getValue() * 0.6 + 0.2;
         double firstAmount = computedAmount * computedAmount * computedAmount * 8.0;
         double deltaX;
         double secondAmount;
         if (this.client.options.smoothCameraEnabled) {
            deltaX = this.cursorXSmoother.smooth(this.cursorDeltaX * firstAmount, amount * firstAmount);
            secondAmount = this.cursorYSmoother.smooth(this.cursorDeltaY * firstAmount, amount * firstAmount);
         } else if (this.client.options.getPerspective().isFirstPerson() && this.client.player.isUsingSpyglass()) {
            this.cursorXSmoother.clear();
            this.cursorYSmoother.clear();
            deltaX = this.cursorDeltaX * computedAmount * computedAmount * computedAmount;
            secondAmount = this.cursorDeltaY * computedAmount * computedAmount * computedAmount;
         } else {
            this.cursorXSmoother.clear();
            this.cursorYSmoother.clear();
            deltaX = this.cursorDeltaX * firstAmount;
            secondAmount = this.cursorDeltaY * firstAmount;
         }

         int index = this.client.options.getInvertYMouse().getValue() ? -1 : 1;
         fun.shpak.util.input.MouseMotionTracker.onMouseDelta(deltaX, secondAmount * index);
         EventMotion event = new EventMotion(deltaX, secondAmount * index);
         EventManager.call(event);
         if (!event.isCancelled()) {
            this.client.getTutorialManager().onUpdateMouse(event.getDeltaX(), event.getDeltaY());
            this.client.player.changeLookDirection(event.getDeltaX(), event.getDeltaY());
         }

         this.cursorDeltaX = 0.0;
         this.cursorDeltaY = 0.0;
         callback.cancel();
      } catch (Exception exception) {
      }
   }
}
