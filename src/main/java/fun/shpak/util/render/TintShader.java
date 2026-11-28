package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;

public class TintShader {
   public void renderTint(int textureId, Framebuffer framebuffer, int colorHex, float amount) {
      if (framebuffer != null && !(amount <= 0.001F)) {
         MinecraftClient instance = MinecraftClient.getInstance();
         ShaderProgram shaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_TINT_KEY);
         if (shaderLoader != null) {
            framebuffer.beginWrite(true);
            ProjectionShader.enableAlphaBlend();
            RenderSystem.setShader(ShapeShaderKeys.GLASS_TINT_KEY);
            ProjectionShader.setUniformFloat(
               shaderLoader,
               "TintColor",
               ProjectionShader.getRedFloat(colorHex),
               ProjectionShader.getGreenFloat(colorHex),
               ProjectionShader.getBlueFloat(colorHex),
               ProjectionShader.getAlphaFloat(colorHex)
            );
            ProjectionShader.setUniformFloat(shaderLoader, "Params1", amount, 0.0F, 0.0F, 0.0F);
            ProjectionShader.setupProjection(0, textureId, true);
            ProjectionShader.bindProjectionMatrix();
         }
      }
   }
}
