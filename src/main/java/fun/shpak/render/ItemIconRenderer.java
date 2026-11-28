package fun.shpak.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.render.RenderStateSnapshot;
import fun.shpak.render.CachedItemTexture;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.system.ClientLogger;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.nio.ByteBuffer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

public final class ItemIconRenderer {
   public static final MinecraftClient client = MinecraftClient.getInstance();
   public static final float[] CLEAR_COLOR = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   public static final float[] CLEAR_DEPTH = new float[]{1.0F};
   public static final int[] savedViewport = new int[4];
   public static final int[] savedScissorBounds = new int[4];
   public static int itemFramebuffer;
   public static int itemColorTexture;
   public static int itemDepthBuffer;
   public static int framebufferWidth;
   public static int framebufferHeight;

   public static final Identifier WHITE_TEXTURE = Identifier.of("minecraft", "textures/misc/white.png");
   public static final Int2ObjectMap<fun.shpak.render.CachedItemTexture> textureCache = new Int2ObjectOpenHashMap();
   public static long lastCacheCleanupNanos;

   public static boolean isBlockStack(ItemStack itemStack) {
      return itemStack.getItem() instanceof BlockItem;
   }

   public static boolean isEnchantedItem(ItemStack itemStack) {
      return itemStack.isOf(Items.POTION) || itemStack.isOf(Items.SPLASH_POTION) || itemStack.isOf(Items.LINGERING_POTION) || itemStack.isOf(Items.TIPPED_ARROW);
   }

   public static boolean isDamagedItem(ItemStack itemStack) {
      return itemStack.hasGlint();
   }

   public static boolean isBlockItem(ItemStack itemStack) {
      return isBlockStack(itemStack) || isEnchantedItem(itemStack) || isDamagedItem(itemStack);
   }

   public static void renderItemIcon(ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value) {
      drawCachedItem(Render2D.getSpeed(), itemStack, amount, inputAmount, firstAmount, value);
   }

   public static void drawTintedItem(ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value, int index) {
      drawItemTexture(Render2D.getSpeed(), itemStack, amount, inputAmount, firstAmount, value, index, false);
   }

   public static void drawItemWithContext(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value) {
      drawCachedItem(drawContext, itemStack, amount, inputAmount, firstAmount, value);
   }

   public static void drawCachedItem(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value) {
      drawItemTexture(drawContext, itemStack, amount, inputAmount, firstAmount, value, -1, false);
   }

   public static void renderItemModel(ItemStack itemStack, float amount, float speed, float dist, float value) {
      renderItemIcon(itemStack, amount - 8.0F * dist, speed - 8.0F * dist, dist, value);
   }

   public static void render(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value) {
      drawCachedItem(drawContext, itemStack, amount - 8.0F * firstAmount, inputAmount - 8.0F * firstAmount, firstAmount, value);
   }

   public static void drawCenteredItemWithContext(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value) {
      drawItemTexture(drawContext, itemStack, amount - 8.0F * firstAmount, inputAmount - 8.0F * firstAmount, firstAmount, value, -1, true);
   }

   public static void drawItemTexture(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float value, int index, boolean enabled) {
      if (!itemStack.isEmpty() && !(value <= 0.01F)) {
         float computedAmount = amount;
         float secondAmount = inputAmount;
         float thirdAmount = firstAmount;
         amount = Render2D.scaleX(amount);
         inputAmount = Render2D.scaleY(inputAmount);
         firstAmount = Render2D.scale(firstAmount);
         int computedIndex = getOrRenderItemTexture(drawContext, itemStack, calculateTextureSize(firstAmount));
         if (computedIndex != 0) {
            float fourthAmount = 24.0F * firstAmount;
            int alpha = index & 16777215 | Math.round((index >>> 24) * Math.clamp(value, 0.0F, 1.0F)) << 24;
            ByteBuffer computedValue = Render2D.acquireByteBuffer(144);
            computedValue.putFloat(client.getWindow().getFramebufferWidth() / 2.0F)
               .putFloat(client.getWindow().getFramebufferHeight() / 2.0F)
               .putFloat(1.0F)
               .putFloat(2.0F);
            computedValue.putFloat(amount - 4.0F * firstAmount).putFloat(inputAmount - 4.0F * firstAmount).putFloat(fourthAmount).putFloat(fourthAmount);
            computedValue.putFloat(0.0F).putFloat(1.0F).putFloat(1.0F).putFloat(0.0F);

            for (int firstIndex = 0; firstIndex < 8; firstIndex++) {
               computedValue.putFloat(0.0F);
            }

            for (int secondIndex = 0; secondIndex < 4; secondIndex++) {
               ShaderRegistry.render(computedValue, alpha);
            }

            computedValue.flip();
            Render2D.addRenderTask(2, () -> ShaderRegistry.uploadBufferData("item", "TextureData", computedValue, computedIndex, true, 6));
            if (enabled) {
               drawDurabilityBarWithContext(drawContext, itemStack, computedAmount, secondAmount, thirdAmount, value);
            }
         }
      }
   }

