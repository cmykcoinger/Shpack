package fun.shpak.mixin;

import fun.shpak.module.render.EntityESPModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<S extends EntityRenderState> {
   @Inject(method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderLabelIfPresent(S object, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         EntityESPModule entityESPModule = ModuleCategoryRegistry.entityEspModule;
         if (entityESPModule != null) {
            if (entityESPModule.shouldDrawTags()) {
               callback.cancel();
            }
         }
      }
   }
}
