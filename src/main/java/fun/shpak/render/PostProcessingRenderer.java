package fun.shpak.render;

import fun.shpak.util.render.ProjectionShader;
import fun.shpak.util.render.BlurShader;
import fun.shpak.util.render.FireShader;
import fun.shpak.util.render.IceShader;
import fun.shpak.util.render.OutlineShader;
import fun.shpak.util.render.OutlineShaderPass;
import fun.shpak.util.render.TintShader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import org.lwjgl.opengl.GL30;

public class PostProcessingRenderer {
   public static PostProcessingRenderer renderOc;
   public final MinecraftClient client;
   public final BlurShader blurShader = new BlurShader();
   public final IceShader color = new IceShader();
   public final OutlineShaderPass outlineMaskPass = new OutlineShaderPass();
   public final OutlineShader outlineShader = new OutlineShader();
   public final TintShader color2 = new TintShader();
   public final FireShader fireShader = new FireShader();
   public SimpleFramebuffer sourceFramebuffer;
   public SimpleFramebuffer targetFramebuffer;
   public SimpleFramebuffer sampleFramebuffer;
   public SimpleFramebuffer bloomFramebuffer;
   public final SimpleFramebuffer[] passFramebuffers = new SimpleFramebuffer[2];
   public int blurPasses = 0;
   public int renderPass = 0;
   public int sampleCount = 0;
   public boolean blurEnabled = false;
   public boolean capturedPreHand = false;
   public boolean glowEnabled = false;
   public float blurRadius = 2.5F;
   public int blurIterations = 3;
   public float blurScale = 1.0F;
   public boolean enabled = false;
   public int toneMapMode = 0;
   public float gammaValue = 0.0F;
   public int tintColorInt = -16711681;
   public float saturationFactor = 0.0F;
   public float contrastFactor = 0.0F;
   public float brightnessFactor = 0.0F;
   public float vignetteStrength = 0.0F;
   public float vignetteRadius = 0.0F;
   public float shadowIntensity = 0.0F;
   public float highlightIntensity = 0.0F;
   public float bloomIntensity = 6.0F;
   public float bloomThreshold = 0.25F;
   public float bloomRadius = 40.0F;
   public boolean bloomEnabled = false;
   public float chromaticAberration = 15.0F;
   public float lensDistortion = 1.18F;
   public float filmGrainStrength = 1.1F;
   public float sharpnessAmount = 28.0F;
   public float colorTemperature = 0.94F;
   public float colorTint = 1.16F;
   public boolean postProcessingActive = true;
   public boolean shaderLoaded = false;
   public int colorValue = 16744486;
   public float speed = 0.0F;
   public boolean enabled2 = false;
   public boolean enabled3 = false;
   public float outlineSoftness = 20.0F;
   public int colorValue2 = -1;
   public int colorValue3 = 1;
   public int colorValue4 = 2;
   public boolean enabled4 = false;

   public PostProcessingRenderer() {
      this.client = MinecraftClient.getInstance();
      renderOc = this;
   }

   public static PostProcessingRenderer getPos() {
      if (renderOc == null) {
         renderOc = new PostProcessingRenderer();
      }

      return renderOc;
   }

   public void setBlurEnabled(boolean inputCapturedPreHand) {
      this.capturedPreHand = inputCapturedPreHand;
      if (!inputCapturedPreHand) {
         this.blurEnabled = false;
      }
   }

   public void deleteFramebuffers() {
      this.releasePostFramebuffer();
      this.blurShader.deleteFramebuffers();
      this.outlineShader.deleteFramebuffers();
      this.fireShader.releaseResources();
      this.blurEnabled = false;
   }

   public void setVignetteStrength(float inputVignetteStrength) {
      this.vignetteStrength = inputVignetteStrength;
   }

   public void setHighlightIntensity(float inputHighlightIntensity) {
      this.highlightIntensity = inputHighlightIntensity;
   }

   public void setGlowOutlineEnabled(boolean enabled) {
      this.enabled4 = enabled;
   }

   public void setShadowIntensity(float inputShadowIntensity) {
      this.shadowIntensity = inputShadowIntensity;
   }

   public void setExposure(float amount) {
      this.brightnessFactor = Math.max(0.0F, amount);
   }

