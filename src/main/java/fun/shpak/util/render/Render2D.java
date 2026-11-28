package fun.shpak.util.render;

import fun.shpak.render.KawaseBlurRenderer.FontRenderEntry;
import fun.shpak.util.render.Render2D.RenderTask;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.render.KawaseBlurRenderer;
import fun.shpak.render.ShaderRegistry;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;

public final class Render2D {
   public static final RectRenderer RECT_RENDERER = new RectRenderer();
   public static final OutlineRenderer outlineRenderer = new OutlineRenderer();
   public static final KawaseBlurRenderer OVERLAY_BLUR = new KawaseBlurRenderer();
   public static final KawaseBlurRenderer BACKGROUND_BLUR = new KawaseBlurRenderer();
   public static final KawaseBlurRenderer WORLD_BLUR = new KawaseBlurRenderer();
   public static KawaseBlurRenderer activeBlur = OVERLAY_BLUR;
   public static boolean worldFrameReady;
   public static final ArrayList<RenderTask> renderTasks = new ArrayList<>();
   public static final ArrayList<FontRenderEntry> fontRenderEntries = new ArrayList<>();
   public static final ArrayList<ByteBuffer> byteBuffers = new ArrayList<>();
   public static final HashMap<Integer, ArrayDeque<ByteBuffer>> BUFFER_POOL = new HashMap<>();
   public static FontManager fontManager;
   public static DrawContext drawContext;
   public static boolean drawing;
   public static boolean scissorActive;
   public static float scaleOriginX;
   public static float scaleOriginY;
   public static float renderScale = 1.0F;

   public static void drawRect(float x, float y, float width, float height, int color, float radius) {
      drawRoundedRectWithCorners(x, y, width, height, color, radius, radius, radius, radius);
   }

   public static boolean isFrameActive() {
      return drawContext != null;
   }

   public static void endRender() {
      try {
         setupRender();
      } finally {
         drawContext = null;
         renderTasks.clear();
         scissorActive = false;
         activeBlur = OVERLAY_BLUR;
      }
   }

   public static void beginFrame(DrawContext inputDrawContext) {
      if (drawContext != null) {
         throw new IllegalStateException("Nested Sadnes drawing");
      }

      drawContext = inputDrawContext;

      try {
         drawContext.draw();
         OVERLAY_BLUR.captureMainFramebuffer();
         activeBlur = OVERLAY_BLUR;
      } catch (RuntimeException exception) {
         drawContext = null;
         throw exception;
      }
   }

   public static void drawQuad(float x, float y, float width, float height, int color) {
      drawRect(x, y, width, height, color, 0.0F);
   }

   public static void setupRender() {
      if (!drawing) {
         if (drawContext != null) {
            drawContext.draw();
         }

         drawing = true;

         try {
            if (fontManager != null) {
               fontManager.flush();
            }

            renderTasks.sort(Comparator.comparingInt(RenderTask::layer));

            for (RenderTask renderTask : renderTasks) {
               renderTask.render.run();
            }
         } finally {
            renderTasks.clear();
            fontRenderEntries.clear();

            for (ByteBuffer byteBuffer : byteBuffers) {
               BUFFER_POOL.computeIfAbsent(byteBuffer.capacity(), integer -> new ArrayDeque<>()).add(byteBuffer);
            }

            byteBuffers.clear();
            drawing = false;
         }
      }
   }

   public static void drawTexturedRectDetailed(
      Identifier identifier, float sixthAmount, float speed, float dist, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int count, float fourthAmount, float fifthAmount
   ) {
      drawRoundedTexturedRect(identifier, sixthAmount, speed, dist, amount, inputAmount, firstAmount, secondAmount, thirdAmount, count, fourthAmount, fifthAmount, true);
   }

   public static void setRenderScale(float inputScaleOriginX, float speed, float dist) {
      scaleOriginX = inputScaleOriginX;
      scaleOriginY = speed;
      renderScale = dist;
   }

   public static void resetRenderScale() {
      renderScale = 1.0F;
   }

