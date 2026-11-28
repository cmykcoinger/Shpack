package fun.shpak.mixin;

import fun.shpak.event.EventManager;
import fun.shpak.event.EventMovementInput;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   @Inject(method = "tick()V", at = @At("TAIL"))
   private void onTickTail(CallbackInfo callback) {
      if (EventManager.hasListeners(EventMovementInput.class)) {
         EventMovementInput movementInput = new EventMovementInput(this.movementForward, this.movementSideways, this.playerInput.jump(), this.playerInput.sneak());
         movementInput.dispatch();
         float forward = movementInput.getForward();
         float strafe = movementInput.getStrafe();
         boolean enabled = forward > 0.0F;
         boolean computedEnabled = this.playerInput.sprint() && enabled;
         this.playerInput = new PlayerInput(forward > 0.0F, forward < 0.0F, strafe > 0.0F, strafe < 0.0F, movementInput.isJump(), movementInput.isSneak(), computedEnabled);
         this.movementForward = forward;
         this.movementSideways = strafe;
         if (mc.player != null && !enabled && mc.player.isSprinting()) {
            mc.player.setSprinting(false);
         }
      }
   }
}
