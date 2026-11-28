package fun.shpak.util.render;

import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.util.system.RenderCallback;
import fun.shpak.render.BloomRenderer;
import fun.shpak.util.render.ScissorStack;
import fun.shpak.util.IMinecraft;
import java.awt.Color;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Generated;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class PrimitiveShapeRenderer implements IMinecraft {
   public static final ConcurrentHashMap<String, Identifier> skinTextureCache = new ConcurrentHashMap<>();
   public static final UUID DEFAULT_SKIN_UUID = new UUID(0L, 0L);
   public static final float[][] GLASS_HIGHLIGHT_SAMPLES = new float[][]{
      {0.05F, 0.08F, 8.6F},
      {0.92F, 0.1F, 8.8F},
      {0.16F, 0.78F, 6.3F},
      {0.77F, 0.8F, 6.5F},
      {0.31F, 0.18F, 6.0F},
      {0.58F, 0.74F, 5.8F},
      {0.45F, 0.45F, 5.1F},
      {0.86F, 0.46F, 5.3F},
      {0.23F, 0.52F, 4.9F},
      {0.67F, 0.3F, 5.0F},
      {0.11F, 0.34F, 5.5F},
      {0.38F, 0.7F, 5.2F},
      {0.72F, 0.16F, 5.7F},
      {0.95F, 0.68F, 5.1F}
   };
   public static final float[][] GLASS_STREAK_SAMPLES = new float[][]{
      {0.05F, 4.0F, 9.6F},
      {0.87F, 4.0F, 9.2F},
      {0.5F, 8.0F, 7.4F},
      {0.18F, 13.0F, 6.2F},
      {0.72F, 13.0F, 6.0F},
      {0.07F, 21.0F, 5.6F},
      {0.91F, 21.0F, 5.8F},
      {0.24F, 30.0F, 5.4F},
      {0.66F, 30.0F, 5.5F},
      {0.04F, 38.0F, 6.8F},
      {0.9F, 38.0F, 7.0F},
      {0.15F, 47.0F, 5.4F},
      {0.78F, 47.0F, 5.5F},
      {0.08F, 56.0F, 5.1F},
      {0.92F, 56.0F, 5.2F},
      {0.23F, 65.0F, 5.8F},
      {0.69F, 65.0F, 5.9F},
      {0.52F, 71.0F, 7.2F},
      {0.06F, 74.0F, 7.6F},
      {0.88F, 74.0F, 7.4F},
      {0.14F, 85.0F, 5.7F},
      {0.82F, 85.0F, 5.8F},
      {0.09F, 97.0F, 6.5F},
      {0.9F, 98.0F, 6.6F}
   };

   public static void drawBox(MatrixStack matrices, Box boundingBox, int color, float amount, boolean enabled) {
      drawBoxes(matrices, List.of(boundingBox), color, amount, enabled);
   }

   public static void drawBoxes(MatrixStack matrices, Collection<Box> collection, int color, float amount, boolean enabled) {
      if (IMinecraft.mc.world != null && !collection.isEmpty()) {
         float redFloat = TextRenderHelper.getRedFloat(color);
         float greenFloat = TextRenderHelper.getGreenFloat(color);
         float blueFloat = TextRenderHelper.getBlueFloat(color);
         float alphaFloat = TextRenderHelper.getAlphaFloat(color);
         Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
         matrices.push();
         matrices.translate(-camera.x, -camera.y, -camera.z);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
         Tessellator instance = Tessellator.getInstance();
         if (enabled) {
            BufferBuilder bufferBuilder = instance.begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);

            for (Box vec3i : collection) {
               renderBoxFaceQuad(bufferBuilder, positionMatrix, vec3i, redFloat, greenFloat, blueFloat, alphaFloat * 0.25F);
            }

            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
         }

         RenderSystem.lineWidth(amount);
         BufferBuilder computedBufferBuilder = instance.begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

         for (Box boundingBox : collection) {
            appendBoxEdges(computedBufferBuilder, positionMatrix, boundingBox, redFloat, greenFloat, blueFloat, alphaFloat);
         }

         BufferRenderer.drawWithGlobalProgram(computedBufferBuilder.end());
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
         matrices.pop();
      }
   }

   public static Vector3f projectWorldPosition(Vec3d position, Matrix4f projectionMatrix, Vec3d inputPosition, Quaternionf quaternionf) {
      Vector3f vector = new Vector3f((float)(position.x - inputPosition.x), (float)(position.y - inputPosition.y), (float)(position.z - inputPosition.z));
      vector.rotate(new Quaternionf(quaternionf).conjugate());
      Vector4f vector4f = new Vector4f(vector.x, vector.y, vector.z, 1.0F);
      projectionMatrix.transform(vector4f);
      if (vector4f.w <= 1.0E-5F) {
         return null;
      }

      float x = (vector4f.x / vector4f.w * 0.5F + 0.5F) * IMinecraft.mc.getWindow().getScaledWidth();
      float y = (1.0F - (vector4f.y / vector4f.w * 0.5F + 0.5F)) * IMinecraft.mc.getWindow().getScaledHeight();
      return Float.isFinite(x) && Float.isFinite(y) ? new Vector3f(x, y, vector4f.z / vector4f.w) : null;
   }

   public static void renderBoxFaceQuad(BufferBuilder bufferBuilder, Matrix4f matrix4f, Box Vec3i, float x, float y, float width, float amount) {
      float computedX = (float)Vec3i.minX;
      float computedY = (float)Vec3i.minY;
      float computedWidth = (float)Vec3i.minZ;
      float firstX = (float)Vec3i.maxX;
      float firstY = (float)Vec3i.maxY;
      float firstWidth = (float)Vec3i.maxZ;
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, computedY, computedWidth, firstX, computedY, computedWidth, firstX, computedY, firstWidth, computedX, computedY, firstWidth, x, y, width, amount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, firstY, computedWidth, computedX, firstY, firstWidth, firstX, firstY, firstWidth, firstX, firstY, computedWidth, x, y, width, amount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, computedY, computedWidth, computedX, firstY, computedWidth, firstX, firstY, computedWidth, firstX, computedY, computedWidth, x, y, width, amount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, computedY, firstWidth, firstX, computedY, firstWidth, firstX, firstY, firstWidth, computedX, firstY, firstWidth, x, y, width, amount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, computedY, computedWidth, computedX, computedY, firstWidth, computedX, firstY, firstWidth, computedX, firstY, computedWidth, x, y, width, amount);
      renderRoundedQuad(bufferBuilder, matrix4f, firstX, computedY, computedWidth, firstX, firstY, computedWidth, firstX, firstY, firstWidth, firstX, computedY, firstWidth, x, y, width, amount);
   }

   public static void appendBoxEdges(BufferBuilder bufferBuilder, Matrix4f matrix4f, Box boundingBox, float amount, float inputAmount, float firstAmount, float secondAmount) {
      float x = (float)boundingBox.minX;
      float y = (float)boundingBox.minY;
      float width = (float)boundingBox.minZ;
      float computedX = (float)boundingBox.maxX;
      float computedAmount = (float)boundingBox.maxY;
      float computedWidth = (float)boundingBox.maxZ;

      for (float firstY : new float[]{y, computedAmount}) {
         renderRoundedQuad(bufferBuilder, matrix4f, x, firstY, width, computedX, firstY, width, amount, inputAmount, firstAmount, secondAmount);
         renderRoundedQuad(bufferBuilder, matrix4f, computedX, firstY, width, computedX, firstY, computedWidth, amount, inputAmount, firstAmount, secondAmount);
         renderRoundedQuad(bufferBuilder, matrix4f, computedX, firstY, computedWidth, x, firstY, computedWidth, amount, inputAmount, firstAmount, secondAmount);
         renderRoundedQuad(bufferBuilder, matrix4f, x, firstY, computedWidth, x, firstY, width, amount, inputAmount, firstAmount, secondAmount);
      }

      renderRoundedQuad(bufferBuilder, matrix4f, x, y, width, x, computedAmount, width, amount, inputAmount, firstAmount, secondAmount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, y, width, computedX, computedAmount, width, amount, inputAmount, firstAmount, secondAmount);
      renderRoundedQuad(bufferBuilder, matrix4f, computedX, y, computedWidth, computedX, computedAmount, computedWidth, amount, inputAmount, firstAmount, secondAmount);
      renderRoundedQuad(bufferBuilder, matrix4f, x, y, computedWidth, x, computedAmount, computedWidth, amount, inputAmount, firstAmount, secondAmount);
   }

   public static void renderRoundedQuad(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      float x,
      float y,
      float width,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      float eighthAmount,
      float ninthAmount,
      float tenthAmount,
      float eleventhAmount
   ) {
      bufferBuilder.vertex(matrix4f, x, y, width).color(eighthAmount, ninthAmount, tenthAmount, eleventhAmount);
      bufferBuilder.vertex(matrix4f, amount, inputAmount, firstAmount).color(eighthAmount, ninthAmount, tenthAmount, eleventhAmount);
      bufferBuilder.vertex(matrix4f, secondAmount, thirdAmount, fourthAmount).color(eighthAmount, ninthAmount, tenthAmount, eleventhAmount);
      bufferBuilder.vertex(matrix4f, fifthAmount, sixthAmount, seventhAmount).color(eighthAmount, ninthAmount, tenthAmount, eleventhAmount);
   }

   public static void renderRoundedQuad(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      float x,
      float y,
      float width,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount
   ) {
      bufferBuilder.vertex(matrix4f, x, y, width).color(secondAmount, thirdAmount, fourthAmount, fifthAmount);
      bufferBuilder.vertex(matrix4f, amount, inputAmount, firstAmount).color(secondAmount, thirdAmount, fourthAmount, fifthAmount);
   }

   public static void renderItemStackScaled(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float secondAmount) {
      if (drawContext != null && itemStack != null && !itemStack.isEmpty()) {
         MatrixStack matrices = drawContext.getMatrices();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         matrices.push();
         matrices.translate(amount, inputAmount, secondAmount);
         matrices.scale(firstAmount, firstAmount, 1.0F);
         AbstractTexture instance = MinecraftClient.getInstance().getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
         if (instance != null && firstAmount > 1.0F) {
            instance.setFilter(true, false);
            drawContext.drawItem(itemStack, 0, 0);
            drawContext.draw();
            instance.setFilter(false, false);
         } else {
            drawContext.drawItem(itemStack, 0, 0);
         }

         matrices.pop();
      }
   }

   public static void drawGradientShape(
      MatrixStack matrices, float x, float y, float width, float amount, float inputAmount, int index, int inputIndex, int firstIndex, int secondIndex, int thirdIndex, int fourthIndex
   ) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GRADIENT_KEY);
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      GlUniform uniform = shaderLoader.getUniform("Size");
      GlUniform computedUniform = shaderLoader.getUniform("Radius");
      GlUniform firstUniform = shaderLoader.getUniform("Smoothness");
      GlUniform secondUniform = shaderLoader.getUniform("LeftTopColor");
      GlUniform thirdUniform = shaderLoader.getUniform("LeftBottomColor");
      GlUniform fourthUniform = shaderLoader.getUniform("CenterTopColor");
      GlUniform fifthUniform = shaderLoader.getUniform("CenterBottomColor");
      GlUniform sixthUniform = shaderLoader.getUniform("RightTopColor");
      GlUniform seventhUniform = shaderLoader.getUniform("RightBottomColor");
      if (uniform != null) {
         uniform.set(width, amount);
      }

      if (computedUniform != null) {
         computedUniform.set(inputAmount, inputAmount, inputAmount, inputAmount);
      }

      if (firstUniform != null) {
         firstUniform.set(1.0F);
      }

      setColorUniform(secondUniform, index);
      setColorUniform(thirdUniform, inputIndex);
      setColorUniform(fourthUniform, firstIndex);
      setColorUniform(fifthUniform, secondIndex);
      setColorUniform(sixthUniform, thirdIndex);
      setColorUniform(seventhUniform, fourthIndex);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
      renderQuad(instance, positionMatrix, x, y, width, amount, 1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShader(ShapeShaderKeys.GRADIENT_KEY);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.disableBlend();
   }

   public static void drawGradientShadow(
      MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index, int inputIndex, int firstIndex, int secondIndex
   ) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.SHADOW_RECT_KEY);
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      float computedAmount = firstAmount + fourthAmount * 2.0F;
      float fifthAmount = secondAmount + fourthAmount * 2.0F;
      float sixthAmount = amount - fourthAmount;
      float seventhAmount = inputAmount - fourthAmount;
      GlUniform uniform = shaderLoader.getUniform("Size");
      GlUniform computedUniform = shaderLoader.getUniform("Softness");
      GlUniform firstUniform = shaderLoader.getUniform("Radius");
      GlUniform secondUniform = shaderLoader.getUniform("TopLeftColor");
      GlUniform thirdUniform = shaderLoader.getUniform("TopRightColor");
      GlUniform fourthUniform = shaderLoader.getUniform("BottomLeftColor");
      GlUniform fifthUniform = shaderLoader.getUniform("BottomRightColor");
      if (uniform != null) {
         uniform.set(computedAmount, fifthAmount);
      }

      if (computedUniform != null) {
         computedUniform.set(fourthAmount);
      }

      if (firstUniform != null) {
         firstUniform.set(thirdAmount);
      }

      setColorUniform(secondUniform, index);
      setColorUniform(thirdUniform, inputIndex);
      setColorUniform(fourthUniform, firstIndex);
      setColorUniform(fifthUniform, secondIndex);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
      instance.vertex(positionMatrix, sixthAmount, seventhAmount, 0.0F).texture(0.0F, 0.0F);
      instance.vertex(positionMatrix, sixthAmount, seventhAmount + fifthAmount, 0.0F).texture(0.0F, 1.0F);
      instance.vertex(positionMatrix, sixthAmount + computedAmount, seventhAmount + fifthAmount, 0.0F).texture(1.0F, 1.0F);
      instance.vertex(positionMatrix, sixthAmount + computedAmount, seventhAmount, 0.0F).texture(1.0F, 0.0F);
      RenderSystem.setShader(ShapeShaderKeys.SHADOW_RECT_KEY);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.disableBlend();
   }

   public static void drawShadow(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index) {
      drawGradientShadow(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, index, index, index, index);
   }

   public static void drawTextureUv(
      MatrixStack matrices, Identifier texture, float x, float y, float width, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index
   ) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderTexture(0, texture);
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      float[] floatValues = normalizedRgba(index);
      float computedAmount = floatValues[0];
      float fourthAmount = floatValues[1];
      float fifthAmount = floatValues[2];
      float sixthAmount = floatValues[3];
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      renderTexturedQuad(instance, positionMatrix, x, y, width, amount, inputAmount, firstAmount, secondAmount, thirdAmount, computedAmount, fourthAmount, fifthAmount, sixthAmount);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.setShaderTexture(0, 0);
      RenderSystem.disableBlend();
   }

   public static void drawTexture(MatrixStack matrices, Identifier texture, float amount, float inputAmount, float firstAmount, float secondAmount, int index) {
      drawTextureUv(matrices, texture, amount, inputAmount, firstAmount, secondAmount, 0.0F, 0.0F, 1.0F, 1.0F, index);
   }

   public static void drawTextureRectAdditive(MatrixStack matrixStack, Identifier texture, float x, float y, float width, float amount, int color) {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SrcFactor.SRC_ALPHA, DstFactor.ONE, SrcFactor.ZERO, DstFactor.ONE);
      RenderSystem.setShaderTexture(0, texture);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      Matrix4f matrix4f = matrixStack.peek().getPositionMatrix();
      int color2 = color >> 24 & 0xFF;
      float computedAmount = (color >> 16 & 0xFF) / 255.0F;
      float firstAmount = (color >> 8 & 0xFF) / 255.0F;
      float secondAmount = (color & 0xFF) / 255.0F;
      float thirdAmount = color2 / 255.0F;
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      renderTexturedQuad(bufferBuilder, matrix4f, x, y, width, amount, 0.0F, 0.0F, 1.0F, 1.0F, computedAmount, firstAmount, secondAmount, thirdAmount);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
      RenderSystem.setShaderTexture(0, 0);
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public static void drawSprite(MatrixStack matrices, Sprite sprite, float amount, float inputAmount, float firstAmount, int index) {
      Identifier atlasId = sprite.getAtlasId();
      setTextureClamping(atlasId, true);

      try {
         drawTextureUv(matrices, atlasId, amount, inputAmount, firstAmount, firstAmount, sprite.getMinU(), sprite.getMinV(), sprite.getMaxU(), sprite.getMaxV(), index);
      } finally {
         setTextureClamping(atlasId, false);
      }
   }

   public static void setTextureClamping(Identifier texture, boolean enabled) {
      AbstractTexture ItemModelManager = IMinecraft.mc.getTextureManager().getTexture(texture);
      if (ItemModelManager != null) {
         ItemModelManager.setFilter(enabled, true);
      }
   }

   public static void drawPlayerFaceByName(MatrixStack matrices, String text, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      if (text != null && !text.isEmpty()) {
         Identifier texture = getSkinByName(text);
         drawPlayerFaceTexture(matrices, texture, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount);
      }
   }

   public static void drawPlayerFaceByUuid(MatrixStack matrices, UUID uuid, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      if (uuid != null) {
         Identifier texture = getSkinByUuid(uuid);
         drawPlayerFaceTexture(matrices, texture, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount);
      }
   }

   public static void drawPlayerFaceTexture(MatrixStack matrixStack, Identifier texture, float x, float y, float width, float amount, float inputAmount, float firstAmount) {
      if (texture == null) {
         texture = DefaultSkinHelper.getSkinTextures(DEFAULT_SKIN_UUID).texture();
      }

      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderTexture(0, texture);
      ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.FACE_KEY);
      Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
      GlUniform uniform = shaderLoader.getUniform("location");
      GlUniform computedUniform = shaderLoader.getUniform("size");
      GlUniform firstUniform = shaderLoader.getUniform("radius");
      GlUniform secondUniform = shaderLoader.getUniform("alpha");
      GlUniform thirdUniform = shaderLoader.getUniform("u");
      GlUniform fourthUniform = shaderLoader.getUniform("v");
      GlUniform fifthUniform = shaderLoader.getUniform("w");
      GlUniform sixthUniform = shaderLoader.getUniform("h");
      GlUniform seventhUniform = shaderLoader.getUniform("hurtPercent");
      if (uniform != null) {
         uniform.set(x, y);
      }

      if (computedUniform != null) {
         computedUniform.set(width, width);
      }

      if (firstUniform != null) {
         firstUniform.set(amount);
      }

      if (secondUniform != null) {
         secondUniform.set(inputAmount);
      }

      if (thirdUniform != null) {
         thirdUniform.set(0.125F);
      }

      if (fourthUniform != null) {
         fourthUniform.set(0.125F);
      }

      if (fifthUniform != null) {
         fifthUniform.set(0.125F);
      }

      if (sixthUniform != null) {
         sixthUniform.set(0.125F);
      }

      if (seventhUniform != null) {
         seventhUniform.set(firstAmount);
      }

      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
      instance.vertex(positionMatrix, x, y, 0.0F).texture(0.0F, 0.0F);
      instance.vertex(positionMatrix, x, y + width, 0.0F).texture(0.0F, 1.0F);
      instance.vertex(positionMatrix, x + width, y + width, 0.0F).texture(1.0F, 1.0F);
      instance.vertex(positionMatrix, x + width, y, 0.0F).texture(1.0F, 0.0F);
      RenderSystem.setShader(ShapeShaderKeys.FACE_KEY);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      drawPlayerHead(matrixStack, texture, x, y, width, amount, inputAmount, firstAmount);
      RenderSystem.setShaderTexture(0, 0);
      RenderSystem.disableBlend();
   }

   public static void drawPlayerHead(MatrixStack matrixStack, Identifier texture, float x, float y, float width, float amount, float inputAmount, float firstAmount) {
      RenderSystem.setShaderTexture(0, texture);
      ShaderProgram shaderProgram = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.FACE_KEY);
      Matrix4f matrix4f = matrixStack.peek().getPositionMatrix();
      GlUniform UpdatePlayerAbilitiesC2SPacket = shaderProgram.getUniform("location");
      GlUniform UpgradeData = shaderProgram.getUniform("size");
      GlUniform uniformLogic = shaderProgram.getUniform("radius");
      GlUniform uniformBuiltinLogic = shaderProgram.getUniform("alpha");
      GlUniform palettedContainer0 = shaderProgram.getUniform("u");
      GlUniform palettedContainer1 = shaderProgram.getUniform("v");
      GlUniform palettedContainer = shaderProgram.getUniform("w");
      GlUniform palettedContainer3 = shaderProgram.getUniform("h");
      GlUniform palettedContainer4 = shaderProgram.getUniform("hurtPercent");
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(x, y);
      }

      if (UpgradeData != null) {
         UpgradeData.set(width, width);
      }

      if (uniformLogic != null) {
         uniformLogic.set(amount);
      }

      if (uniformBuiltinLogic != null) {
         uniformBuiltinLogic.set(inputAmount);
      }

      if (palettedContainer0 != null) {
         palettedContainer0.set(0.625F);
      }

      if (palettedContainer1 != null) {
         palettedContainer1.set(0.125F);
      }

      if (palettedContainer != null) {
         palettedContainer.set(0.125F);
      }

      if (palettedContainer3 != null) {
         palettedContainer3.set(0.125F);
      }

      if (palettedContainer4 != null) {
         palettedContainer4.set(firstAmount);
      }

      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
      bufferBuilder.vertex(matrix4f, x, y, 0.0F).texture(0.0F, 0.0F);
      bufferBuilder.vertex(matrix4f, x, y + width, 0.0F).texture(0.0F, 1.0F);
      bufferBuilder.vertex(matrix4f, x + width, y + width, 0.0F).texture(1.0F, 1.0F);
      bufferBuilder.vertex(matrix4f, x + width, y, 0.0F).texture(1.0F, 0.0F);
      RenderSystem.setShader(ShapeShaderKeys.FACE_KEY);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public static Identifier getPlayerSkin(PlayerEntity player) {
      if (IMinecraft.mc.getNetworkHandler() == null) {
         return DefaultSkinHelper.getSkinTextures(player.getUuid()).texture();
      }

      PlayerListEntry networkHandler = IMinecraft.mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
      return networkHandler != null ? networkHandler.getSkinTextures().texture() : DefaultSkinHelper.getSkinTextures(player.getUuid()).texture();
   }

   public static Identifier getSkinByName(String text) {
      String computedText = text.toLowerCase(Locale.ROOT);
      Identifier result = skinTextureCache.get(computedText);
      if (result != null) {
         return result;
      }

      if (IMinecraft.mc.getNetworkHandler() != null) {
         for (PlayerListEntry playerListEntry : IMinecraft.mc.getNetworkHandler().getPlayerList()) {
            if (playerListEntry.getProfile().getName().equalsIgnoreCase(text)) {
               Identifier skinTextures = playerListEntry.getSkinTextures().texture();
               skinTextureCache.put(computedText, skinTextures);
               return skinTextures;
            }
         }
      }

      if (IMinecraft.mc.world != null) {
         for (PlayerEntity player : IMinecraft.mc.world.getPlayers()) {
            if (player.getName().getString().equalsIgnoreCase(text)) {
               Identifier computedResult = getPlayerSkin(player);
               skinTextureCache.put(computedText, computedResult);
               return computedResult;
            }
         }
      }

      Identifier computedSkinTextures = DefaultSkinHelper.getSkinTextures(UUID.nameUUIDFromBytes(text.getBytes())).texture();
      skinTextureCache.put(computedText, computedSkinTextures);
      return computedSkinTextures;
   }

   public static Identifier getSkinByUuid(UUID uuid) {
      String text = uuid.toString();
      if (skinTextureCache.containsKey(text)) {
         return skinTextureCache.get(text);
      }

      if (IMinecraft.mc.getNetworkHandler() != null) {
         PlayerListEntry networkHandler = IMinecraft.mc.getNetworkHandler().getPlayerListEntry(uuid);
         if (networkHandler != null) {
            Identifier skinTextures = networkHandler.getSkinTextures().texture();
            skinTextureCache.put(text, skinTextures);
            return skinTextures;
         }
      }

      if (IMinecraft.mc.world != null) {
         PlayerEntity playerByUuid = IMinecraft.mc.world.getPlayerByUuid(uuid);
         if (playerByUuid != null) {
            Identifier result = getPlayerSkin(playerByUuid);
            skinTextureCache.put(text, result);
            return result;
         }
      }

      return DefaultSkinHelper.getSkinTextures(uuid).texture();
   }

   public static void drawRoundedRect(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index) {
      drawRoundedRectWithCorners(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index);
   }

   public static void drawGlassPanel(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, int color, boolean enabled, float thirdAmount, float fourthAmount) {
      if (!(thirdAmount < 0.08F)) {
         float computedAmount = thirdAmount;
         int color2 = (int)(34.0F * computedAmount);
         int index = TextRenderHelper.blendColors(color, color2);
         drawGradientShadow(matrices, amount - 1.0F, inputAmount - 1.0F, firstAmount + 2.0F, secondAmount + 2.0F, 8.5F, 4.5F, index, index, index, index);
         int computedIndex = (int)(60.0F * computedAmount);
         int firstIndex = TextRenderHelper.blendQuadColors(0, 0, 0, computedIndex);
         drawGradientShadow(matrices, amount - 0.5F, inputAmount - 0.5F, firstAmount + 1.0F, secondAmount + 1.0F, 6.5F, 4.0F, firstIndex, firstIndex, firstIndex, firstIndex);
         if (enabled) {
            int computedColor = TextRenderHelper.blendColors(color, (int)(255.0F * computedAmount));
            drawTintedPanel(matrices, amount, inputAmount, firstAmount, secondAmount, 6.0F, 6.5F, computedColor);
            drawGlassHighlights(matrices, amount, inputAmount, firstAmount, secondAmount, computedColor);
         } else {
            drawRoundedRect(matrices, amount, inputAmount, firstAmount, secondAmount, 6.5F, TextRenderHelper.blendQuadColors(10, 10, 10, (int)(220.0F * computedAmount)));
            int computedColor2 = (int)(100.0F * computedAmount);
            int currentTimeMillis = (int)((float)(System.currentTimeMillis() % 4000L) / 4000.0F * 360.0F);
            int interpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis), computedColor2);
            int computedInterpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis + 90), computedColor2);
            int firstInterpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis + 180), computedColor2);
            int secondInterpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis + 45), computedColor2);
            int thirdInterpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis + 135), computedColor2);
            int fourthInterpolatedColor = TextRenderHelper.blendColors(TextRenderHelper.getInterpolatedColor(currentTimeMillis + 225), computedColor2);
            drawGradientShape(matrices, amount, inputAmount, firstAmount, secondAmount, 6.5F, interpolatedColor, secondInterpolatedColor, computedInterpolatedColor, thirdInterpolatedColor, firstInterpolatedColor, fourthInterpolatedColor);
            int secondIndex = (int)(80.0F * computedAmount);
            int thirdIndex = TextRenderHelper.blendQuadColors(0, 0, 0, secondIndex);
            int fourthIndex = TextRenderHelper.blendQuadColors(0, 0, 0, 0);
            drawGradientShape(matrices, amount, inputAmount, firstAmount, secondAmount, 6.5F, thirdIndex, thirdIndex, fourthIndex, fourthIndex, thirdIndex, thirdIndex);
         }
      }
   }

   public static void drawGlassHighlights(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, int color) {
      if (!(firstAmount <= 6.0F) && !(secondAmount <= 6.0F)) {
         float computedAmount = amount - 1.0F;
         float thirdAmount = inputAmount + 1.0F;
         float fourthAmount = Math.max(1.0F, firstAmount - 2.0F);
         float fifthAmount = Math.max(1.0F, secondAmount - 2.0F);
         float alpha = (color >>> 24 & 0xFF) / 255.0F;
         if (!(alpha <= 0.001F)) {
            if (fifthAmount <= 20.0F) {
               float sixthAmount = Math.min(GLASS_HIGHLIGHT_SAMPLES.length, 3.7F + Math.max(0.0F, (fourthAmount - 84.0F) / 32.0F));
               int computedColor = TextRenderHelper.blendColors(TextRenderHelper.applyAlpha(color, 0.62F), Math.max(0, Math.min(255, (int)(82.0F * alpha))));
               fun.shpak.util.render.ScissorStack.push();
               fun.shpak.util.render.ScissorStack.clipScaledBounds(computedAmount, thirdAmount, fourthAmount, fifthAmount);

               try {
                  for (int index = 0; index < GLASS_HIGHLIGHT_SAMPLES.length; index++) {
                     float seventhAmount = sixthAmount - index;
                     if (!(seventhAmount <= 0.0F)) {
                        float eighthAmount = Math.max(0.0F, Math.min(1.0F, seventhAmount));
                        eighthAmount = eighthAmount * eighthAmount * (3.0F - 2.0F * eighthAmount);
                        if (!(eighthAmount <= 0.02F)) {
                           float ninthAmount = GLASS_HIGHLIGHT_SAMPLES[index][2];
                           float tenthAmount = computedAmount + 0.8F + GLASS_HIGHLIGHT_SAMPLES[index][0] * Math.max(1.0F, fourthAmount - ninthAmount + 1.6F);
                           float eleventhAmount = thirdAmount - 1.2F + GLASS_HIGHLIGHT_SAMPLES[index][1] * Math.max(1.0F, fifthAmount - ninthAmount + 2.4F);
                           int color2 = Math.max(0, Math.min(255, (int)(86.0F * eighthAmount * alpha)));
                           if (color2 > 0) {
                              int computedIndex = TextRenderHelper.blendColors(computedColor, color2);
                              drawUniformRoundedOutline(matrices, tenthAmount, eleventhAmount, ninthAmount, ninthAmount, 0.0F, 0.5F, computedIndex, computedIndex, computedIndex, computedIndex);
                           }
                        }
                     }
                  }
               } finally {
                  fun.shpak.util.render.ScissorStack.disable();
                  fun.shpak.util.render.ScissorStack.pop();
               }
            } else {
               byte byteValue = 10;
               float twelfthAmount = Math.max(0.0F, fifthAmount - 24.0F);
               float thirteenthAmount = Math.min(GLASS_STREAK_SAMPLES.length, byteValue + twelfthAmount / 10.0F);
               float fourteenthAmount = Math.max(0.0F, Math.min(1.0F, (fifthAmount - 10.0F) / 16.0F));
               fourteenthAmount = fourteenthAmount * fourteenthAmount * (3.0F - 2.0F * fourteenthAmount);
               int firstColor = TextRenderHelper.blendColors(TextRenderHelper.applyAlpha(color, 0.72F), Math.max(0, Math.min(255, (int)(40.0F * alpha))));
               fun.shpak.util.render.ScissorStack.push();
               fun.shpak.util.render.ScissorStack.clipScaledBounds(computedAmount, thirdAmount, fourthAmount, fifthAmount);

               try {
                  for (int firstIndex = 0; firstIndex < GLASS_STREAK_SAMPLES.length; firstIndex++) {
                     float fifteenthAmount = thirteenthAmount - firstIndex;
                     if (!(fifteenthAmount <= 0.0F)) {
                        float sixteenthAmount = Math.max(0.0F, Math.min(1.0F, fifteenthAmount));
                        sixteenthAmount = sixteenthAmount * sixteenthAmount * (3.0F - 2.0F * sixteenthAmount);
                        sixteenthAmount *= fourteenthAmount;
                        if (!(sixteenthAmount <= 0.015F)) {
                           float seventeenthAmount = GLASS_STREAK_SAMPLES[firstIndex][2];
                           float eighteenthAmount = computedAmount + 2.0F + GLASS_STREAK_SAMPLES[firstIndex][0] * Math.max(1.0F, fourthAmount - seventeenthAmount - 4.0F);
                           float nineteenthAmount = thirdAmount + GLASS_STREAK_SAMPLES[firstIndex][1];
                           float twentiethAmount = thirdAmount + fifthAmount - 1.0F;
                           if (!(nineteenthAmount >= twentiethAmount)) {
                              if (nineteenthAmount + seventeenthAmount > twentiethAmount) {
                                 float highlightBlend = Math.max(0.0F, Math.min(1.0F, (twentiethAmount - nineteenthAmount) / Math.max(1.0F, seventeenthAmount)));
                                 highlightBlend = highlightBlend * highlightBlend * (3.0F - 2.0F * highlightBlend);
                                 sixteenthAmount *= highlightBlend;
                                 if (sixteenthAmount <= 0.015F) {
                                    continue;
                                 }
                              }

                              int computedColor2 = Math.max(0, Math.min(255, (int)(58.0F * sixteenthAmount * alpha)));
                              if (computedColor2 > 0) {
                                 int secondIndex = TextRenderHelper.blendColors(firstColor, computedColor2);
                                 drawUniformRoundedOutline(matrices, eighteenthAmount, nineteenthAmount, seventeenthAmount, seventeenthAmount, 0.0F, 0.55F, secondIndex, secondIndex, secondIndex, secondIndex);
                              }
                           }
                        }
                     }
                  }
               } finally {
                  fun.shpak.util.render.ScissorStack.disable();
                  fun.shpak.util.render.ScissorStack.pop();
               }
            }
         }
      }
   }

   public static void drawGradientPanel(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index, int inputIndex, int firstIndex) {
      drawRoundedRect(matrices, amount - 0.5F, inputAmount - 0.5F, firstAmount + 1.0F, secondAmount + 1.0F, fourthAmount, index);
      drawVerticalGradientRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, inputIndex, firstIndex);
   }

   public static void drawTintedPanel(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int color) {
      drawGradientPanel(
         matrices,
         amount,
         inputAmount,
         firstAmount,
         secondAmount,
         thirdAmount,
         fourthAmount,
         TextRenderHelper.blendQuadColors(50, 50, 50, 255),
         TextRenderHelper.applyAlpha(color, 0.15F),
         TextRenderHelper.applyAlpha(color, 0.05F)
      );
   }

   public static void drawRoundedRectWithCorners(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount, int index) {
      drawSmoothedRoundedRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, 1.0F, index);
   }

   public static void drawSmoothedRoundedRect(
      MatrixStack matrices, float x, float y, float width, float inputY, float inputWidth, float amount, float inputAmount, float firstAmount, float secondAmount, int index
   ) {
      if (!(width <= 0.0F) && !(inputY <= 0.0F)) {
         if (inputWidth <= 0.001F && amount <= 0.001F && inputAmount <= 0.001F && firstAmount <= 0.001F) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
            BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            float[] floatValues = normalizedRgba(index);
            float computedAmount = floatValues[0];
            float thirdAmount = floatValues[1];
            float fourthAmount = floatValues[2];
            float fifthAmount = floatValues[3];
            renderQuad(instance, positionMatrix, x, y, width, inputY, computedAmount, thirdAmount, fourthAmount, fifthAmount);
            BufferRenderer.drawWithGlobalProgram(instance.end());
            RenderSystem.disableBlend();
         } else {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.ROUNDED_RECT_KEY);
            Matrix4f computedPositionMatrix = matrices.peek().getPositionMatrix();
            applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, secondAmount);
            BufferBuilder computedInstance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            float[] computedFloatValues = normalizedRgba(index);
            float sixthAmount = computedFloatValues[0];
            float seventhAmount = computedFloatValues[1];
            float eighthAmount = computedFloatValues[2];
            float ninthAmount = computedFloatValues[3];
            renderQuad(computedInstance, computedPositionMatrix, x, y, width, inputY, sixthAmount, seventhAmount, eighthAmount, ninthAmount);
            RenderSystem.setShader(ShapeShaderKeys.ROUNDED_RECT_KEY);
            BufferRenderer.drawWithGlobalProgram(computedInstance.end());
            RenderSystem.disableBlend();
         }
      }
   }

   public static void drawRoundedRectCorners(
      MatrixStack matrixStack, float x, float y, float width, float inputY, float inputWidth, float amount, float inputAmount, float firstAmount, float secondAmount, int color
   ) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      ShaderProgram shaderProgram = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.HUE_RECT_KEY);
      Matrix4f matrix4f = matrixStack.peek().getPositionMatrix();
      applyShaderParameters(shaderProgram, width, inputY, inputWidth, amount, inputAmount, firstAmount, secondAmount);
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
      int color2 = color >> 24 & 0xFF;
      if (color2 == 0) {
         color2 = 255;
      }

      float computedAmount = color2 / 255.0F;
      bufferBuilder.vertex(matrix4f, x, y, 0.0F).color(1.0F, 1.0F, 1.0F, computedAmount);
      bufferBuilder.vertex(matrix4f, x, y + inputY, 0.0F).color(1.0F, 1.0F, 1.0F, computedAmount);
      bufferBuilder.vertex(matrix4f, x + width, y + inputY, 0.0F).color(1.0F, 1.0F, 1.0F, computedAmount);
      bufferBuilder.vertex(matrix4f, x + width, y, 0.0F).color(1.0F, 1.0F, 1.0F, computedAmount);
      RenderSystem.setShader(ShapeShaderKeys.HUE_RECT_KEY);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
      RenderSystem.disableBlend();
   }

   public static void drawFilledCircle(MatrixStack matrices, float amount, float inputAmount, float firstAmount, int index) {
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      drawRoundedRect(matrices, amount - firstAmount / 2.0F, inputAmount - firstAmount / 2.0F, firstAmount, firstAmount, firstAmount / 2.0F - 0.5F, index);
   }

   public static void drawCircleArc(MatrixStack matrices, float x, float y, float width, float amount, float inputAmount, float firstAmount, int index) {
      if (!(width <= 0.0F) && !(amount <= 0.0F)) {
         float computedAmount = width / 2.0F;
         float angleRadians = (float)Math.toRadians(inputAmount);
         float computedAngleRadians = (float)Math.toRadians(firstAmount);
         float secondAmount = (float) (Math.PI * 2);
         if (angleRadians < 0.0F) {
            angleRadians += secondAmount;
         }

         if (computedAngleRadians < 0.0F) {
            computedAngleRadians += secondAmount;
         }

         while (computedAngleRadians < angleRadians) {
            computedAngleRadians += secondAmount;
         }

         if (computedAngleRadians - angleRadians <= 1.0E-4F) {
            computedAngleRadians = angleRadians + secondAmount;
         }

         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.RING_ARC_KEY);
         GlUniform uniform = shaderLoader.getUniform("Size");
         GlUniform computedUniform = shaderLoader.getUniform("Radius");
         GlUniform firstUniform = shaderLoader.getUniform("Thickness");
         GlUniform secondUniform = shaderLoader.getUniform("StartAngle");
         GlUniform thirdUniform = shaderLoader.getUniform("EndAngle");
         GlUniform fourthUniform = shaderLoader.getUniform("Smoothness");
         GlUniform fifthUniform = shaderLoader.getUniform("ColorModulator");
         if (uniform != null) {
            uniform.set(width, width);
         }

         if (computedUniform != null) {
            computedUniform.set(computedAmount);
         }

         if (firstUniform != null) {
            firstUniform.set(amount);
         }

         if (secondUniform != null) {
            secondUniform.set(angleRadians);
         }

         if (thirdUniform != null) {
            thirdUniform.set(computedAngleRadians);
         }

         if (fourthUniform != null) {
            fourthUniform.set(Math.min(1.0F, amount * 0.5F));
         }

         if (fifthUniform != null) {
            fifthUniform.set(1.0F, 1.0F, 1.0F, 1.0F);
         }

         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
         float[] floatValues = normalizedRgba(index);
         float thirdAmount = floatValues[0];
         float fourthAmount = floatValues[1];
         float fifthAmount = floatValues[2];
         float sixthAmount = floatValues[3];
         renderQuad(instance, positionMatrix, x, y, width, width, thirdAmount, fourthAmount, fifthAmount, sixthAmount);
         RenderSystem.setShader(ShapeShaderKeys.RING_ARC_KEY);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.disableBlend();
      }
   }

   public static void drawCornerGradientRect(
      MatrixStack matrices,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex
   ) {
      drawSmoothedCornerGradientRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, 1.0F, index, inputIndex, firstIndex, secondIndex);
   }

   public static void drawSmoothedCornerGradientRect(
      MatrixStack matrices,
      float x,
      float y,
      float width,
      float inputY,
      float inputWidth,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex
   ) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.GRADIENT_RECT_KEY);
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      GlUniform uniform = shaderLoader.getUniform("TopLeftColor");
      GlUniform computedUniform = shaderLoader.getUniform("BottomLeftColor");
      GlUniform firstUniform = shaderLoader.getUniform("TopRightColor");
      GlUniform secondUniform = shaderLoader.getUniform("BottomRightColor");
      applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, secondAmount);
      setColorUniform(uniform, index);
      setColorUniform(computedUniform, firstIndex);
      setColorUniform(firstUniform, inputIndex);
      setColorUniform(secondUniform, secondIndex);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      renderTexturedQuad(instance, positionMatrix, x, y, width, inputY, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShader(ShapeShaderKeys.GRADIENT_RECT_KEY);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.disableBlend();
   }

   public static void drawVerticalGradientRect(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index, int inputIndex) {
      drawCornerGradientRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index, index, inputIndex, inputIndex);
   }

   public static void drawDirectionalGradientRect(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index, int inputIndex, boolean enabled) {
      if (enabled) {
         drawCornerGradientRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index, inputIndex, index, inputIndex);
      } else {
         drawCornerGradientRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index, index, inputIndex, inputIndex);
      }
   }

   public static void drawUniformRoundedOutline(
      MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index, int inputIndex, int firstIndex, int secondIndex
   ) {
      drawCornerRoundedOutline(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, fourthAmount, index, inputIndex, firstIndex, secondIndex);
   }

   public static void drawCornerRoundedOutline(
      MatrixStack matrices,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex
   ) {
      drawSmoothedCornerRoundedOutline(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, 1.0F, index, inputIndex, firstIndex, secondIndex);
   }

   public static void drawSmoothedCornerRoundedOutline(
      MatrixStack matrices,
      float x,
      float y,
      float width,
      float inputY,
      float inputWidth,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex
   ) {
      if (!(secondAmount <= 0.0F)) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.ROUNDED_RECT_OUTLINE_KEY);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         GlUniform uniform = shaderLoader.getUniform("Outline");
         GlUniform computedUniform = shaderLoader.getUniform("TopLeftColor");
         GlUniform firstUniform = shaderLoader.getUniform("BottomLeftColor");
         GlUniform secondUniform = shaderLoader.getUniform("TopRightColor");
         GlUniform thirdUniform = shaderLoader.getUniform("BottomRightColor");
         applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, thirdAmount);
         if (uniform != null) {
            uniform.set(secondAmount);
         }

         setColorUniform(computedUniform, index);
         setColorUniform(firstUniform, firstIndex);
         setColorUniform(secondUniform, inputIndex);
         setColorUniform(thirdUniform, secondIndex);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
         renderQuad(instance, positionMatrix, x, y, width, inputY, 1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.setShader(ShapeShaderKeys.ROUNDED_RECT_OUTLINE_KEY);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.disableBlend();
      }
   }

   public static void drawRoundedOutlineWedge(
      MatrixStack matrices,
      float x,
      float y,
      float width,
      float inputY,
      float inputWidth,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      int index
   ) {
      if (!(secondAmount <= 0.0F)) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.ROUNDED_RECT_OUTLINE_WEDGE_KEY);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         GlUniform uniform = shaderLoader.getUniform("Outline");
         GlUniform computedUniform = shaderLoader.getUniform("StartAngle");
         GlUniform firstUniform = shaderLoader.getUniform("EndAngle");
         GlUniform secondUniform = shaderLoader.getUniform("TopLeftColor");
         GlUniform thirdUniform = shaderLoader.getUniform("BottomLeftColor");
         GlUniform fourthUniform = shaderLoader.getUniform("TopRightColor");
         GlUniform fifthUniform = shaderLoader.getUniform("BottomRightColor");
         float angleRadians = (float)Math.toRadians(thirdAmount);
         float computedAngleRadians = (float)Math.toRadians(fourthAmount);
         float computedAmount = (float) (Math.PI * 2);
         if (angleRadians < 0.0F) {
            angleRadians += computedAmount;
         }

         if (computedAngleRadians < 0.0F) {
            computedAngleRadians += computedAmount;
         }

         while (computedAngleRadians < angleRadians) {
            computedAngleRadians += computedAmount;
         }

         if (computedAngleRadians - angleRadians <= 1.0E-4F) {
            computedAngleRadians = angleRadians + computedAmount;
         }

         applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, 1.0F);
         if (uniform != null) {
            uniform.set(secondAmount);
         }

         if (computedUniform != null) {
            computedUniform.set(angleRadians);
         }

         if (firstUniform != null) {
            firstUniform.set(computedAngleRadians);
         }

         setColorUniform(secondUniform, index);
         setColorUniform(thirdUniform, index);
         setColorUniform(fourthUniform, index);
         setColorUniform(fifthUniform, index);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
         renderQuad(instance, positionMatrix, x, y, width, inputY, 1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.setShader(ShapeShaderKeys.ROUNDED_RECT_OUTLINE_WEDGE_KEY);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.disableBlend();
      }
   }

   public static void drawBlurredRoundedRectWithCorners(MatrixStack matrices, float x, float y, float width, float inputY, float inputWidth, float amount, float inputAmount, float firstAmount, int index) {
      if (SaturationShader.getOutputFramebuffer() != null) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.TEXTURE_RECT_KEY);
         applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, 0.5F);
         RenderSystem.setShaderTexture(0, SaturationShader.getSaturationShaderId());
         RenderSystem.setShader(ShapeShaderKeys.TEXTURE_RECT_KEY);
         int scaledWidth = IMinecraft.mc.getWindow().getScaledWidth();
         int scaledHeight = IMinecraft.mc.getWindow().getScaledHeight();
         float computedAmount = x / scaledWidth;
         float secondAmount = (scaledHeight - y) / scaledHeight;
         float thirdAmount = (x + width) / scaledWidth;
         float fourthAmount = (scaledHeight - y - inputY) / scaledHeight;
         float[] floatValues = normalizedRgba(index);
         float fifthAmount = floatValues[0];
         float sixthAmount = floatValues[1];
         float seventhAmount = floatValues[2];
         float eighthAmount = floatValues[3];
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
         renderTexturedQuad(instance, positionMatrix, x, y, width, inputY, computedAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, eighthAmount);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.setShaderTexture(0, 0);
         RenderSystem.disableBlend();
      }
   }

   public static void drawBlurredRoundedRect(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index) {
      drawBlurredRoundedRectWithCorners(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index);
   }

   public static void renderColoredCallback(float bloomScale, float bloomRadius, int index, fun.shpak.util.system.RenderCallback renderCallback, MatrixStack matrixStack) {
      int alpha = index >> 24 & 0xFF;
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      if (alpha == 0) {
         alpha = 255;
      }

      fun.shpak.render.BloomRenderer.getInstance().render(bloomScale, bloomRadius, new Color(computedIndex, firstIndex, secondIndex, alpha));
      renderCallback.render();
      fun.shpak.render.BloomRenderer.getInstance().renderBloomPasses(matrixStack, renderCallback);
   }

   public static void drawBlurredRoundedRectAtStrength(
      MatrixStack matrices, float x, float y, float width, float inputY, float inputWidth, float amount, float inputAmount, float firstAmount, float speed, int index
   ) {
      SaturationShader.getInstance().markEnabled();
      if (SaturationShader.getOutputFramebuffer() != null) {
         SaturationShader.getInstance().setValue(speed);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.TEXTURE_RECT_KEY);
         applyShaderParameters(shaderLoader, width, inputY, inputWidth, amount, inputAmount, firstAmount, 0.5F);
         RenderSystem.setShaderTexture(0, SaturationShader.getSaturationShaderId());
         RenderSystem.setShader(ShapeShaderKeys.TEXTURE_RECT_KEY);
         int scaledWidth = IMinecraft.mc.getWindow().getScaledWidth();
         int scaledHeight = IMinecraft.mc.getWindow().getScaledHeight();
         float computedAmount = x / scaledWidth;
         float secondAmount = (scaledHeight - y) / scaledHeight;
         float thirdAmount = (x + width) / scaledWidth;
         float fourthAmount = (scaledHeight - y - inputY) / scaledHeight;
         float[] floatValues = normalizedRgba(index);
         float fifthAmount = floatValues[0];
         float sixthAmount = floatValues[1];
         float seventhAmount = floatValues[2];
         float eighthAmount = floatValues[3];
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
         renderTexturedQuad(instance, positionMatrix, x, y, width, inputY, computedAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, eighthAmount);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.setShaderTexture(0, 0);
         RenderSystem.disableBlend();
      }
   }

   public static void drawUniformBlurredRoundedRect(MatrixStack matrices, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float speed, int index) {
      drawBlurredRoundedRectAtStrength(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, speed, index);
   }

   public static void drawGradientBlurredRoundedRect(
      MatrixStack matrices,
      float amount,
      float inputAmount,
      float x,
      float y,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float width,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      float eighthAmount,
      float speed,
      float ninthAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex
   ) {
      SaturationShader.getInstance().markEnabled();
      if (SaturationShader.getOutputFramebuffer() != null) {
         SaturationShader.getInstance().setValue(speed);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         ShaderProgram shaderLoader = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.MATTE_RECT_KEY);
         GlUniform uniform = shaderLoader.getUniform("Mix");
         applyShaderParameters(shaderLoader, x, y, width, fifthAmount, sixthAmount, seventhAmount, eighthAmount);
         if (uniform != null) {
            uniform.set(Math.max(0.0F, Math.min(1.0F, ninthAmount)));
         }

         RenderSystem.setShaderTexture(0, SaturationShader.getSaturationShaderId());
         RenderSystem.setShader(ShapeShaderKeys.MATTE_RECT_KEY);
         int scaledWidth = IMinecraft.mc.getWindow().getScaledWidth();
         int scaledHeight = IMinecraft.mc.getWindow().getScaledHeight();
         float computedAmount = firstAmount / scaledWidth;
         float tenthAmount = (scaledHeight - secondAmount) / scaledHeight;
         float eleventhAmount = (firstAmount + thirdAmount) / scaledWidth;
         float twelfthAmount = (scaledHeight - secondAmount - fourthAmount) / scaledHeight;
         float[] floatValues = normalizedRgba(index);
         float[] computedFloatValues = normalizedRgba(inputIndex);
         float[] firstFloatValues = normalizedRgba(firstIndex);
         float[] secondFloatValues = normalizedRgba(secondIndex);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
         instance.vertex(positionMatrix, amount, inputAmount, 0.0F).texture(computedAmount, tenthAmount).color(floatValues[0], floatValues[1], floatValues[2], floatValues[3]);
         instance.vertex(positionMatrix, amount, inputAmount + y, 0.0F).texture(computedAmount, twelfthAmount).color(firstFloatValues[0], firstFloatValues[1], firstFloatValues[2], firstFloatValues[3]);
         instance.vertex(positionMatrix, amount + x, inputAmount + y, 0.0F).texture(eleventhAmount, twelfthAmount).color(secondFloatValues[0], secondFloatValues[1], secondFloatValues[2], secondFloatValues[3]);
         instance.vertex(positionMatrix, amount + x, inputAmount, 0.0F).texture(eleventhAmount, tenthAmount).color(computedFloatValues[0], computedFloatValues[1], computedFloatValues[2], computedFloatValues[3]);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.setShaderTexture(0, 0);
         RenderSystem.disableBlend();
      }
   }

   public static float[] normalizedRgba(int index) {
      int alpha = index >> 24 & 0xFF;
      if (alpha == 0) {
         alpha = 255;
      }

      return new float[]{(index >> 16 & 0xFF) / 255.0F, (index >> 8 & 0xFF) / 255.0F, (index & 0xFF) / 255.0F, alpha / 255.0F};
   }

   public static void setColorUniform(GlUniform uniform, int index) {
      if (uniform != null) {
         float[] floatValues = normalizedRgba(index);
         uniform.set(floatValues[0], floatValues[1], floatValues[2], floatValues[3]);
      }
   }

   public static void renderQuad(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, float x, float y, float width, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount
   ) {
      bufferBuilder.vertex(matrix4f, x, y, 0.0F).color(inputAmount, firstAmount, secondAmount, thirdAmount);
      bufferBuilder.vertex(matrix4f, x, y + amount, 0.0F).color(inputAmount, firstAmount, secondAmount, thirdAmount);
      bufferBuilder.vertex(matrix4f, x + width, y + amount, 0.0F).color(inputAmount, firstAmount, secondAmount, thirdAmount);
      bufferBuilder.vertex(matrix4f, x + width, y, 0.0F).color(inputAmount, firstAmount, secondAmount, thirdAmount);
   }

   public static void renderTexturedQuad(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      float x,
      float y,
      float width,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount
   ) {
      bufferBuilder.vertex(matrix4f, x, y, 0.0F).texture(inputAmount, firstAmount).color(fourthAmount, fifthAmount, sixthAmount, seventhAmount);
      bufferBuilder.vertex(matrix4f, x, y + amount, 0.0F).texture(inputAmount, thirdAmount).color(fourthAmount, fifthAmount, sixthAmount, seventhAmount);
      bufferBuilder.vertex(matrix4f, x + width, y + amount, 0.0F).texture(secondAmount, thirdAmount).color(fourthAmount, fifthAmount, sixthAmount, seventhAmount);
      bufferBuilder.vertex(matrix4f, x + width, y, 0.0F).texture(secondAmount, firstAmount).color(fourthAmount, fifthAmount, sixthAmount, seventhAmount);
   }

   public static void applyShaderParameters(ShaderProgram shaderProgram, float x, float y, float width, float amount, float inputAmount, float firstAmount, float secondAmount) {
      GlUniform UpdatePlayerAbilitiesC2SPacket = shaderProgram.getUniform("Size");
      GlUniform UpgradeData = shaderProgram.getUniform("Radius");
      GlUniform uniformLogic = shaderProgram.getUniform("Smoothness");
      GlUniform uniformBuiltinLogic = shaderProgram.getUniform("ColorModulator");
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(x, y);
      }

      if (UpgradeData != null) {
         UpgradeData.set(width, amount, inputAmount, firstAmount);
      }

      if (uniformLogic != null) {
         uniformLogic.set(secondAmount);
      }

      if (uniformBuiltinLogic != null) {
         uniformBuiltinLogic.set(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public static void drawClippedBlurredRoundedRect(
      MatrixStack matrices,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      float eighthAmount,
      float speed,
      float ninthAmount,
      int index
   ) {
      drawGradientBlurredRoundedRect(matrices, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, seventhAmount, seventhAmount, seventhAmount, eighthAmount, speed, ninthAmount, index, index, index, index);
   }

   @Generated
   public PrimitiveShapeRenderer() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
