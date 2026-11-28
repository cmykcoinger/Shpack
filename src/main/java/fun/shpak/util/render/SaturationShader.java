package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.util.render.ShapeShaderKeys;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.lwjgl.opengl.GL30;

public class SaturationShader implements IMinecraft {
   public static SaturationShader renderShaderns;
   public static Framebuffer[] framebuffers;
   public int framebufferWidth = -1;
   public int framebufferHeight = -1;
   public long lastResizeCheckMillis = 0L;
   public boolean enabled = false;
   public float speed = 1.0F;
   public final int PASS_COUNT = 2;

   public void bindSaturationShader() {
      boolean computedEnabled = this.enabled;
      this.enabled = false;
      if (computedEnabled) {
         this.renderSaturation();
      }
   }

   public static SaturationShader getInstance() {
      if (renderShaderns == null) {
         renderShaderns = new SaturationShader();
      }

      return renderShaderns;
   }

   public void renderSaturation() {
      long computedTimer = System.currentTimeMillis();
      if (computedTimer - this.lastResizeCheckMillis >= 16L) {
         this.lastResizeCheckMillis = computedTimer;
         int computedPosZ = IMinecraft.mc.getWindow().getFramebufferWidth();
         int computedHandle2 = IMinecraft.mc.getWindow().getFramebufferHeight();
         if (framebuffers == null || this.framebufferWidth != computedPosZ || this.framebufferHeight != computedHandle2) {
            this.resizeSaturationFramebuffer(computedPosZ, computedHandle2);
         }

         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.KAWASE_DOWN_KEY);
         ShaderProgram computedShaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.KAWASE_UP_KEY);
         float scaledWidth = IMinecraft.mc.getWindow().getScaledWidth();
         float scaledHeight = IMinecraft.mc.getWindow().getScaledHeight();
         this.renderPass(shaderLoader, ShapeShaderKeys.KAWASE_DOWN_KEY, IMinecraft.mc.getFramebuffer(), framebuffers[0], computedPosZ, computedHandle2, scaledWidth, scaledHeight);

         for (int index = 1; index < 2; index++) {
            Framebuffer framebuffer = framebuffers[index - 1];
            this.renderPass(shaderLoader, ShapeShaderKeys.KAWASE_DOWN_KEY, framebuffer, framebuffers[index], framebuffer.textureWidth, framebuffer.textureHeight, scaledWidth, scaledHeight);
         }

         for (int computedIndex = 1; computedIndex > 0; computedIndex--) {
            Framebuffer computedFramebuffer = framebuffers[computedIndex];
            this.renderPass(computedShaderLoader, ShapeShaderKeys.KAWASE_UP_KEY, computedFramebuffer, framebuffers[computedIndex - 1], computedFramebuffer.textureWidth, computedFramebuffer.textureHeight, scaledWidth, scaledHeight);
         }

         RenderSystem.disableBlend();
         IMinecraft.mc.getFramebuffer().beginWrite(true);
         RenderSystem.setShaderTexture(0, 0);
      }
   }

   public void setupSaturationUniforms(ShaderProgram shaderProgram, int count, int count2) {
      GlUniform UpdatePlayerAbilitiesC2SPacket = shaderProgram.getUniform("Resolution");
      GlUniform UpgradeData = shaderProgram.getUniform("Offset");
      GlUniform uniformLogic = shaderProgram.getUniform("Saturation");
      GlUniform uniformBuiltinLogic = shaderProgram.getUniform("TintIntensity");
      GlUniform palettedContainer0 = shaderProgram.getUniform("TintColor");
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(1.0F / count, 1.0F / count2);
      }

      if (UpgradeData != null) {
         UpgradeData.set(this.speed);
      }

      if (uniformLogic != null) {
         uniformLogic.set(1.0F);
      }

      if (uniformBuiltinLogic != null) {
         uniformBuiltinLogic.set(0.0F);
      }

      if (palettedContainer0 != null) {
         palettedContainer0.set(1.0F, 1.0F, 1.0F);
      }
   }

   public static int getSaturationShaderId() {
      getInstance().markEnabled();
      return framebuffers != null ? framebuffers[0].getColorAttachment() : 0;
   }

   public void setValue(float inputSpeed) {
      this.speed = inputSpeed;
   }

   public void resizeSaturationFramebuffer(int inputPosZ, int inputHandle2) {
      if (framebuffers != null) {
         for (Framebuffer framebuffer : framebuffers) {
            if (framebuffer != null) {
               framebuffer.delete();
            }
         }
      }

      framebuffers = new Framebuffer[2];

      for (int index = 0; index < 2; index++) {
         int computedIndex = Math.max(2, inputPosZ >> index + 1);
         int firstIndex = Math.max(2, inputHandle2 >> index + 1);
         framebuffers[index] = new SimpleFramebuffer(computedIndex, firstIndex, false);
         this.renderSaturationShader(framebuffers[index]);
      }

      this.framebufferWidth = inputPosZ;
      this.framebufferHeight = inputHandle2;
   }

   public void setSaturationValues(float amount, float speed) {
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bufferBuilder.vertex(0.0F, 0.0F, 0.0F).texture(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(0.0F, speed, 0.0F).texture(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(amount, speed, 0.0F).texture(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      bufferBuilder.vertex(amount, 0.0F, 0.0F).texture(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public static Framebuffer getOutputFramebuffer() {
      return framebuffers != null ? framebuffers[1] : null;
   }

   public void markEnabled() {
      this.enabled = true;
   }

   public void renderSaturationShader(Framebuffer Framebuffer2) {
      RenderSystem.bindTexture(Framebuffer2.getColorAttachment());
      GL30.glTexParameteri(3553, 10241, 9729);
      GL30.glTexParameteri(3553, 10240, 9729);
      GL30.glTexParameteri(3553, 10242, 33071);
      GL30.glTexParameteri(3553, 10243, 33071);
      RenderSystem.bindTexture(0);
   }

   public static Framebuffer getInputFramebuffer() {
      return framebuffers != null ? framebuffers[0] : null;
   }

   public void renderPass(ShaderProgram shaderProgram, ShaderProgramKey shaderKey, Framebuffer framebuffer, Framebuffer inputFramebuffer, int index, int inputIndex, float amount, float inputAmount) {
      inputFramebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      inputFramebuffer.clear();
      inputFramebuffer.beginWrite(true);
      RenderSystem.setShader(shaderKey);
      framebuffer.beginRead();
      RenderSystem.setShaderTexture(0, framebuffer.getColorAttachment());
      this.setupSaturationUniforms(shaderProgram, index, inputIndex);
      this.setSaturationValues(amount, inputAmount);
      framebuffer.endRead();
      inputFramebuffer.endWrite();
   }
}