   public void renderPassBlur() {
      if (this.capturedPreHand && this.blurEnabled) {
         Framebuffer framebuffer = this.client.getFramebuffer();
         if (framebuffer != null && this.targetFramebuffer != null) {
            if (framebuffer.textureWidth == this.renderPass && framebuffer.textureHeight == this.sampleCount) {
               this.applyShaders(framebuffer, this.targetFramebuffer);
            } else {
               this.blurEnabled = false;
            }
         }
      }
   }

   public void setShaderUniformsEnabled(boolean enabled) {
      this.outlineShader.setOutlineVisible(enabled);
   }

   public void setBloomPasses(int count) {
      this.colorValue3 = count;
   }

   public void setVignetteColor(int count) {
      this.colorValue2 = count;
   }

   public void setGlowEnabled(boolean enabled) {
      this.glowEnabled = enabled;
   }

   public void setSaturationFactor(float inputSaturationFactor) {
      this.saturationFactor = inputSaturationFactor;
   }

   public void setBlurScale(float inputBlurScale) {
      this.blurScale = inputBlurScale;
   }

   public void setVignetteRadius(float inputVignetteRadius) {
      this.vignetteRadius = inputVignetteRadius;
   }

   public void setBloomEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public void setPostProcessingActive(boolean enabled) {
      if (this.postProcessingActive && !enabled) {
         this.shaderLoaded = true;
      }

      this.postProcessingActive = enabled;
   }

   public void setGammaValue(float inputGammaValue) {
      this.gammaValue = inputGammaValue;
   }

   public void setVignetteEnabled(boolean enabled) {
      if (this.bloomEnabled && !enabled) {
         this.shaderLoaded = true;
      }

      this.bloomEnabled = enabled;
   }

   public void setChromaticAberration(boolean enabled) {
      this.enabled2 = enabled;
   }

   public void setTintColorInt(int count) {
      this.tintColorInt = count;
   }

   public void setFilmGrain(boolean enabled) {
      this.enabled3 = enabled;
   }

   public void setToneMapMode(int count) {
      this.toneMapMode = count;
   }

