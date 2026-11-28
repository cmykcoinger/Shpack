package fun.shpak.mixin;

import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
   @Inject(method = "renderFireOverlay(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V", at = @At("HEAD"), cancellable = true)
   private static void shpak$renderFireOverlay(MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
         if (removalsModule != null && removalsModule.isFeatureRemoved("Огонь")) {
            callback.cancel();
         }
      }
   }

   @Inject(method = "renderInWallOverlay(Lnet/minecraft/client/texture/Sprite;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V", at = @At("HEAD"), cancellable = true)
   private static void shpak$renderInWallOverlay(Sprite sprite, MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
         if (removalsModule != null && removalsModule.isFeatureRemoved("Оверлей в блоке")) {
            callback.cancel();
         }
      }
   }
}
