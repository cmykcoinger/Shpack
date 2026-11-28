package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.SimpleFramebuffer;

public class BlurShader {

   public final SimpleFramebuffer[] downsampleBuffers = new SimpleFramebuffer[8];
   public final SimpleFramebuffer[] upsampleBuffers = new SimpleFramebuffer[8];
   public SimpleFramebuffer blurFramebuffer;
   public int framebufferWidth;
   public int framebufferHeight;

   public Framebuffer blurTexture(int index, int inputCount, int inputCount2, int inputIndex, float amount) {
      if (index != 0 && inputCount > 0 && inputCount2 > 0) {
         MinecraftClient instance = MinecraftClient.getInstance();
         ShaderProgram shaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_KAWASE_DOWN_KEY);
         ShaderProgram computedShaderLoader = instance.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GLASS_KAWASE_UP_KEY);
         if (shaderLoader != null && computedShaderLoader != null) {
            this.resizeFramebuffers(inputCount, inputCount2);
            if (this.blurFramebuffer == null) {
               return null;
            }

            inputIndex = Math.max(1, Math.min(inputIndex, 8));
            int computedIndex = index;
            int firstIndex = inputCount;
            int secondIndex = inputCount2;

            for (int thirdIndex = 0; thirdIndex < inputIndex; thirdIndex++) {
               SimpleFramebuffer simpleFramebuffer = this.downsampleBuffers[thirdIndex];
               if (simpleFramebuffer == null) {
                  return null;
               }

               this.renderBlurPass(simpleFramebuffer, ShapeShaderKeys.GLASS_KAWASE_DOWN_KEY, shaderLoader, computedIndex, firstIndex, secondIndex, amount);
               computedIndex = simpleFramebuffer.getColorAttachment();
               firstIndex = simpleFramebuffer.textureWidth;
               secondIndex = simpleFramebuffer.textureHeight;
            }

            for (int fourthIndex = inputIndex - 1; fourthIndex >= 0; fourthIndex--) {
               SimpleFramebuffer computedSimpleFramebuffer = this.upsampleBuffers[fourthIndex];
               if (computedSimpleFramebuffer == null) {
                  return null;
               }

               this.renderBlurPass(computedSimpleFramebuffer, ShapeShaderKeys.GLASS_KAWASE_UP_KEY, computedShaderLoader, computedIndex, firstIndex, secondIndex, amount);
               computedIndex = computedSimpleFramebuffer.getColorAttachment();
               firstIndex = computedSimpleFramebuffer.textureWidth;
               secondIndex = computedSimpleFramebuffer.textureHeight;
            }

            this.renderBlurPass(this.blurFramebuffer, ShapeShaderKeys.GLASS_KAWASE_UP_KEY, computedShaderLoader, computedIndex, firstIndex, secondIndex, amount);
            return this.blurFramebuffer;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public void renderBlurPass(SimpleFramebuffer simpleFramebuffer, ShaderProgramKey shaderKey, ShaderProgram shader, int textureId, int index, int inputIndex, float amount) {
      simpleFramebuffer.beginWrite(true);
      ProjectionShader.applyProjection();
      RenderSystem.setShader(shaderKey);
      ProjectionShader.setUniformFloat(shader, "Resolution", index, inputIndex);
      ProjectionShader.setUniformFloat(shader, "Offset", amount);
      ProjectionShader.setupProjection(0, textureId, true);
      ProjectionShader.bindProjectionMatrix();
   }

   public void resizeFramebuffers(int inputCount, int inputCount2) {
      if (this.blurFramebuffer == null || inputCount != this.framebufferWidth || inputCount2 != this.framebufferHeight) {
         this.deleteFramebuffers();
         this.blurFramebuffer = new SimpleFramebuffer(inputCount, inputCount2, false);
         int index = inputCount;
         int computedIndex = inputCount2;

         for (int firstIndex = 0; firstIndex < 8; firstIndex++) {
            index = Math.max(1, index / 2);
            computedIndex = Math.max(1, computedIndex / 2);
            this.downsampleBuffers[firstIndex] = new SimpleFramebuffer(index, computedIndex, false);
            this.upsampleBuffers[firstIndex] = new SimpleFramebuffer(index, computedIndex, false);
         }

         this.framebufferWidth = inputCount;
         this.framebufferHeight = inputCount2;
      }
   }

   public void deleteFramebuffers() {
      if (this.blurFramebuffer != null) {
         this.blurFramebuffer.delete();
         this.blurFramebuffer = null;
      }

      for (int index = 0; index < 8; index++) {
         if (this.downsampleBuffers[index] != null) {
            this.downsampleBuffers[index].delete();
            this.downsampleBuffers[index] = null;
         }

         if (this.upsampleBuffers[index] != null) {
            this.upsampleBuffers[index].delete();
            this.upsampleBuffers[index] = null;
         }
      }

      this.framebufferWidth = 0;
      this.framebufferHeight = 0;
   }
}
