package fun.shpak.mixin;

import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
   @Inject(method = "renderShadow(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/render/entity/state/EntityRenderState;FFLnet/minecraft/world/WorldView;F)V", at = @At("HEAD"), cancellable = true)
   private static void shpak$renderShadow(
      MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, EntityRenderState entityRenderState, float amount, float inputAmount, WorldView worldView, float firstAmount, CallbackInfo callback
   ) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
         if (removalsModule != null && removalsModule.isFeatureRemoved("Тени")) {
            callback.cancel();
         }
      }
   }
}