   public static void cleanupRenderState() {
      if (drawContext != null) {
         endRender();
      }

      if (fontManager != null) {
         fontManager.destroy();
         fontManager = null;
      }

      OVERLAY_BLUR.renderKawasePasses();
      WORLD_BLUR.renderKawasePasses();
      BACKGROUND_BLUR.renderKawasePasses();
      ItemIconRenderer.clearTextureCache();
      ShaderRegistry.deletePrograms();
      renderTasks.clear();
      fontRenderEntries.clear();
      byteBuffers.clear();
      BUFFER_POOL.clear();
   }

   public static void drawCircleGlowOffset(
      float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, int index, float sixthAmount, float seventhAmount, float eighthAmount, float ninthAmount
   ) {
      drawCircleGradientDetailed(amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fourthAmount, fourthAmount, fourthAmount, Math.max(2.0F, fifthAmount), index, sixthAmount, seventhAmount, eighthAmount, ninthAmount);
   }

   public static void drawCornerShadow(float amount, float inputAmount, float firstAmount, float secondAmount, int index, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount, float seventhAmount) {
      float computedAmount = scale(thirdAmount);
      RECT_RENDERER.renderShadow(
         scaleX(amount), scaleY(inputAmount), scale(firstAmount), scale(secondAmount), index, new float[]{computedAmount, computedAmount, computedAmount, computedAmount}, scale(fourthAmount), scale(fifthAmount), sixthAmount, seventhAmount
      );
   }

   public static float scaleX(float amount) {
      return scaleOriginX + (amount - scaleOriginX) * renderScale;
   }

   public static float scaleY(float amount) {
      return scaleOriginY + (amount - scaleOriginY) * renderScale;
   }

   public static float getRenderScale() {
      return renderScale;
   }

   public static void drawTexturedRectFiltered(
      Identifier identifier, float fifthAmount, float speed, float dist, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int count, float fourthAmount
   ) {
      drawRoundedTexturedRect(identifier, fifthAmount, speed, dist, amount, inputAmount, firstAmount, secondAmount, thirdAmount, count, 1.0F, fourthAmount, false);
   }

   public static void drawRoundedRectWithColors(float firstAmount, float speed, float dist, float amount, int[] colors, float inputAmount) {
      drawRoundedRectWithRadii(firstAmount, speed, dist, amount, colors, inputAmount, inputAmount, inputAmount, inputAmount);
   }

   public static void flushBatch() {
      setupRender();
      activeBlur.captureMainFramebuffer();
   }

   public static void drawCircleGlow(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, int index) {
      drawCircleGradientDetailed(amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fourthAmount, fourthAmount, fourthAmount, Math.max(2.0F, fifthAmount), index, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public static FontManager getFontManager() {
      if (fontManager == null) {
         fontManager = new FontManager();
      }

      return fontManager;
   }

   public static void drawGradientRoundedRect(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index) {
      drawCircleGradient(amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fourthAmount, fourthAmount, fourthAmount, index);
   }

   public static void flushDrawContext(DrawContext inputDrawContext) {
      inputDrawContext.draw();
      WORLD_BLUR.captureMainFramebuffer();
      worldFrameReady = true;
   }

   public static void beginOverlayFrame(DrawContext inputDrawContext) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (worldFrameReady && instance.world != null && !instance.options.hudHidden) {
         if (drawContext != null) {
            throw new IllegalStateException("Nested Sadnes drawing");
         }

         drawContext = inputDrawContext;

         try {
            drawContext.draw();
            activeBlur = WORLD_BLUR;
         } catch (RuntimeException exception) {
            drawContext = null;
            throw exception;
         }
      } else {
         beginFrame(inputDrawContext);
      }

      worldFrameReady = false;
      scissorActive = true;
   }

   public static void drawTexturedRect(Identifier identifier, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index) {
      drawTexturedRectDetailed(identifier, amount, inputAmount, firstAmount, secondAmount, 0.0F, 0.0F, 1.0F, 1.0F, index, thirdAmount, fourthAmount);
   }

   public static void drawRoundedTexturedRect(
      Identifier texture,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      int index,
      float seventhAmount,
      float eighthAmount,
      boolean enabled
   ) {
      MinecraftClient instance = MinecraftClient.getInstance();
      Window window = instance.getWindow();
      amount = scaleX(amount);
      inputAmount = scaleY(inputAmount);
      firstAmount = scale(firstAmount);
      secondAmount = scale(secondAmount);
      eighthAmount = scale(eighthAmount);
      ByteBuffer byteBuffer = acquireByteBuffer(144);
      byteBuffer.putFloat(window.getFramebufferWidth() / 2.0F).putFloat(window.getFramebufferHeight() / 2.0F).putFloat(seventhAmount).putFloat(2.0F);
      byteBuffer.putFloat(amount).putFloat(inputAmount).putFloat(firstAmount).putFloat(secondAmount).putFloat(thirdAmount).putFloat(fourthAmount).putFloat(fifthAmount).putFloat(sixthAmount);
      byteBuffer.putFloat(eighthAmount).putFloat(eighthAmount).putFloat(eighthAmount).putFloat(eighthAmount);
      byteBuffer.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);

      for (int computedIndex = 0; computedIndex < 4; computedIndex++) {
         ShaderRegistry.render(byteBuffer, index);
      }

      byteBuffer.flip();
      int textureManager = instance.getTextureManager().getTexture(texture).getGlId();
      addRenderTask(2, () -> ShaderRegistry.uploadBufferData("texture", "TextureData", byteBuffer, textureManager, enabled, 6));
   }

