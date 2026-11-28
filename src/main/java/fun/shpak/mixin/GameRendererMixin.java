package fun.shpak.mixin;

import fun.shpak.event.EventAspectRatio;
import fun.shpak.event.EventBlockInteract;
import fun.shpak.event.EventManager;
import fun.shpak.module.render.FullBrightModule;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.system.ClientLogger;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Inject(method = "renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V", at = @At("HEAD"))
   private void shpak$preRenderHand(Camera camera, float amount, Matrix4f projectionMatrix, CallbackInfo callback) {
      try {
         EventManager.call(new EventBlockInteract(EventBlockInteract.Type.PRE));
      } catch (Exception exception) {
         ClientLogger.logException("handPre", "Обработчик EventHand.PRE упал", exception);
      }
   }

   @Inject(
      method = "renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/hud/InGameOverlayRenderer;renderOverlays(Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V"
      )
   )
   private void shpak$postRenderHand(Camera camera, float amount, Matrix4f projectionMatrix, CallbackInfo callback) {
      try {
         EventManager.call(new EventBlockInteract(EventBlockInteract.Type.POST));
      } catch (Exception exception) {
         ClientLogger.logException("handPost", "Обработчик EventHand.POST упал", exception);
      }
   }

   @Inject(method = "getBasicProjectionMatrix(F)Lorg/joml/Matrix4f;", at = @At("TAIL"), cancellable = true)
   private void shpak$aspectRatio(float amount, CallbackInfoReturnable<Matrix4f> callback) {
      if (EventManager.hasListeners(EventAspectRatio.class)) {
         EventAspectRatio event = new EventAspectRatio();
         event.dispatch();
         if (event.isCancelled()) {
            Matrix4f projectionMatrix = new Matrix4f();
            projectionMatrix.perspective(amount * (float) (Math.PI / 180.0), event.getRatio(), 0.05F, ((GameRenderer)(Object)this).getFarPlaneDistance());
            callback.setReturnValue(projectionMatrix);
         }
      }
   }

   @Inject(method = "showFloatingItem(Lnet/minecraft/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$hideTotemAnimation(ItemStack itemStack, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null && itemStack != null && itemStack.isOf(Items.TOTEM_OF_UNDYING)) {
         RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
         if (removalsModule != null && removalsModule.isOverlayRemoved()) {
            callback.cancel();
         }
      }
   }

   @Inject(method = "getNightVisionStrength(Lnet/minecraft/entity/LivingEntity;F)F", at = @At("HEAD"), cancellable = true)
   private static void shpak$fullBrightStrength(LivingEntity target, float amount, CallbackInfoReturnable<Float> callbackInfoReturnable) {
      FullBrightModule fullBrightModule = FullBrightModule.INSTANCE;
      if (fullBrightModule.isEnabled()) {
         callbackInfoReturnable.setReturnValue(fullBrightModule.getBrightnessMultiplier());
      }
   }
}
