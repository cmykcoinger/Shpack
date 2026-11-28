package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;

public class OutlineShaderPass {
   public boolean renderMaskPass(Framebuffer Framebuffer2, int tex0, int tex1, int tex2, int textureId) {
      if (Framebuffer2 == null) {
         return false;
      }

      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      ShaderProgram shaderProgram = minecraftClient.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_MASK_DIFF_KEY);
      if (shaderProgram == null) {
         return false;
      }

      Framebuffer2.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      Framebuffer2.clear();
      Framebuffer2.beginWrite(true);
      ProjectionShader.applyProjection();
      RenderSystem.setShader(ShapeShaderKeys.GLASS_MASK_DIFF_KEY);
      ProjectionShader.setupProjection(0, tex0, true);
      ProjectionShader.setupProjection(1, tex1, true);
      ProjectionShader.setupProjection(2, tex2, false);
      ProjectionShader.setupProjection(3, textureId, false);
      ProjectionShader.bindProjectionMatrix();
      return true;
   }
}