   public static void drawTextureSimple(Identifier identifier, float amount, float inputAmount, float firstAmount, float secondAmount, int index) {
      drawTexturedRectDetailed(identifier, amount, inputAmount, firstAmount, secondAmount, 0.0F, 0.0F, 1.0F, 1.0F, index, 1.0F, 0.0F);
   }

   public static boolean isScissorActive() {
      return scissorActive;
   }

   public static void beginScissorRender(DrawContext context, boolean enabled) {
      beginFrame(context);
      scissorActive = enabled;
   }

   public static void enqueueFontRenderEntry(ByteBuffer data, int texture, int index) {
      boolean empty = fontRenderEntries.isEmpty();
      fontRenderEntries.add(new FontRenderEntry(data, texture, index));
      if (empty) {
         addRenderTask(3, () -> BACKGROUND_BLUR.renderTextBloom(fontRenderEntries));
      }
   }

   public static DrawContext getSpeed() {
      if (drawContext == null) {
         throw new IllegalStateException("Sadnes Draw.begin is required");
      } else {
         return drawContext;
      }
   }

   public static void drawRoundedRectWithRadii(float amount, float inputAmount, float firstAmount, float secondAmount, int[] colors, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount) {
      RECT_RENDERER.drawRoundedRect(scaleX(amount), scaleY(inputAmount), scale(firstAmount), scale(secondAmount), colors, new float[]{scale(thirdAmount), scale(fourthAmount), scale(fifthAmount), scale(sixthAmount)});
   }

   public static ByteBuffer acquireByteBuffer(int count2) {
      int count3 = Integer.highestOneBit(Math.max(16, count2) - 1) << 1;
      ArrayDeque arrayDeque = BUFFER_POOL.computeIfAbsent(count3, integer -> new ArrayDeque<>());
      ByteBuffer byteBuffer = (ByteBuffer)arrayDeque.pollFirst();
      if (byteBuffer == null) {
         byteBuffer = ShaderRegistry.allocateByteBuffer(count3);
      }

      byteBuffer.clear();
      byteBuffer.limit(count2);
      byteBuffers.add(byteBuffer);
      return byteBuffer;
   }

   public static float scale(float amount) {
      return amount * renderScale;
   }

   public static void drawRoundedRectWithCorners(float amount, float inputAmount, float firstAmount, float secondAmount, int index, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount) {
      RECT_RENDERER.drawRoundedRect(
         scaleX(amount), scaleY(inputAmount), scale(firstAmount), scale(secondAmount), new int[]{index}, new float[]{scale(thirdAmount), scale(fourthAmount), scale(fifthAmount), scale(sixthAmount)}
      );
   }

   public static void addRenderTask(int count, Runnable runnable) {
      renderTasks.add(new RenderTask(count, runnable));
      if (drawContext == null && !drawing) {
         setupRender();
      }
   }

