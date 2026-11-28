package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;

public class OutlineShader {

   public final SimpleFramebuffer[] outlineFramebuffers = new SimpleFramebuffer[3];
   public int outlinePassCount;
   public int outlineWidthInt;
   public boolean outlineVisible = false;
   public float outlineRadius = 0.04F;
   public float outlineAlpha = 5.0F;

   public void setOutlineVisible(boolean enabled) {
      this.outlineVisible = enabled;
   }

   public void setOutlineRadius(float amount) {
      this.outlineRadius = Math.max(0.005F, amount);
   }

   public void setOutlineAlpha(float amount) {
      this.outlineAlpha = Math.max(0.5F, amount);
   }

   public void renderOutline(int textureId, Framebuffer framebuffer, int inputOutlinePassCount, int inputOutlineWidthInt, float amount, int index, int inputIndex, int colorHex, int inputTextureId, boolean enabled) {
      if (framebuffer != null && textureId != 0) {
         MinecraftClient instance = MinecraftClient.getInstance();
         ShaderProgram shaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_OUTLINE_DOWN_KEY);
         ShaderProgram computedShaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_OUTLINE_UP_KEY);
         ShaderProgram firstShaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_OUTLINE_COMBINE_KEY);
         if (shaderLoader != null && computedShaderLoader != null && firstShaderLoader != null) {
            this.initFramebuffers(inputOutlinePassCount, inputOutlineWidthInt);
            if (this.outlineFramebuffers[0] != null) {
               int computedTextureId = textureId;
               int computedIndex = inputOutlinePassCount;
               int firstIndex = inputOutlineWidthInt;

               for (int secondIndex = 0; secondIndex < 3; secondIndex++) {
                  SimpleFramebuffer simpleFramebuffer = this.outlineFramebuffers[secondIndex];
                  simpleFramebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                  simpleFramebuffer.clear();
                  simpleFramebuffer.beginWrite(true);
                  ProjectionShader.applyProjection();
                  RenderSystem.setShader(ShapeShaderKeys.GLASS_OUTLINE_DOWN_KEY);
                  ProjectionShader.setUniformFloat(shaderLoader, "HalfPixel", 0.5F / computedIndex, 0.5F / firstIndex);
                  ProjectionShader.setupProjection(0, computedTextureId, true);
                  ProjectionShader.bindProjectionMatrix();
                  computedTextureId = simpleFramebuffer.getColorAttachment();
                  computedIndex = simpleFramebuffer.textureWidth;
                  firstIndex = simpleFramebuffer.textureHeight;
               }

               float computedAmount = Math.max(0.5F, amount / 4.0F);
               float firstAmount = Math.min(computedAmount, 4.0F);

               for (int thirdIndex = 2; thirdIndex > 0; thirdIndex--) {
                  SimpleFramebuffer computedSimpleFramebuffer = this.outlineFramebuffers[thirdIndex];
                  SimpleFramebuffer firstSimpleFramebuffer = this.outlineFramebuffers[thirdIndex - 1];
                  firstSimpleFramebuffer.beginWrite(true);
                  ProjectionShader.applyProjection();
                  RenderSystem.setShader(ShapeShaderKeys.GLASS_OUTLINE_UP_KEY);
                  ProjectionShader.setUniformFloat(computedShaderLoader, "HalfPixel", 0.5F / computedSimpleFramebuffer.textureWidth, 0.5F / computedSimpleFramebuffer.textureHeight);
                  ProjectionShader.setUniformFloat(computedShaderLoader, "Offset", firstAmount);
                  ProjectionShader.setupProjection(0, computedSimpleFramebuffer.getColorAttachment(), true);
                  ProjectionShader.bindProjectionMatrix();
               }

               long timestamp = (long)(this.outlineAlpha * 1000.0F);
               float currentTimeMillis = timestamp <= 0L ? 0.0F : (float)(System.currentTimeMillis() % timestamp) / (float)timestamp;
               float secondAmount = Math.max(8.0F, amount + index + 6.0F);
               framebuffer.beginWrite(true);
               ProjectionShader.enableAdditiveBlend();
               RenderSystem.setShader(ShapeShaderKeys.GLASS_OUTLINE_COMBINE_KEY);
               ProjectionShader.setUniformFloat(
                  firstShaderLoader,
                  "OutlineColor",
                  ProjectionShader.getRedFloat(colorHex),
                  ProjectionShader.getGreenFloat(colorHex),
                  ProjectionShader.getBlueFloat(colorHex),
                  ProjectionShader.getAlphaFloat(colorHex)
               );
               ProjectionShader.setUniformFloat(firstShaderLoader, "Params1", 1.0F / inputOutlinePassCount, 1.0F / inputOutlineWidthInt, index, 0.0F);
               ProjectionShader.setUniformFloat(firstShaderLoader, "Params2", inputIndex, 0.0F, currentTimeMillis, this.outlineVisible ? 1.0F : 0.0F);
               ProjectionShader.setUniformFloat(firstShaderLoader, "Params3", this.outlineRadius, enabled ? 1.0F : 0.0F, secondAmount, 0.0F);
               ProjectionShader.setupProjection(0, textureId, true);
               ProjectionShader.setupProjection(1, this.outlineFramebuffers[0].getColorAttachment(), true);
               ProjectionShader.setupProjection(2, inputTextureId, true);
               ProjectionShader.bindProjectionMatrix();
            }
         }
      }
   }

   public void initFramebuffers(int inputOutlinePassCount, int inputOutlineWidthInt) {
      if (this.outlineFramebuffers[0] == null || inputOutlinePassCount != this.outlinePassCount || inputOutlineWidthInt != this.outlineWidthInt) {
         this.deleteFramebuffers();
         int index = inputOutlinePassCount;
         int computedIndex = inputOutlineWidthInt;

         for (int firstIndex = 0; firstIndex < 3; firstIndex++) {
            index = Math.max(1, index / 2);
            computedIndex = Math.max(1, computedIndex / 2);
            this.outlineFramebuffers[firstIndex] = new SimpleFramebuffer(index, computedIndex, false);
         }

         this.outlinePassCount = inputOutlinePassCount;
         this.outlineWidthInt = inputOutlineWidthInt;
      }
   }

   public void deleteFramebuffers() {
      for (int index = 0; index < 3; index++) {
         if (this.outlineFramebuffers[index] != null) {
            this.outlineFramebuffers[index].delete();
            this.outlineFramebuffers[index] = null;
         }
      }

      this.outlinePassCount = 0;
      this.outlineWidthInt = 0;
   }
}
