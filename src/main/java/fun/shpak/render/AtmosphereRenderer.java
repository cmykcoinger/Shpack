package fun.shpak.render;

import fun.shpak.render.AtmosphereParticleStyle;
import fun.shpak.render.GlStateBackup;
import fun.shpak.util.system.ClientLogger;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

public final class AtmosphereRenderer {
   public static final ThemeDefinition[] varArray = new ThemeDefinition[]{
      new ThemeDefinition(
         0,
         createFloatArray(0.5F, 0.64F, 0.88F),
         createFloatArray(0.84F, 0.8F, 0.7F),
         createFloatArray(1.0F, 0.93F, 0.75F),
         createFloatArray(0.9F, 0.84F, 0.72F),
         createFloatArray(1.0F, 0.95F, 0.86F),
         createFloatArray(0.3F, 0.26F, 0.24F),
         createFloatArray(1.0F, 0.96F, 0.88F),
         createFloatArray(1.02F, 1.05F, 0.95F, 0.0F),
         0.9F,
         0.3F,
         0.35F,
         0.15F,
         0.0F,
         createFloatArray(1.0F, 1.0F, 1.0F),
         0.42F,
         0.35F,
         true,
         createFloatArray(0.3F, 0.23F, 0.13F),
         0.85F,
         0.7F,
         0.0F
      ),
      new ThemeDefinition(
         1,
         createFloatArray(0.6F, 0.67F, 0.78F),
         createFloatArray(0.86F, 0.88F, 0.93F),
         createFloatArray(0.0F, 0.0F, 0.0F),
         createFloatArray(0.84F, 0.88F, 0.94F),
         createFloatArray(1.0F, 1.0F, 1.0F),
         createFloatArray(0.22F, 0.28F, 0.4F),
         createFloatArray(0.95F, 0.97F, 1.0F),
         createFloatArray(1.0F, 0.95F, 0.75F, 0.0F),
         0.0F,
         0.0F,
         0.9F,
         0.0F,
         0.0F,
         createFloatArray(1.0F, 1.0F, 1.0F),
         0.0F,
         0.55F,
         false,
         createFloatArray(0.16F, 0.18F, 0.24F),
         1.0F,
         0.65F,
         1.0F
      ),
      new ThemeDefinition(
         2,
         createFloatArray(0.06F, 0.04F, 0.04F),
         createFloatArray(0.55F, 0.22F, 0.08F),
         createFloatArray(1.0F, 0.5F, 0.2F),
         createFloatArray(0.28F, 0.16F, 0.1F),
         createFloatArray(1.0F, 0.55F, 0.18F),
         createFloatArray(0.16F, 0.06F, 0.04F),
         createFloatArray(1.0F, 0.62F, 0.3F),
         createFloatArray(0.8F, 1.2F, 1.0F, 0.02F),
         0.35F,
         0.6F,
         1.0F,
         0.4F,
         0.7F,
         createFloatArray(1.0F, 0.6F, 0.3F),
         0.12F,
         0.6F,
         true,
         createFloatArray(0.3F, 0.12F, 0.04F),
         0.7F,
         0.7F,
         0.0F
      )
   };
   public static final String[] SHADER_UNIFORM_NAMES = new String[]{"dawn", "atmosphere", "lights_seed", "lights_spread", "lights_blur"};
   public final int[] shaderPrograms = new int[5];
   public final int[][] atmosphereData = new int[5][4];
   public int dayTime;
   public int weatherTime;
   public int skyColor;
   public int activeShaderProgram;
   public boolean shadersInitialized;
   public boolean isInitialized;