   public void renderPassOutline() {
      if (this.capturedPreHand && this.blurEnabled) {
         this.blurEnabled = false;
         Framebuffer framebuffer = this.client.getFramebuffer();
         if (framebuffer != null && this.sourceFramebuffer != null && this.targetFramebuffer != null && this.sampleFramebuffer != null) {
            if (framebuffer.textureWidth == this.renderPass && framebuffer.textureHeight == this.sampleCount) {
               ProjectionShader.pushProjection();

               try {
                  boolean colorAttachment = this.outlineMaskPass
                     .renderMaskPass(
                        this.sampleFramebuffer,
                        this.sourceFramebuffer.getColorAttachment(),
                        this.targetFramebuffer.getColorAttachment(),
                        this.sourceFramebuffer.getDepthAttachment(),
                        this.targetFramebuffer.getDepthAttachment()
                     );
                  if (colorAttachment) {
                     int computedColorAttachment = this.sampleFramebuffer.getColorAttachment();
                     int index = this.vignetteStrength > 0.001F ? 1 : 0;
                     int computedIndex = this.highlightIntensity > 0.001F ? 1 : 0;
                     if (this.glowEnabled || index != 0 || computedIndex != 0) {
                        int firstIndex;
                        if (this.glowEnabled) {
                           Framebuffer firstColorAttachment = this.blurShader
                              .blurTexture(
                                 this.sourceFramebuffer.getColorAttachment(), this.renderPass, this.sampleCount, this.blurIterations, this.blurRadius
                              );
                           if (firstColorAttachment == null) {
                              return;
                           }

                           firstIndex = firstColorAttachment.getColorAttachment();
                        } else {
                           firstIndex = this.sourceFramebuffer.getColorAttachment();
                        }

                        float amount = this.glowEnabled ? this.blurScale : 1.0F;
                        int secondIndex = this.glowEnabled ? this.toneMapMode : 0;
                        float computedAmount = this.glowEnabled ? this.gammaValue : 0.0F;
                        this.color
                           .renderGlassComposite(
                              framebuffer,
                              this.sourceFramebuffer.getColorAttachment(),
                              firstIndex,
                              computedColorAttachment,
                              this.renderPass,
                              this.sampleCount,
                              amount,
                              this.enabled,
                              secondIndex,
                              computedAmount,
                              0.0F,
                              this.brightnessFactor,
                              this.vignetteStrength,
                              this.vignetteRadius,
                              this.shadowIntensity,
                              this.highlightIntensity,
                              this.bloomIntensity,
                              this.bloomThreshold,
                              this.bloomRadius
                           );
                     }

                     this.color2.renderTint(computedColorAttachment, framebuffer, this.tintColorInt, this.saturationFactor);
                     if (this.enabled3) {
                        this.outlineShader
                           .renderOutline(
                              computedColorAttachment,
                              framebuffer,
                              this.renderPass,
                              this.sampleCount,
                              this.outlineSoftness,
                              this.colorValue3,
                              this.colorValue4,
                              this.colorValue2,
                              this.targetFramebuffer.getColorAttachment(),
                              this.enabled4
                           );
                     }

                     if (this.bloomEnabled && this.bloomFramebuffer != null && this.passFramebuffers[0] != null && this.passFramebuffers[1] != null) {
                        this.fireShader
                           .setFireParameters(
                              this.renderPass,
                              this.sampleCount,
                              this.enabled2,
                              this.chromaticAberration,
                              this.lensDistortion,
                              this.filmGrainStrength,
                              this.speed,
                              this.colorTemperature,
                              this.sharpnessAmount,
                              this.filmGrainStrength,
                              this.colorTint,
                              this.colorValue,
                              this.lensDistortion
                           );
                        this.fireShader.renderFireGlow(this.bloomFramebuffer, this.targetFramebuffer.getColorAttachment(), computedColorAttachment);
                        if (this.shaderLoaded) {
                           this.bindPostFramebuffer();
                           this.blurPasses = 0;
                           this.shaderLoaded = false;
                        }

                        int computedBlurPasses = this.blurPasses;
                        int firstBlurPasses = 1 - this.blurPasses;
                        if (!this.postProcessingActive) {
                           this.drawFramebufferToScreen(this.passFramebuffers[computedBlurPasses]);
                        }

                        this.fireShader
                           .renderBurnTrail(
                              this.passFramebuffers[firstBlurPasses],
                              this.passFramebuffers[computedBlurPasses].getColorAttachment(),
                              this.bloomFramebuffer.getColorAttachment(),
                              this.targetFramebuffer.getColorAttachment(),
                              computedColorAttachment
                           );
                        this.blurPasses = firstBlurPasses;
                        this.fireShader
                           .renderFireComposite(framebuffer, computedColorAttachment, this.bloomFramebuffer.getColorAttachment(), this.passFramebuffers[this.blurPasses].getColorAttachment());
                     }
                  }
               } finally {
                  ProjectionShader.beginRender(4);
                  ProjectionShader.endRender();
                  framebuffer.beginWrite(true);
               }
            }
         }
      }
   }

   public void setVignetteOffset(float inputOutlineSoftness) {
      this.outlineSoftness = inputOutlineSoftness;
   }

   public void renderPassBloom() {
      if (this.capturedPreHand) {
         Framebuffer framebuffer = this.client.getFramebuffer();
         if (framebuffer != null && framebuffer.textureWidth > 0 && framebuffer.textureHeight > 0) {
            this.resizeFramebuffers(framebuffer.textureWidth, framebuffer.textureHeight);
            if (this.sourceFramebuffer != null) {
               this.applyShaders(framebuffer, this.sourceFramebuffer);
               this.blurEnabled = true;
            }
         }
      }
   }

   public void setFilmGrainStrength(float inputFilmGrainStrength) {
      this.filmGrainStrength = inputFilmGrainStrength;
   }

   public void setOutlineRadius(float amount) {
      this.outlineShader.setOutlineRadius(amount);
   }

   public boolean hasCapturedPreHand() {
      return this.capturedPreHand;
   }

   public void setBloomThreshold(float inputBloomThreshold) {
      this.bloomThreshold = inputBloomThreshold;
   }

   public void setColorTint(float inputColorTint) {
      this.colorTint = inputColorTint;
   }

   public void setSampleCount(int count) {
      this.colorValue = count;
   }

   public void setBlurRadius(float inputBlurRadius) {
      this.blurRadius = inputBlurRadius;
   }

   public void setChromaticAberration(float inputChromaticAberration) {
      this.chromaticAberration = inputChromaticAberration;
   }

   public boolean isBlurEnabled() {
      return this.blurEnabled;
   }

