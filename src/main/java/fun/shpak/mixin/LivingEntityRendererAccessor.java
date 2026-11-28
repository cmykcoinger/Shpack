package fun.shpak.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccessor {
   @Invoker("addFeature")
   boolean shpak$addFeature(FeatureRenderer<?, ?> featureRenderer);

   @Invoker("setupTransforms")
   void shpak$setupTransforms(LivingEntityRenderState livingEntityRenderState, MatrixStack matrices, float amount, float inputAmount);

   @Invoker("scale")
   void shpak$scale(LivingEntityRenderState livingEntityRenderState, MatrixStack matrices);
}