   public void deleteShaderPrograms() {
      for (int index = 0; index < this.shaderPrograms.length; index++) {
         if (this.shaderPrograms[index] != 0) {
            GL20.glDeleteProgram(this.shaderPrograms[index]);
         }

         this.shaderPrograms[index] = 0;
      }

      for (int[] intValues : this.atmosphereData) {
         if (intValues[1] != 0) {
            GL30.glDeleteFramebuffers(intValues[1]);
         }

         if (intValues[0] != 0) {
            GL11.glDeleteTextures(intValues[0]);
         }

         intValues[0] = intValues[1] = intValues[2] = intValues[3] = 0;
      }

      if (this.skyColor != 0) {
         GL11.glDeleteTextures(this.skyColor);
      }

      if (this.dayTime != 0) {
         GL30.glDeleteVertexArrays(this.dayTime);
      }

      if (this.weatherTime != 0) {
         GL15.glDeleteBuffers(this.weatherTime);
      }

      this.skyColor = this.dayTime = this.weatherTime = 0;
      this.shadersInitialized = false;
   }

   public boolean renderAtmosphere(fun.shpak.render.AtmosphereRenderContext atmosphereRenderContext, fun.shpak.render.AtmosphereSettings atmosphereSettings) {
      if (!this.isInitialized && atmosphereRenderContext.framebufferWidth >= 2 && atmosphereRenderContext.framebufferHeight >= 2 && atmosphereRenderContext.colorTextureId != 0 && atmosphereRenderContext.depthTextureId != 0) {
         try {
            GlStateBackup glStateBackup = new GlStateBackup();

            byte byteValue;
            try {
               if (!this.shadersInitialized) {
                  this.initializeShaders();
               }

               GL13.glActiveTexture(33984);
               uploadTextureData(this.atmosphereData[0], atmosphereRenderContext.framebufferWidth, atmosphereRenderContext.framebufferHeight);
               if (atmosphereSettings.particleStyle == fun.shpak.render.AtmosphereParticleStyle.DAWN) {
                  this.renderSunAtmosphere(atmosphereRenderContext, atmosphereSettings);
               } else {
                  this.renderMoonAtmosphere(atmosphereRenderContext, atmosphereSettings);
               }

               GL30.glBindFramebuffer(36008, this.atmosphereData[0][1]);
               GL30.glBindFramebuffer(36009, atmosphereRenderContext.framebufferId);
               GL30.glBlitFramebuffer(0, 0, atmosphereRenderContext.framebufferWidth, atmosphereRenderContext.framebufferHeight, 0, 0, atmosphereRenderContext.framebufferWidth, atmosphereRenderContext.framebufferHeight, 16384, 9728);
               byteValue = 1;
            } catch (Throwable exception) {
               try {
                  glStateBackup.close();
               } catch (Throwable firstException) {
                  exception.addSuppressed(firstException);
               }

               throw exception;
            }

            glStateBackup.close();
            return (((byteValue) & 1) != 0);
         } catch (RuntimeException secondException) {
            this.isInitialized = true;
            ClientLogger.logWarn("Frost: шейдеры атмосферы не запущены", secondException);
            this.deleteShaderPrograms();
            return false;
         }
      } else {
         return false;
      }
   }

   public void setValue() {
      this.isInitialized = false;
   }

   public static float calculateCelestialAngle(float value) {
      value = calculateFactor(value);
      return value <= 0.0031308F ? value * 12.92F : 1.055F * (float)Math.pow(value, 0.41666666F) - 0.055F;
   }

   public static float getSpeed(float amount) {
      return amount <= 0.04045F ? amount / 12.92F : (float)Math.pow((amount + 0.055F) / 1.055F, 2.4F);
   }