   public void setPassIndex(int count) {
      this.blurIterations = Math.max(1, Math.min(8, count));
   }

   public void setContrastFactor(float inputContrastFactor) {
      this.contrastFactor = inputContrastFactor;
   }

   public void setPassCount(int count) {
      this.colorValue4 = count;
   }

   public void setLensDistortion(float inputLensDistortion) {
      this.lensDistortion = inputLensDistortion;
   }

   public void setSharpnessAmount(float inputSharpnessAmount) {
      this.sharpnessAmount = inputSharpnessAmount;
   }

   public void setBloomRadius(float inputBloomRadius) {
      this.bloomRadius = inputBloomRadius;
   }

   public void setSpeed(float inputSpeed) {
      this.speed = inputSpeed;
   }

   public void setBloomIntensity(float inputBloomIntensity) {
      this.bloomIntensity = inputBloomIntensity;
   }

   public void applyShaders(Framebuffer Framebuffer2, SimpleFramebuffer simpleFramebuffer) {
      int count = Math.min(Framebuffer2.textureWidth, simpleFramebuffer.textureWidth);
      int blitHeight = Math.min(Framebuffer2.textureHeight, simpleFramebuffer.textureHeight);
      GL30.glBindFramebuffer(36008, Framebuffer2.fbo);
      GL30.glBindFramebuffer(36009, simpleFramebuffer.fbo);
      GL30.glBlitFramebuffer(0, 0, count, blitHeight, 0, 0, count, blitHeight, 16384, 9728);
      GL30.glBlitFramebuffer(0, 0, count, blitHeight, 0, 0, count, blitHeight, 256, 9728);
      GL30.glBindFramebuffer(36160, Framebuffer2.fbo);
   }

   public void releasePostFramebuffer() {
      if (this.sourceFramebuffer != null) {
         this.sourceFramebuffer.delete();
         this.sourceFramebuffer = null;
      }

      if (this.targetFramebuffer != null) {
         this.targetFramebuffer.delete();
         this.targetFramebuffer = null;
      }

      if (this.sampleFramebuffer != null) {
         this.sampleFramebuffer.delete();
         this.sampleFramebuffer = null;
      }

      if (this.bloomFramebuffer != null) {
         this.bloomFramebuffer.delete();
         this.bloomFramebuffer = null;
      }

      for (int index = 0; index < this.passFramebuffers.length; index++) {
         if (this.passFramebuffers[index] != null) {
            this.passFramebuffers[index].delete();
            this.passFramebuffers[index] = null;
         }
      }

      this.renderPass = 0;
      this.sampleCount = 0;
   }

   public void drawFramebufferToScreen(SimpleFramebuffer simpleFramebuffer) {
      if (simpleFramebuffer != null) {
         simpleFramebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         simpleFramebuffer.clear();
      }
   }

   public void setOutlineAlpha(float amount) {
      this.outlineShader.setOutlineAlpha(amount);
   }

   public void renderComposite() {
      this.deleteFramebuffers();
   }

   public void bindPostFramebuffer() {
      this.drawFramebufferToScreen(this.passFramebuffers[0]);
      this.drawFramebufferToScreen(this.passFramebuffers[1]);
   }

   public void resizeFramebuffers(int inputRenderPass, int inputSampleCount) {
      if (this.sourceFramebuffer == null || inputRenderPass != this.renderPass || inputSampleCount != this.sampleCount) {
         this.releasePostFramebuffer();
         this.sourceFramebuffer = new SimpleFramebuffer(inputRenderPass, inputSampleCount, true);
         this.targetFramebuffer = new SimpleFramebuffer(inputRenderPass, inputSampleCount, true);
         this.sampleFramebuffer = new SimpleFramebuffer(inputRenderPass, inputSampleCount, false);
         this.bloomFramebuffer = new SimpleFramebuffer(inputRenderPass, inputSampleCount, false);
         this.passFramebuffers[0] = new SimpleFramebuffer(inputRenderPass, inputSampleCount, false);
         this.passFramebuffers[1] = new SimpleFramebuffer(inputRenderPass, inputSampleCount, false);
         this.bindPostFramebuffer();
         this.blurPasses = 0;
         this.shaderLoaded = false;
         this.renderPass = inputRenderPass;
         this.sampleCount = inputSampleCount;
      }
   }
}
