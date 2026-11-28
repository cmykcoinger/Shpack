package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;

public class FireShader {
   public float framebufferWidth = 1.0F;
   public float framebufferHeight = 1.0F;
   public float timeSeconds;
   public float fillMode;
   public float fireScale = 15.0F;
   public float fireSpeed = 1.18F;
   public float fireDistortion = 1.1F;
   public float colorMix;
   public float trailDecay = 0.94F;
   public float flameHeightPixels = 28.0F;
   public float trailFlowSpeed = 1.1F;
   public float trailStrength = 1.16F;
   public float fireRed = 1.0F;
   public float fireGreen = 0.5F;
   public float fireBlue = 0.15F;
   public float glowStrength = 1.18F;

   public void setFireParameters(
      int width,
      int height,
      boolean fill,
      float scale,
      float speed,
      float distortion,
      float colorBlend,
      float decay,
      float flameHeight,
      float flowSpeed,
      float trailOpacity,
      int fireColor,
      float glow
   ) {
      this.framebufferWidth = width;
      this.framebufferHeight = height;
      this.timeSeconds = ProjectionShader.getScreenRatio();
      this.fillMode = fill ? 1.0F : 0.0F;
      this.fireScale = scale;
      this.fireSpeed = speed;
      this.fireDistortion = distortion;
      this.colorMix = colorBlend;
      this.trailDecay = decay;
      this.flameHeightPixels = flameHeight;
      this.trailFlowSpeed = flowSpeed;
      this.trailStrength = trailOpacity;
      this.fireRed = ProjectionShader.getRedFloat(fireColor);
      this.fireGreen = ProjectionShader.getGreenFloat(fireColor);
      this.fireBlue = ProjectionShader.getBlueFloat(fireColor);
      this.glowStrength = glow;
   }

   public void renderFireGlow(Framebuffer framebuffer, int textureId, int inputTextureId) {
      if (framebuffer != null) {
         ShaderProgram shader = getShader(ShapeShaderKeys.GLASS_BURN_GLOW_KEY);
         if (shader != null) {
            framebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            framebuffer.clear();
            framebuffer.beginWrite(true);
            ProjectionShader.applyProjection();
            RenderSystem.setShader(ShapeShaderKeys.GLASS_BURN_GLOW_KEY);
            this.uploadFireUniforms(shader);
            ProjectionShader.setupProjection(0, textureId, true);
            ProjectionShader.setupProjection(1, inputTextureId, true);
            ProjectionShader.bindProjectionMatrix();
         }
      }
   }

   public void renderBurnTrail(Framebuffer framebuffer, int textureId, int inputTextureId, int firstTextureId, int secondTextureId) {
      if (framebuffer != null) {
         ShaderProgram shader = getShader(ShapeShaderKeys.GLASS_BURN_TRAIL_KEY);
         if (shader != null) {
            framebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            framebuffer.clear();
            framebuffer.beginWrite(true);
            ProjectionShader.applyProjection();
            RenderSystem.setShader(ShapeShaderKeys.GLASS_BURN_TRAIL_KEY);
            this.uploadFireUniforms(shader);
            ProjectionShader.setupProjection(0, textureId, true);
            ProjectionShader.setupProjection(1, inputTextureId, true);
            ProjectionShader.setupProjection(2, firstTextureId, true);
            ProjectionShader.setupProjection(3, secondTextureId, true);
            ProjectionShader.bindProjectionMatrix();
         }
      }
   }

   public void renderFireComposite(Framebuffer framebuffer, int textureId, int inputTextureId, int firstTextureId) {
      if (framebuffer != null) {
         ShaderProgram shader = getShader(ShapeShaderKeys.GLASS_BURN_COMPOSITE_KEY);
         if (shader != null) {
            framebuffer.beginWrite(true);
            ProjectionShader.enableOneOneBlend();
            RenderSystem.setShader(ShapeShaderKeys.GLASS_BURN_COMPOSITE_KEY);
            this.uploadFireUniforms(shader);
            ProjectionShader.setupProjection(0, textureId, true);
            ProjectionShader.setupProjection(1, inputTextureId, true);
            ProjectionShader.setupProjection(2, firstTextureId, true);
            ProjectionShader.bindProjectionMatrix();
         }
      }
   }

   public void uploadFireUniforms(ShaderProgram shader) {
      ProjectionShader.setUniformFloat(shader, "Res", this.framebufferWidth, this.framebufferHeight, this.timeSeconds, this.fillMode);
      ProjectionShader.setUniformFloat(shader, "Fire", this.fireScale, this.fireSpeed, this.fireDistortion, this.colorMix);
      ProjectionShader.setUniformFloat(shader, "TrailP", this.trailDecay, this.flameHeightPixels, this.trailFlowSpeed, this.trailStrength);
      ProjectionShader.setUniformFloat(shader, "FireCol", this.fireRed, this.fireGreen, this.fireBlue, this.glowStrength);
   }

   public static ShaderProgram getShader(ShaderProgramKey shaderProgramKey) {
      return MinecraftClient.getInstance().getShaderLoader().getOrCreateProgram(shaderProgramKey);
   }

   public void releaseResources() {
   }
}