   public static boolean hasDrawContext() {
      return drawContext != null;
   }

   public static void drawRoundedRectAlpha(float thirdAmount, float speed, float dist, float amount, int count, float inputAmount, float firstAmount, float secondAmount) {
      drawCornerGlow(thirdAmount, speed, dist, amount, count, inputAmount, firstAmount, secondAmount, 1.0F);
   }

   public static void drawRoundedRectOutline(float x, float y, float width, float height, float radius, int color) {
      drawRoundedOutline(x, y, width, height, radius, color, 0.0F);
   }

   public static void drawCornerGlow(float amount, float inputAmount, float firstAmount, float secondAmount, int index, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount) {
      float computedAmount = scale(thirdAmount);
      RECT_RENDERER.renderGlowWithAlpha(
         scaleX(amount), scaleY(inputAmount), scale(firstAmount), scale(secondAmount), index, new float[]{computedAmount, computedAmount, computedAmount, computedAmount}, scale(fourthAmount), fifthAmount, sixthAmount
      );
   }

   public static void drawRoundedOutline(float secondAmount, float speed, float dist, float amount, float inputAmount, int count, float firstAmount) {
      drawCornerGradientOutline(secondAmount, speed, dist, amount, inputAmount, count, firstAmount, firstAmount, firstAmount, firstAmount);
   }

   public static void drawCornerGradientOutline(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index, float fourthAmount, float fifthAmount, float sixthAmount, float seventhAmount) {
      outlineRenderer.renderGradientOutline(
         scaleX(amount),
         scaleY(inputAmount),
         scale(firstAmount),
         scale(secondAmount),
         new int[]{index},
         new float[]{scale(thirdAmount)},
         new float[]{scale(fourthAmount), scale(fifthAmount), scale(sixthAmount), scale(seventhAmount)},
         1.0F
      );
   }

   public static void drawCircleGradientDetailed(
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      float blurOffset,
      int index,
      float eighthAmount,
      float ninthAmount,
      float tenthAmount,
      float eleventhAmount
   ) {
      if (!(thirdAmount <= 0.0F) && firstAmount != 0.0F && secondAmount != 0.0F) {
         amount = scaleX(amount);
         inputAmount = scaleY(inputAmount);
         firstAmount = scale(firstAmount);
         secondAmount = scale(secondAmount);
         fourthAmount = scale(fourthAmount);
         fifthAmount = scale(fifthAmount);
         sixthAmount = scale(sixthAmount);
         seventhAmount = scale(seventhAmount);
         Window instance = MinecraftClient.getInstance().getWindow();
         ByteBuffer byteBuffer = acquireByteBuffer(96);
         byteBuffer.putFloat(amount).putFloat(inputAmount).putFloat(firstAmount).putFloat(secondAmount);
         byteBuffer.putFloat((float)Math.ceil(instance.getFramebufferWidth() / 2.0))
            .putFloat((float)Math.ceil(instance.getFramebufferHeight() / 2.0))
            .putFloat(2.0F)
            .putFloat(thirdAmount);
         byteBuffer.putFloat(instance.getFramebufferWidth()).putFloat(instance.getFramebufferHeight()).putFloat(0.0F).putFloat(0.0F);
         byteBuffer.putFloat(fourthAmount).putFloat(fifthAmount).putFloat(sixthAmount).putFloat(seventhAmount);
         ShaderRegistry.render(byteBuffer, index);
         byteBuffer.putFloat(eighthAmount).putFloat(ninthAmount).putFloat(tenthAmount).putFloat(eleventhAmount).flip();
         KawaseBlurRenderer computedRenderPa4 = activeBlur;
         addRenderTask(-1, () -> ShaderRegistry.uploadBufferData("blur", "BlurData", byteBuffer, computedRenderPa4.getBlurredTexture(blurOffset), true, 6));
      }
   }

   public static void drawCircleGradient(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount, float seventhAmount, int index) {
      drawCircleGradientDetailed(amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, 2.0F, index, 0.0F, 0.0F, 0.0F, 0.0F);
   }

public record RenderTask(int layer, Runnable render) {
}

}
