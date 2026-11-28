package fun.shpak.mixin;

import fun.shpak.event.EventManager;
import fun.shpak.event.EventRotation;
import fun.shpak.module.render.FreeLookModule;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Redirect(method = "update(Lnet/minecraft/world/BlockView;Lnet/minecraft/entity/Entity;ZZF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"))
   private void redirectSetRotation(Camera camera, float yaw, float pitch, BlockView blockView, Entity entity, boolean enabled, boolean inputEnabled, float roll) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      EventRotation event = new EventRotation(yaw, pitch, roll);
      EventManager.call(event);
      float computedYaw = event.getYaw();
      float computedPitch = event.getPitch();
      if (enabled && inputEnabled) {
         computedYaw += 180.0F;
         computedPitch = -computedPitch;
      }

      ((ICameraMixin)camera).setCustomRotation(computedYaw, computedPitch);
   }

   @Redirect(method = "update(Lnet/minecraft/world/BlockView;Lnet/minecraft/entity/Entity;ZZF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F"))
   private float redirectClipToSpace(Camera camera, float amount, BlockView blockView, Entity entity, boolean enabled, boolean inputEnabled, float inputAmount) {
      return !enabled ? ((ICameraMixin)camera).setClipToSpace(amount) : ((ICameraMixin)camera).setClipToSpace(amount);
   }

   @Redirect(method = "update(Lnet/minecraft/world/BlockView;Lnet/minecraft/entity/Entity;ZZF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;moveBy(FFF)V"))
   private void redirectMoveBy(Camera camera, float offsetX, float offsetY, float offsetZ, BlockView blockView, Entity entity, boolean enabled, boolean inputEnabled, float amount) {
      float computedOffsetY = offsetY;
      ((ICameraMixin)camera).setCustomMoveBy(offsetX, computedOffsetY, offsetZ);
   }

   @Inject(method = "update(Lnet/minecraft/world/BlockView;Lnet/minecraft/entity/Entity;ZZF)V", at = @At("TAIL"))
   private void shpak$moveCameraToFreeLook(BlockView blockView, Entity entity, boolean enabled, boolean inputEnabled, float amount, CallbackInfo callback) {
      FreeLookModule freeLookModule = FreeLookModule.INSTANCE;
      if (freeLookModule != null && freeLookModule.isCameraOverrideActive()) {
         ICameraMixin icameraMixin = (ICameraMixin)this;
         icameraMixin.setCustomRotation(freeLookModule.getInterpolatedYaw(), freeLookModule.getInterpolatedPitch());
         icameraMixin.setCustomPos(freeLookModule.getCameraPosition(amount));
      }
   }

   @Inject(method = "isThirdPerson()Z", at = @At("HEAD"), cancellable = true)
   private void shpak$showPlayerWhileFreeLooking(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      if (FreeLookModule.INSTANCE != null && FreeLookModule.INSTANCE.isFreeLookActive()) {
         callbackInfoReturnable.setReturnValue(true);
      }
   }
}
