package fun.shpak.render;

import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class BloomRenderer {
   public static BloomRenderer instance;
   public static final MinecraftClient client = MinecraftClient.getInstance();
   public Framebuffer bloomBuffer;
   public int bloomWidth;
   public int bloomHeight;
   public float bloomScale = 10.0F;
   public float bloomRadius = 1.0F;
   public Color bloomColor = Color.WHITE;
   public Matrix4f matrix4f;
   public int bloomPassCount;

   public static BloomRenderer getInstance() {
      if (instance == null) {
         instance = new BloomRenderer();
      }

      return instance;
   }

   public void resizeFramebuffer() {
      int count = client.getWindow().getFramebufferWidth();
      int fbHeight = client.getWindow().getFramebufferHeight();
      if (this.bloomBuffer == null || this.bloomWidth != count || this.bloomHeight != fbHeight) {
         if (this.bloomBuffer != null) {
            this.bloomBuffer.delete();
         }

         this.bloomBuffer = new SimpleFramebuffer(count, fbHeight, false);
         this.bloomWidth = count;
         this.bloomHeight = fbHeight;
      }
   }

   public void setupBloomParams(float inputBloomScale, Color color) {
      this.render(inputBloomScale, 1.0F, color);
   }

   public void render(float inputBloomScale, float speed, Color color) {
      this.resizeFramebuffer();
      this.bloomScale = inputBloomScale;
      this.bloomRadius = speed;
      this.bloomColor = color;
      this.matrix4f = new Matrix4f(RenderSystem.getProjectionMatrix());
      this.bloomPassCount = client.getFramebuffer() != null ? client.getFramebuffer().fbo : 0;
      GL30.glBindFramebuffer(36160, this.bloomBuffer.fbo);
      GL11.glViewport(0, 0, this.bloomWidth, this.bloomHeight);
      RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
      RenderSystem.clear(16384);
      RenderSystem.setProjectionMatrix(this.matrix4f, ProjectionType.ORTHOGRAPHIC);
   }

   public void renderBloomPasses(MatrixStack matrixStack, fun.shpak.util.system.RenderCallback renderCallback) {
      GL30.glBindFramebuffer(36160, this.bloomPassCount);
      GL11.glViewport(0, 0, client.getWindow().getFramebufferWidth(), client.getWindow().getFramebufferHeight());
      RenderSystem.setProjectionMatrix(this.matrix4f, ProjectionType.ORTHOGRAPHIC);
      this.bindBloomFramebuffer(matrixStack);
      if (renderCallback != null) {
         renderCallback.render();
      }
   }

   public float gaussianWeight(float amount, float speed) {
      return (float)Math.exp(-(amount * amount) / (2.0F * speed * speed));
   }

   public void bindBloomFramebuffer(MatrixStack matrices) {
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(770, 1);
      RenderSystem.disableDepthTest();
      int scaledWidth = client.getWindow().getScaledWidth();
      int scaledHeight = client.getWindow().getScaledHeight();
      RenderSystem.setShaderTexture(0, this.bloomBuffer.getColorAttachment());
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      float amount = this.bloomColor.getRed() / 255.0F;
      float computedAmount = this.bloomColor.getGreen() / 255.0F;
      float firstAmount = this.bloomColor.getBlue() / 255.0F;
      float secondAmount = this.bloomColor.getAlpha() / 255.0F * this.bloomRadius;
      float thirdAmount = this.bloomScale * 0.4F;
      float[] floatValues = new float[6];
      float fourthAmount = 0.0F;

      for (int index = 0; index < 6; index++) {
         float fifthAmount = this.bloomScale * (index + 1) / 6.0F;
         floatValues[index] = this.gaussianWeight(fifthAmount, thirdAmount);
         fourthAmount += floatValues[index];
      }

      for (int computedIndex = 0; computedIndex < 6; computedIndex++) {
         floatValues[computedIndex] /= fourthAmount;
      }

      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

      for (int firstIndex = 0; firstIndex < 6; firstIndex++) {
         float sixthAmount = this.bloomScale * (firstIndex + 1) / 6.0F;
         float seventhAmount = secondAmount * floatValues[firstIndex] * 0.7F;
         if (!(seventhAmount < 0.001F)) {
            seventhAmount = Math.min(seventhAmount, 1.0F);

            for (int secondIndex = 0; secondIndex < 12; secondIndex++) {
               float eighthAmount = (float)(secondIndex * 2.0 * Math.PI) / 12.0F;
               float ninthAmount = (float)Math.cos(eighthAmount) * sixthAmount;
               float tenthAmount = (float)Math.sin(eighthAmount) * sixthAmount;
               instance.vertex(positionMatrix, ninthAmount, tenthAmount, 0.0F).texture(0.0F, 1.0F).color(amount, computedAmount, firstAmount, seventhAmount);
               instance.vertex(positionMatrix, ninthAmount, scaledHeight + tenthAmount, 0.0F).texture(0.0F, 0.0F).color(amount, computedAmount, firstAmount, seventhAmount);
               instance.vertex(positionMatrix, scaledWidth + ninthAmount, scaledHeight + tenthAmount, 0.0F).texture(1.0F, 0.0F).color(amount, computedAmount, firstAmount, seventhAmount);
               instance.vertex(positionMatrix, scaledWidth + ninthAmount, tenthAmount, 0.0F).texture(1.0F, 1.0F).color(amount, computedAmount, firstAmount, seventhAmount);
               if (firstIndex > 0) {
                  float eleventhAmount = (float)((secondIndex + 0.5) * 2.0 * Math.PI) / 12.0F;
                  float twelfthAmount = sixthAmount * 0.6F;
                  float thirteenthAmount = (float)Math.cos(eleventhAmount) * twelfthAmount;
                  float fourteenthAmount = (float)Math.sin(eleventhAmount) * twelfthAmount;
                  float fifteenthAmount = seventhAmount * 0.5F;
                  instance.vertex(positionMatrix, thirteenthAmount, fourteenthAmount, 0.0F).texture(0.0F, 1.0F).color(amount, computedAmount, firstAmount, fifteenthAmount);
                  instance.vertex(positionMatrix, thirteenthAmount, scaledHeight + fourteenthAmount, 0.0F).texture(0.0F, 0.0F).color(amount, computedAmount, firstAmount, fifteenthAmount);
                  instance.vertex(positionMatrix, scaledWidth + thirteenthAmount, scaledHeight + fourteenthAmount, 0.0F).texture(1.0F, 0.0F).color(amount, computedAmount, firstAmount, fifteenthAmount);
                  instance.vertex(positionMatrix, scaledWidth + thirteenthAmount, fourteenthAmount, 0.0F).texture(1.0F, 1.0F).color(amount, computedAmount, firstAmount, fifteenthAmount);
               }
            }
         }
      }

      BufferRenderer.drawWithGlobalProgram(instance.end());
      GL11.glTexParameteri(3553, 10241, 9728);
      GL11.glTexParameteri(3553, 10240, 9728);
      RenderSystem.setShaderTexture(0, 0);
      RenderSystem.defaultBlendFunc();
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
   }

   public static void renderBloomOutline(float inputBloomScale, int count, fun.shpak.util.system.RenderCallback renderCallback, MatrixStack matrixStack) {
      renderBlurredGlow(inputBloomScale, 1.0F, count, renderCallback, matrixStack);
   }

   public static void renderBlurredGlow(float inputBloomScale, float inputBloomRadius, int index, fun.shpak.util.system.RenderCallback renderCallback, MatrixStack matrixStack) {
      int alpha = index >> 24 & 0xFF;
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      if (alpha == 0) {
         alpha = 255;
      }

      BloomRenderer bloomRenderer = getInstance();
      bloomRenderer.render(inputBloomScale, inputBloomRadius, new Color(computedIndex, firstIndex, secondIndex, alpha));
      renderCallback.render();
      bloomRenderer.renderBloomPasses(matrixStack, renderCallback);
   }

   public void cleanupBloomShaders() {
      if (this.bloomBuffer != null) {
         this.bloomBuffer.delete();
         this.bloomBuffer = null;
      }
   }
}