   public static void drawDurabilityBar(ItemStack itemStack, float amount, float inputAmount, float firstAmount, float secondAmount) {
      drawDurabilityBarWithContext(Render2D.getSpeed(), itemStack, amount, inputAmount, firstAmount, secondAmount);
   }

   public static void drawDurabilityBarWithContext(DrawContext drawContext, ItemStack itemStack, float amount, float inputAmount, float firstAmount, float alpha) {
      if (!itemStack.isEmpty() && !(alpha <= 0.01F)) {
         float computedAmount = 16.0F * firstAmount;
         if (itemStack.isItemBarVisible()) {
            float secondAmount = Math.max(2.0F * firstAmount, 1.0F);
            float thirdAmount = amount + 2.0F * firstAmount;
            float fourthAmount = computedAmount - 4.0F * firstAmount;
            float fifthAmount = inputAmount + computedAmount - secondAmount;
            float sixthAmount = secondAmount / 2.0F;
            Render2D.drawTexturedRectDetailed(
               WHITE_TEXTURE, thirdAmount, fifthAmount, fourthAmount, secondAmount, 0.0F, 0.0F, 1.0F, 1.0F, NumberFormatUtil.rgbaFloat(0, 0, 0, 0.8F * alpha), 1.0F, sixthAmount
            );
            float seventhAmount = fourthAmount * itemStack.getItemBarStep() / 13.0F;
            if (seventhAmount > 0.35F) {
               int color = itemStack.getItemBarColor();
               Render2D.drawTexturedRectDetailed(
                  WHITE_TEXTURE,
                  thirdAmount,
                  fifthAmount,
                  seventhAmount,
                  secondAmount,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(color), NumberFormatUtil.getGreen(color), NumberFormatUtil.getBlue(color), alpha),
                  1.0F,
                  sixthAmount
               );
            }
         }

         int computedCount = itemStack.getCount();
         if (computedCount > 1) {
            String text = String.valueOf(computedCount);
            TextRenderer textRenderer = client.textRenderer;
            int width = textRenderer.getWidth(text);
            int index = Math.clamp(Math.round(alpha * 255.0F), 0, 255);
            int computedIndex = index << 24 | 16777215;
            float eighthAmount = Math.max(firstAmount, 0.625F);
            float ninthAmount = Render2D.scaleX(amount + 16.0F * firstAmount - width * eighthAmount);
            float tenthAmount = Render2D.scaleY(inputAmount + 16.0F * firstAmount - 7.0F * eighthAmount);
            eighthAmount = Render2D.scale(eighthAmount);
            Render2D.setupRender();
            MatrixStack matrices = drawContext.getMatrices();
            matrices.push();
            float window = 2.0F / (float)client.getWindow().getScaleFactor();
            matrices.scale(window, window, 1.0F);
            matrices.translate(ninthAmount, tenthAmount, 200.0F);
            matrices.scale(eighthAmount, eighthAmount, 1.0F);
            drawContext.drawText(textRenderer, text, 0, 0, computedIndex, true);
            matrices.pop();
         }
      }
   }

   public static int calculateTextureSize(float amount) {
      int count = Math.max(1, Math.round(48.0F * amount));
      return Math.clamp(Integer.highestOneBit(Math.max(1, count - 1)) << 1, 16, 128);
   }

   public static int getOrRenderItemTexture(DrawContext drawContext, ItemStack itemStack, int height) {
      int index = ItemStack.hashCode(itemStack) * 31 + height;
      long lastUpdateMillis = System.nanoTime();
      fun.shpak.render.CachedItemTexture cachedItemTexture = (fun.shpak.render.CachedItemTexture)textureCache.get(index);
      if (cachedItemTexture != null && cachedItemTexture.textureId != 0 && ItemStack.areItemsAndComponentsEqual(cachedItemTexture.itemStack, itemStack)) {
         cachedItemTexture.lastAccessNanos = lastUpdateMillis;
         int computedIndex = itemStack.contains(DataComponentTypes.PROFILE) && lastUpdateMillis - cachedItemTexture.lastRenderNanos > 500000000L ? 1 : 0;
         if (computedIndex == 0) {
            return cachedItemTexture.textureId;
         }
      }

      if (cachedItemTexture == null) {
         cachedItemTexture = new fun.shpak.render.CachedItemTexture();
         textureCache.put(index, cachedItemTexture);
      }

      cachedItemTexture.itemStack = itemStack.copyWithCount(1);
      cachedItemTexture.lastAccessNanos = lastUpdateMillis;
      cachedItemTexture.lastRenderNanos = lastUpdateMillis;
      if (cachedItemTexture.textureId == 0) {
         cachedItemTexture.textureId = createItemTexture(height);
      }

      renderItemToFramebuffer(drawContext, cachedItemTexture.itemStack, cachedItemTexture.textureId, height);
      evictExpiredTextures(lastUpdateMillis);
      return cachedItemTexture.textureId;
   }

   public static int createItemTexture(int count) {
      int count2 = GL11.glGetInteger(32873);
      int count3 = GL11.glGenTextures();
      GL11.glBindTexture(3553, count3);
      GL11.glTexImage2D(3553, 0, 32856, count, count, 0, 6408, 5121, (ByteBuffer)null);
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      GL11.glTexParameteri(3553, 10242, 33071);
      GL11.glTexParameteri(3553, 10243, 33071);
      GL11.glBindTexture(3553, count2);
      return count3;
   }

   public static void renderItemToFramebuffer(DrawContext drawContext, ItemStack itemStack, int index, int height) {
      Render2D.setupRender();
      int computedIndex = GL11.glGetInteger(36006);
      int firstIndex = GL11.glGetInteger(36010);
      GL11.glGetIntegerv(2978, savedViewport);
      GL11.glGetIntegerv(3088, savedScissorBounds);
      boolean enabled = GL11.glIsEnabled(3089);
      ensureItemFramebuffer();
      GL30.glBindFramebuffer(36160, itemFramebuffer);
      GL11.glViewport(0, 0, framebufferWidth, framebufferHeight);
      GL11.glEnable(3089);
      GL11.glScissor(0, framebufferHeight - height, height, height);
      boolean computedEnabled = GL11.glGetBoolean(2930);
      GL11.glDepthMask(true);
      GL30.glClearBufferfv(6144, 0, CLEAR_COLOR);
      GL30.glClearBufferfv(6145, 0, CLEAR_DEPTH);
      GL11.glDepthMask(computedEnabled);
      GL11.glDisable(3089);
      MatrixStack matrices = drawContext.getMatrices();
      matrices.push();
      float[] shaderColor = (float[])RenderSystem.getShaderColor().clone();

      try {
         float window = 2.0F / (float)client.getWindow().getScaleFactor();
         matrices.scale(window, window, 1.0F);
         float amount = height / 48.0F;
         matrices.scale(amount, amount, 1.0F);
         matrices.translate(4.0F, 4.0F, 0.0F);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         drawContext.drawItem(itemStack, 0, 0);
         drawContext.draw();
         GL30.glBindFramebuffer(36008, itemFramebuffer);
         GL11.glReadBuffer(36064);
         int secondIndex = GL11.glGetInteger(34016);
         GL13.glActiveTexture(33984);
         int thirdIndex = GL11.glGetInteger(32873);
         GL11.glBindTexture(3553, index);
         GL11.glGetError();
         GL11.glCopyTexSubImage2D(3553, 0, 0, 0, 0, framebufferHeight - height, height, height);
         int fourthIndex = GL11.glGetError();
         if (fourthIndex != 0) {
            ClientLogger.logException("itemIconCopy", "Иконка предмета не скопирована, glCopyTexSubImage2D вернул 0x" + Integer.toHexString(fourthIndex), null);
         }

         GL11.glBindTexture(3553, thirdIndex);
         GL13.glActiveTexture(secondIndex);
      } finally {
         matrices.pop();
         RenderSystem.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
         GL30.glBindFramebuffer(36009, computedIndex);
         GL30.glBindFramebuffer(36008, firstIndex);
         GL11.glViewport(savedViewport[0], savedViewport[1], savedViewport[2], savedViewport[3]);
         GL11.glScissor(savedScissorBounds[0], savedScissorBounds[1], savedScissorBounds[2], savedScissorBounds[3]);
         if (enabled) {
            GL11.glEnable(3089);
         } else {
            GL11.glDisable(3089);
         }
      }
   }

   public static void evictExpiredTextures(long timestamp) {
      if (textureCache.size() > 256 || timestamp - lastCacheCleanupNanos >= 20000000000L) {
         lastCacheCleanupNanos = timestamp;
         ObjectIterator iterator = textureCache.values().iterator();

         while (iterator.hasNext()) {
            fun.shpak.render.CachedItemTexture cachedItemTexture = (fun.shpak.render.CachedItemTexture)iterator.next();
            if (timestamp - cachedItemTexture.lastAccessNanos >= 20000000000L) {
               if (cachedItemTexture.textureId != 0) {
                  GL11.glDeleteTextures(cachedItemTexture.textureId);
               }

               iterator.remove();
            }
         }
      }
   }

   public static void ensureItemFramebuffer() {
      int window = client.getWindow().getFramebufferWidth();
      int computedWindow = client.getWindow().getFramebufferHeight();
      if (itemFramebuffer == 0 || framebufferWidth != window || framebufferHeight != computedWindow) {
         int index = GL11.glGetInteger(36006);
         int computedIndex = GL11.glGetInteger(36007);

         try (fun.shpak.render.RenderStateSnapshot renderStateSnapshot = new fun.shpak.render.RenderStateSnapshot()) {
            deleteItemFramebuffer();
            framebufferWidth = window;
            framebufferHeight = computedWindow;
            itemColorTexture = GL11.glGenTextures();
            GL11.glBindTexture(3553, itemColorTexture);
            GL11.glTexImage2D(3553, 0, 32856, window, computedWindow, 0, 6408, 5121, (ByteBuffer)null);
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glTexParameteri(3553, 10242, 33071);
            GL11.glTexParameteri(3553, 10243, 33071);
            itemDepthBuffer = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(36161, itemDepthBuffer);
            GL30.glRenderbufferStorage(36161, 33190, window, computedWindow);
            itemFramebuffer = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(36160, itemFramebuffer);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, itemColorTexture, 0);
            GL30.glFramebufferRenderbuffer(36160, 36096, 36161, itemDepthBuffer);
            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
               throw new IllegalStateException("Sadnes item framebuffer incomplete");
            }
         } finally {
            GL30.glBindFramebuffer(36160, index);
            GL30.glBindRenderbuffer(36161, computedIndex);
         }
      }
   }

   public static void deleteItemFramebuffer() {
      if (itemColorTexture != 0) {
         GL11.glDeleteTextures(itemColorTexture);
      }

      if (itemDepthBuffer != 0) {
         GL30.glDeleteRenderbuffers(itemDepthBuffer);
      }

      if (itemFramebuffer != 0) {
         GL30.glDeleteFramebuffers(itemFramebuffer);
      }

      itemFramebuffer = 0;
      itemDepthBuffer = 0;
      itemColorTexture = 0;
   }

   public static void clearTextureCache() {
      ObjectIterator iterator = textureCache.values().iterator();

      while (iterator.hasNext()) {
         fun.shpak.render.CachedItemTexture cachedItemTexture = (fun.shpak.render.CachedItemTexture)iterator.next();
         if (cachedItemTexture.textureId != 0) {
            GL11.glDeleteTextures(cachedItemTexture.textureId);
         }
      }

      textureCache.clear();
      deleteItemFramebuffer();
   }

   static {
      ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         public Identifier getFabricId() {
            return Identifier.of("shpak", "item_icons");
         }

         public void reload(ResourceManager resourceManager) {
            RenderSystem.recordRenderCall(ItemIconRenderer::clearTextureCache);
         }
      });
   }
}
