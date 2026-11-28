package fun.shpak.util.render;

import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

public final class ProjectionShader {
   public static final Matrix4f ORTHO_MATRIX = new Matrix4f();

   public static void pushProjection() {
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(ORTHO_MATRIX, ProjectionType.ORTHOGRAPHIC);
      Matrix4fStack matrix4fStack = RenderSystem.getModelViewStack();
      matrix4fStack.pushMatrix().identity();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
   }

   public static void endRender() {
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.getModelViewStack().popMatrix();
      RenderSystem.restoreProjectionMatrix();
   }

   public static void applyProjection() {
      RenderSystem.disableBlend();
   }

   public static void enableAdditiveBlend() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 1, 0, 1);
   }

   public static void enableAlphaBlend() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 771, 0, 1);
   }

   public static void enableOneOneBlend() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(1, 1, 0, 1);
   }

   public static void bindProjectionMatrix() {
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bufferBuilder.vertex(ORTHO_MATRIX, -1.0F, -1.0F, 0.0F).texture(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(ORTHO_MATRIX, 1.0F, -1.0F, 0.0F).texture(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(ORTHO_MATRIX, 1.0F, 1.0F, 0.0F).texture(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(ORTHO_MATRIX, -1.0F, 1.0F, 0.0F).texture(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public static void setUniformFloat(ShaderProgram shader, String text, float... floatValues) {
      if (shader != null) {
         GlUniform uniform = shader.getUniform(text);
         if (uniform != null) {
            switch (floatValues.length) {
               case 1:
                  uniform.set(floatValues[0]);
                  break;
               case 2:
                  uniform.set(floatValues[0], floatValues[1]);
                  break;
               case 3:
                  uniform.set(floatValues[0], floatValues[1], floatValues[2]);
                  break;
               case 4:
                  uniform.set(floatValues[0], floatValues[1], floatValues[2], floatValues[3]);
            }
         }
      }
   }

   public static void setupProjection(int textureUnit, int textureId, boolean linearFilter) {
      RenderSystem.setShaderTexture(textureUnit, textureId);
      GL11.glBindTexture(3553, textureId);
      int filterMode = linearFilter ? 9729 : 9728;
      GL11.glTexParameteri(3553, 10241, filterMode);
      GL11.glTexParameteri(3553, 10240, filterMode);
   }

   public static void beginRender(int textureCount) {
      for (int index = 0; index < textureCount; index++) {
         RenderSystem.setShaderTexture(index, 0);
      }
   }

   public static float getRedFloat(int colorHex) {
      return (colorHex >> 16 & 0xFF) / 255.0F;
   }

   public static float getGreenFloat(int colorHex) {
      return (colorHex >> 8 & 0xFF) / 255.0F;
   }

   public static float getBlueFloat(int colorHex) {
      return (colorHex & 0xFF) / 255.0F;
   }

   public static float getAlphaFloat(int colorHex) {
      return (colorHex >>> 24 & 0xFF) / 255.0F;
   }

   public static float getScreenRatio() {
      return (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
   }
}
