package fun.shpak.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.module.render.CustomWorldModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.render.TextRenderHelper;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
   @Shadow
   @Final
   private VertexBuffer darkSkyBuffer;

   @Inject(method = "renderSky(FFF)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderSky(float amount, float inputAmount, float firstAmount, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         boolean enabled = ModuleCategoryRegistry.skyModule != null && ModuleCategoryRegistry.skyModule.isEnabled();
         if (enabled && ModuleCategoryRegistry.skyModule != null && ModuleCategoryRegistry.skyModule.renderCustomSky()) {
            callback.cancel();
         }
      }
   }

   @Inject(method = "renderSkyDark(Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderSkyDark(MatrixStack matrices, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         CustomWorldModule customWorldModule = ModuleCategoryRegistry.customWorldModule;
         boolean enabled = ModuleCategoryRegistry.skyModule != null && ModuleCategoryRegistry.skyModule.isEnabled();
         if (customWorldModule != null && customWorldModule.isCustomFogEnabled()) {
            int color = customWorldModule.getSkyFogColor(null);
            RenderSystem.setShaderColor(TextRenderHelper.getRedFloat(color), TextRenderHelper.getGreenFloat(color), TextRenderHelper.getBlueFloat(color), 1.0F);
            matrices.push();
            matrices.translate(0.0F, 12.0F, 0.0F);
            this.darkSkyBuffer.draw(RenderLayer.getSky());
            matrices.pop();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            callback.cancel();
         } else if (enabled) {
            int computedColor = ModuleCategoryRegistry.skyModule != null ? ModuleCategoryRegistry.skyModule.getStormColor() : -13420483;
            RenderSystem.setShaderColor(TextRenderHelper.getRedFloat(computedColor), TextRenderHelper.getGreenFloat(computedColor), TextRenderHelper.getBlueFloat(computedColor), 1.0F);
            matrices.push();
            matrices.translate(0.0F, 12.0F, 0.0F);
            this.darkSkyBuffer.draw(RenderLayer.getSky());
            matrices.pop();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            callback.cancel();
         }
      }
   }

   @Inject(method = "renderCelestialBodies(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;FIFFLnet/minecraft/client/render/Fog;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderCelestialBodies(MatrixStack matrices, Immediate immediate, float amount, int index, float inputAmount, float firstAmount, Fog fog, CallbackInfo callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         boolean enabled = ModuleCategoryRegistry.skyModule != null && ModuleCategoryRegistry.skyModule.isEnabled();
         if (enabled) {
            callback.cancel();
         }
      }
   }
}