   public static float[] srgbToOklab(float[] floatValues) {
      float amount = getSpeed(floatValues[0]);
      float computedAmount = getSpeed(floatValues[1]);
      float firstAmount = getSpeed(floatValues[2]);
      float secondAmount = (float)Math.cbrt(0.41222146F * amount + 0.53633255F * computedAmount + 0.051445995F * firstAmount);
      float thirdAmount = (float)Math.cbrt(0.2119035F * amount + 0.6806995F * computedAmount + 0.10739696F * firstAmount);
      float fourthAmount = (float)Math.cbrt(0.08830246F * amount + 0.28171885F * computedAmount + 0.6299787F * firstAmount);
      return createFloatArray(
         0.21045426F * secondAmount + 0.7936178F * thirdAmount - 0.004072047F * fourthAmount,
         1.9779985F * secondAmount - 2.4285922F * thirdAmount + 0.4505937F * fourthAmount,
         0.025904037F * secondAmount + 0.78277177F * thirdAmount - 0.80867577F * fourthAmount
      );
   }

   public static float[] oklabToSrgb(float[] floatValues) {
      float amount = floatValues[0] + 0.39633778F * floatValues[1] + 0.21580376F * floatValues[2];
      float computedAmount = floatValues[0] - 0.105561346F * floatValues[1] - 0.06385417F * floatValues[2];
      float firstAmount = floatValues[0] - 0.08948418F * floatValues[1] - 1.2914855F * floatValues[2];
      amount = amount * amount * amount;
      computedAmount = computedAmount * computedAmount * computedAmount;
      firstAmount = firstAmount * firstAmount * firstAmount;
      return createFloatArray(
         calculateCelestialAngle(4.0767417F * amount - 3.3077116F * computedAmount + 0.23096994F * firstAmount),
         calculateCelestialAngle(-1.268438F * amount + 2.6097574F * computedAmount - 0.34131938F * firstAmount),
         calculateCelestialAngle(-0.0041960864F * amount - 0.7034186F * computedAmount + 1.7076147F * firstAmount)
      );
   }

   public static float[] normalizedRgb(int index) {
      return createFloatArray((index >> 16 & 0xFF) / 255.0F, (index >> 8 & 0xFF) / 255.0F, (index & 0xFF) / 255.0F);
   }

   public void setUniformInt(String text, int textureUnit, int textureId) {
      GL13.glActiveTexture(33984 + textureUnit);
      GL11.glBindTexture(3553, textureId);
      GL20.glUniform1i(this.getUniformLocation(text), textureUnit);
   }

   public void setUniformIntArray(int count, int[] intValues) {
      this.activeShaderProgram = this.shaderPrograms[count];
      GL20.glUseProgram(this.activeShaderProgram);
      GL30.glBindFramebuffer(36160, intValues[1]);
      GL11.glViewport(0, 0, intValues[2], intValues[3]);
      GL30.glBindVertexArray(this.dayTime);
   }

