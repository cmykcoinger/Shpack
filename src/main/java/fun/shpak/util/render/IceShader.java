package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;

public class IceShader {
   public void renderGlassComposite(
      Framebuffer framebuffer,
      int textureId,
      int inputTextureId,
      int firstTextureId,
      int index,
      int inputIndex,
      float amount,
      boolean enabled,
      int colorHex,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      float eighthAmount,
      float ninthAmount
   ) {
      if (framebuffer != null) {
         MinecraftClient instance = MinecraftClient.getInstance();
         ShaderProgram shaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_COMPOSITE_KEY);
         if (shaderLoader != null) {
            framebuffer.beginWrite(true);
            ProjectionShader.applyProjection();
            RenderSystem.setShader(ShapeShaderKeys.GLASS_COMPOSITE_KEY);
            ProjectionShader.setUniformFloat(shaderLoader, "Resolution", index, inputIndex, amount, enabled ? 1.0F : 0.0F);
            ProjectionShader.setUniformFloat(
               shaderLoader,
               "TintColor",
               ProjectionShader.getRedFloat(colorHex),
               ProjectionShader.getGreenFloat(colorHex),
               ProjectionShader.getBlueFloat(colorHex),
               ProjectionShader.getAlphaFloat(colorHex)
            );
            ProjectionShader.setUniformFloat(shaderLoader, "Settings", inputAmount, firstAmount, secondAmount, 0.0F);
            ProjectionShader.setUniformFloat(shaderLoader, "IceParams", ProjectionShader.getScreenRatio(), thirdAmount, fourthAmount, fifthAmount);
            ProjectionShader.setUniformFloat(shaderLoader, "SmokeParams", sixthAmount, seventhAmount, eighthAmount, ninthAmount);
            ProjectionShader.setupProjection(0, textureId, true);
            ProjectionShader.setupProjection(1, inputTextureId, true);
            ProjectionShader.setupProjection(2, firstTextureId, true);
            ProjectionShader.bindProjectionMatrix();
         }
      }
   }
}