   public void renderCelestialQuad(fun.shpak.render.AtmosphereRenderContext atmosphereRenderContext, boolean enabled, float[] floatValues) {
      this.setUniformInt("Sampler0", 0, atmosphereRenderContext.colorTextureId);
      this.setUniformInt("Sampler1", 1, atmosphereRenderContext.depthTextureId);
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         FloatBuffer floatBuffer = memoryStack.mallocFloat(16);
         atmosphereRenderContext.inverseViewProjection.get(floatBuffer);
         GL20.glUniformMatrix4fv(this.getUniformLocation("InvViewProj"), false, floatBuffer);
      } catch (Throwable exception) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable firstException) {
               exception.addSuppressed(firstException);
            }
         }

         throw exception;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }

      float amount = atmosphereRenderContext.cameraX;
      float computedAmount = atmosphereRenderContext.cameraZ;
      if (enabled) {
         amount -= (float)Math.floor(amount / 1152.0F) * 1152.0F;
         computedAmount -= (float)Math.floor(computedAmount / 1152.0F) * 1152.0F;
      }

      GL20.glUniform3f(this.getUniformLocation("CamPos"), amount, atmosphereRenderContext.cameraY, computedAmount);
      this.setAtmosphereUniform("Resolution", atmosphereRenderContext.framebufferWidth, atmosphereRenderContext.framebufferHeight);
      this.setUniformFloat("Time", (float)(enabled ? atmosphereRenderContext.elapsedSeconds : atmosphereRenderContext.elapsedSeconds % 100.0));
      GL20.glUniform1i(this.getUniformLocation("ReversedDepth"), 0);
      Vector4f vector4f = new Matrix4f(atmosphereRenderContext.inverseViewProjection).invert().transform(new Vector4f(floatValues[0] * 100.0F, floatValues[1] * 100.0F, floatValues[2] * 100.0F, 1.0F));
      if (vector4f.w > 1.0E-4F) {
         float firstAmount = vector4f.x / vector4f.w;
         float secondAmount = vector4f.y / vector4f.w;
         float thirdAmount = Math.clamp(1.0F - (Math.max(Math.abs(firstAmount), Math.abs(secondAmount)) - 1.0F) * 4.0F, 0.0F, 1.0F);
         GL20.glUniform3f(this.getUniformLocation("SunScreen"), firstAmount * 0.5F + 0.5F, secondAmount * 0.5F + 0.5F, thirdAmount);
      } else {
         GL20.glUniform3f(this.getUniformLocation("SunScreen"), 0.5F, 0.5F, 0.0F);
      }

      this.setUniformFloat("ViewDistance", atmosphereRenderContext.viewDistance);
   }

   public static float[] createFloatArray(float... floatArray) {
      return floatArray;
   }

   public void setAtmosphereUniform(String text, int x, int y) {
      GL20.glUniform2f(this.getUniformLocation(text), x, y);
   }

   public void initializeShaders() {
      int index = getAtmosphereUniformLocation(35633, readShaderResource("atmosphere.vert"));

      try {
         for (int computedIndex = 0; computedIndex < SHADER_UNIFORM_NAMES.length; computedIndex++) {
            this.shaderPrograms[computedIndex] = this.parseAtmosphereColor(index, readShaderResource(SHADER_UNIFORM_NAMES[computedIndex] + ".frag"));
         }
      } finally {
         GL20.glDeleteShader(index);
      }

      this.dayTime = GL30.glGenVertexArrays();
      GL30.glBindVertexArray(this.dayTime);
      this.weatherTime = GL15.glGenBuffers();
      GL15.glBindBuffer(34962, this.weatherTime);
      GL15.glBufferData(34962, new float[]{0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F}, 35044);
      GL20.glEnableVertexAttribArray(0);
      GL20.glVertexAttribPointer(0, 2, 5126, false, 0, 0L);
      this.skyColor = GL11.glGenTextures();
      GL11.glBindTexture(3553, this.skyColor);
      GL11.glTexImage2D(3553, 0, 6408, 1, 1, 0, 6408, 5121, BufferUtils.createByteBuffer(4));
      GL11.glTexParameteri(3553, 10241, 9728);
      GL11.glTexParameteri(3553, 10240, 9728);
      this.shadersInitialized = true;
   }

   public static float[] interpolateOklab(float[] floatValues, float[] inputFloatValues, float value) {
      float[] computedFloatValues = srgbToOklab(floatValues);
      float[] firstFloatValues = srgbToOklab(inputFloatValues);

      for (int index = 0; index < 3; index++) {
         computedFloatValues[index] += (firstFloatValues[index] - computedFloatValues[index]) * calculateFactor(value);
      }

      return oklabToSrgb(computedFloatValues);
   }

   public void setUniformFloatArray(String text, float[] floatValues) {
      GL20.glUniform3f(this.getUniformLocation(text), floatValues[0], floatValues[1], floatValues[2]);
   }

   public static float calculateFactor(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }

   public void renderSunAtmosphere(fun.shpak.render.AtmosphereRenderContext atmosphereRenderContext, fun.shpak.render.AtmosphereSettings atmosphereSettings) {
      float[] floatValues = normalizedRgb(atmosphereSettings.tintColor);
      float[] computedFloatValues = calculateCelestialDirection(0.11F, atmosphereRenderContext.worldTime);
      this.setUniformIntArray(0, this.atmosphereData[0]);
      this.renderCelestialQuad(atmosphereRenderContext, false, computedFloatValues);
      this.setUniformFloatArray("SunDir", computedFloatValues);
      this.setUniformFloatArray("PalZenith", interpolateOklab(createFloatArray(0.16F, 0.19F, 0.38F), floatValues, 0.14F));
      this.setUniformFloatArray(
         "PalHorizonWarm", createFloatArray(calculateFactor(floatValues[0] * 1.12F), calculateFactor(floatValues[1] * 0.88F), calculateFactor(floatValues[2] * 0.62F))
      );
      this.setUniformFloatArray("PalHorizonCool", createFloatArray(0.56F, 0.62F, 0.8F));
      this.setUniformFloatArray("PalFogWarm", interpolateOklab(floatValues, createFloatArray(0.95F, 0.55F, 0.63F), 0.42F));
      this.setUniformFloatArray("PalFogCool", createFloatArray(0.6F, 0.67F, 0.82F));
      this.setUniformFloatArray(
         "PalRay", createFloatArray(calculateFactor(floatValues[0] * 1.08F), calculateFactor(floatValues[1] * 0.94F), calculateFactor(floatValues[2] * 0.72F))
      );
      this.setUniformFloat("FogDensity", atmosphereSettings.fogDensity);
      this.setUniformFloat("FogMinHeight", atmosphereSettings.fogMaxHeight - 18.0F);
      this.setUniformFloat("FogMaxHeight", atmosphereSettings.fogMaxHeight);
      this.setUniformFloat("GodRays", atmosphereSettings.godRaysStrength / 100.0F);
      this.setUniformFloat("Softness", atmosphereSettings.softness / 100.0F);
      bindAtmosphereShader();
   }

   public static float[] calculateCelestialDirection(float amount, long timestamp) {
      double computedAmount = (timestamp % 24000L + 24000L) % 24000L / 24000.0 - 0.25;
      computedAmount -= Math.floor(computedAmount);
      double firstAmount = (2.0 * computedAmount + 0.5 - Math.cos(computedAmount * Math.PI) * 0.5) / 3.0 * 2.0 * Math.PI;
      float secondAmount = -Math.sin((float)firstAmount) >= 0.0 ? 1.0F : -1.0F;
      return createFloatArray(secondAmount * (float)Math.cos(amount), (float)Math.sin(amount), 0.0F);
   }

   public static void uploadTextureData(int[] intValues, int index, int inputIndex) {
      if (intValues[2] != index || intValues[3] != inputIndex) {
         if (intValues[0] == 0) {
            intValues[0] = GL11.glGenTextures();
         }

         if (intValues[1] == 0) {
            intValues[1] = GL30.glGenFramebuffers();
         }

         GL11.glBindTexture(3553, intValues[0]);
         GL11.glTexImage2D(3553, 0, 34842, index, inputIndex, 0, 6408, 5126, (ByteBuffer)null);
         GL11.glTexParameteri(3553, 10241, 9729);
         GL11.glTexParameteri(3553, 10240, 9729);
         GL11.glTexParameteri(3553, 10242, 33071);
         GL11.glTexParameteri(3553, 10243, 33071);
         GL30.glBindFramebuffer(36160, intValues[1]);
         GL30.glFramebufferTexture2D(36160, 36064, 3553, intValues[0], 0);
         if (GL30.glCheckFramebufferStatus(36160) != 36053) {
            throw new IllegalStateException("Frost framebuffer incomplete");
         }

         intValues[2] = index;
         intValues[3] = inputIndex;
      }
   }

   public static int getAtmosphereUniformLocation(int count, String text) {
      int fragShader = GL20.glCreateShader(count);
      GL20.glShaderSource(fragShader, text);
      GL20.glCompileShader(fragShader);
      if (GL20.glGetShaderi(fragShader, 35713) == 0) {
         String name = GL20.glGetShaderInfoLog(fragShader);
         GL20.glDeleteShader(fragShader);
         throw new IllegalStateException(name);
      } else {
         return fragShader;
      }
   }

   public int parseAtmosphereColor(int index, String text) {
      int computedIndex = getAtmosphereUniformLocation(35632, text);
      int atmosphereColor = GL20.glCreateProgram();
      GL20.glAttachShader(atmosphereColor, index);
      GL20.glAttachShader(atmosphereColor, computedIndex);
      GL20.glBindAttribLocation(atmosphereColor, 0, "Position");
      GL30.glBindFragDataLocation(atmosphereColor, 0, "OutColor");
      GL20.glLinkProgram(atmosphereColor);
      GL20.glDeleteShader(computedIndex);
      if (GL20.glGetProgrami(atmosphereColor, 35714) == 0) {
         String computedText = GL20.glGetProgramInfoLog(atmosphereColor);
         GL20.glDeleteProgram(atmosphereColor);
         throw new IllegalStateException(computedText);
      } else {
         return atmosphereColor;
      }
   }

   public int getUniformLocation(String text) {
      return GL20.glGetUniformLocation(this.activeShaderProgram, text);
   }

   public static String readShaderResource(String text) {
      try (InputStream resourceAsStream = AtmosphereRenderer.class.getResourceAsStream("/assets/shpak/shaders/frost/" + text)) {
         if (resourceAsStream == null) {
            throw new IllegalStateException("Нет шейдера " + text);
         } else {
            return new String(resourceAsStream.readAllBytes(), StandardCharsets.UTF_8);
         }
      } catch (IOException exception) {
         throw new IllegalStateException(exception);
      }
   }

   public void renderMoonAtmosphere(fun.shpak.render.AtmosphereRenderContext atmosphereRenderContext, fun.shpak.render.AtmosphereSettings atmosphereSettings) {
      ThemeDefinition themeDefinition = varArray[Math.clamp(atmosphereSettings.particleStyle.ordinal() - 1, 0, 2)];
      float[] floatValues = calculateCelestialDirection(themeDefinition.elevation(), atmosphereRenderContext.worldTime);
      int computedSkyColor = this.skyColor;
      if (themeDefinition.lights() > 0.001F) {
         int x = Math.max(1, atmosphereRenderContext.framebufferWidth / 4);
         int y = Math.max(1, atmosphereRenderContext.framebufferHeight / 4);

         for (int index = 1; index < 5; index++) {
            uploadTextureData(this.atmosphereData[index], x, y);
         }

         this.setUniformIntArray(2, this.atmosphereData[1]);
         this.renderCelestialQuad(atmosphereRenderContext, true, floatValues);
         this.setAtmosphereUniform("OutSize", x, y);
         GL20.glUniform2f(this.getUniformLocation("SourceTexel"), 1.0F / atmosphereRenderContext.framebufferWidth, 1.0F / atmosphereRenderContext.framebufferHeight);
         this.setUniformFloat("Threshold", 0.62F);
         this.setUniformFloat("Focus", 6.0F);
         bindAtmosphereShader();
         this.setUniformIntArray(3, this.atmosphereData[2]);
         this.setUniformInt("Sampler0", 0, this.atmosphereData[1][0]);
         this.setAtmosphereUniform("OutSize", x, y);
         this.setUniformFloat("MaxRadius", 6.0F);
         this.setUniformFloat("Gain", 2.6F);
         bindAtmosphereShader();
         this.setUniformIntArray(4, this.atmosphereData[3]);
         this.setUniformInt("Sampler0", 0, this.atmosphereData[2][0]);
         this.setUniformInt("Sampler1", 1, this.atmosphereData[2][0]);
         this.setAtmosphereUniform("OutSize", x, y);
         this.setUniformFloat("Step", 1.5F);
         this.setUniformFloat("Gain", 1.0F);
         this.setUniformFloat("Mix", 0.0F);
         this.setUniformFloatArray("Tint", createFloatArray(1.0F, 1.0F, 1.0F));
         bindAtmosphereShader();
         this.setUniformIntArray(4, this.atmosphereData[4]);
         this.setUniformInt("Sampler0", 0, this.atmosphereData[3][0]);
         this.setUniformInt("Sampler1", 1, this.atmosphereData[2][0]);
         this.setAtmosphereUniform("OutSize", x, y);
         this.setUniformFloat("Step", 6.0F);
         this.setUniformFloat("Gain", 2.2F);
         this.setUniformFloat("Mix", 1.0F);
         this.setUniformFloatArray("Tint", themeDefinition.glowTint());
         bindAtmosphereShader();
         computedSkyColor = this.atmosphereData[4][0];
      }

      this.setUniformIntArray(1, this.atmosphereData[0]);
      this.renderCelestialQuad(atmosphereRenderContext, true, floatValues);
      this.setUniformInt("Sampler2", 2, computedSkyColor);
      this.setUniformFloat("PixelWorld", 2.0F * (float)Math.tan(atmosphereRenderContext.verticalFovRadians * 0.5F) / atmosphereRenderContext.framebufferHeight);
      this.setUniformFloat("GroundY", atmosphereRenderContext.groundY);
      GL20.glUniform1i(this.getUniformLocation("Kind"), themeDefinition.kind());
      this.setUniformFloatArray("SunDir", floatValues);
      this.setUniformFloatArray("LightDir", themeDefinition.inheritSun() ? floatValues : createFloatArray(0.0F, 1.0F, 0.0F));
      this.setUniformFloatArray("SkyTop", themeDefinition.skyTop());
      this.setUniformFloatArray("SkyHorizon", themeDefinition.skyHorizon());
      this.setUniformFloatArray("SkySun", themeDefinition.skySun());
      this.setUniformFloatArray("HazeColor", themeDefinition.hazeColor());
      this.setUniformFloatArray("ParticleColor", themeDefinition.particleColor());
      this.setUniformFloatArray("ShadowTint", themeDefinition.shadowTint());
      this.setUniformFloatArray("LightTint", themeDefinition.lightTint());
      this.setUniformFloatArray("LightGain", themeDefinition.lightGain());
      GL20.glUniform4f(this.getUniformLocation("GradeParams"), themeDefinition.gradeParams()[0], themeDefinition.gradeParams()[1], themeDefinition.gradeParams()[2], themeDefinition.gradeParams()[3]);
      this.setUniformFloat("Amount", atmosphereSettings.bloomAmount / 100.0F);
      this.setUniformFloat("Speed", atmosphereSettings.speed / 100.0F);
      this.setUniformFloat("Haze", atmosphereSettings.hazeStrength / 100.0F * themeDefinition.hazeScale() * 2.0F);
      this.setUniformFloat("Grade", atmosphereSettings.contrastGrade / 100.0F);
      this.setUniformFloat("Vignette", atmosphereSettings.vignetteAmount / 100.0F);
      this.setUniformFloat("Lights", themeDefinition.lights());
      this.setUniformFloat("Rays", themeDefinition.rays());
      this.setUniformFloat("Shimmer", themeDefinition.shimmer());
      this.setUniformFloat("SkyMix", themeDefinition.skyMix());
      this.setUniformFloat("Chroma", themeDefinition.chroma());
      this.setUniformFloat("Relight", themeDefinition.relight());
      this.setUniformFloat("Occlusion", themeDefinition.occlusion());
      this.setUniformFloat("SnowCover", themeDefinition.snowCover());
      bindAtmosphereShader();
   }

   public void setUniformFloat(String text, float amount) {
      GL20.glUniform1f(this.getUniformLocation(text), amount);
   }

   public static void bindAtmosphereShader() {
      GL11.glDrawArrays(5, 0, 4);
   }
}
