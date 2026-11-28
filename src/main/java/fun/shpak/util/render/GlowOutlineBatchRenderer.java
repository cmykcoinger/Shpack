package fun.shpak.util.render;

import fun.shpak.render.ShaderRegistry;
import fun.shpak.util.system.GlowGradientTable;
import fun.shpak.util.system.MathPrecisionHelper;
import fun.shpak.util.render.HudPanelRenderer;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;

public final class GlowOutlineBatchRenderer {
   public static final Deque<float[]> scaleStack = new ArrayDeque<>();
   public static float outlineFeather;
   public static float featherOriginX;
   public static float featherOriginY;
   public static float outlineWidth = 1.0F;

   public static void drawSplitRoundedRect(float amount, float inputAmount, float firstAmount, float secondAmount, float maximum, int index, int inputIndex, float thirdAmount, float fourthAmount) {
      thirdAmount = Math.min(thirdAmount, secondAmount);
      thirdAmount = Math.max(thirdAmount, 0.0F);
      if (secondAmount <= thirdAmount) {
         drawRectInternal(amount, inputAmount, firstAmount, secondAmount, maximum, maximum, maximum, maximum, inputIndex, inputIndex, inputIndex, inputIndex, true);
      } else if (thirdAmount <= 0.0F) {
         drawRectInternal(amount, inputAmount, firstAmount, secondAmount, maximum, maximum, maximum, maximum, index, index, index, index, true);
      } else {
         float computedAmount = MathPrecisionHelper.clamp(maximum - fourthAmount * maximum * 3.0F, 0.0F, maximum);
         drawRectInternal(amount, inputAmount, firstAmount, thirdAmount, maximum, maximum, computedAmount, computedAmount, inputIndex, inputIndex, inputIndex, inputIndex, true);
         drawRectInternal(amount, inputAmount + thirdAmount - 1.0F, firstAmount, secondAmount - thirdAmount + 1.0F, computedAmount, computedAmount, maximum, maximum, index, index, index, index, true);
      }
   }

   public static void setOutlineAlpha(float alpha) {
      outlineWidth = MathPrecisionHelper.clamp(alpha, 0.0F, 1.0F);
   }

   public static void drawRoundedRect(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index) {
      drawRectInternal(amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index, index, index, index, false);
   }

   public static void flush() {
      Render2D.flushBatch();
   }

   public static void prepareRender() {
      Render2D.setupRender();
   }

   public static void drawRoundedOutline(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index, float fifthAmount) {
      fifthAmount *= outlineWidth;
      if (!(firstAmount <= 0.0F) && !(secondAmount <= 0.0F) && !(fifthAmount <= 0.0F)) {
         float computedAmount = Render2D.scaleX(amount) * 2.0F;
         float sixthAmount = Render2D.scaleY(inputAmount) * 2.0F;
         float seventhAmount = Render2D.scale(firstAmount) * 2.0F;
         float eighthAmount = Render2D.scale(secondAmount) * 2.0F;
         Window instance = MinecraftClient.getInstance().getWindow();
         ByteBuffer value = Render2D.acquireByteBuffer(80);
         value.putFloat(instance.getFramebufferWidth()).putFloat(instance.getFramebufferHeight()).putFloat(0.0F).putFloat(0.0F);
         value.putFloat(computedAmount).putFloat(sixthAmount).putFloat(seventhAmount).putFloat(eighthAmount);
         value.putFloat(firstAmount).putFloat(secondAmount).putFloat(fourthAmount).putFloat(fifthAmount);
         value.putFloat(thirdAmount).putFloat(thirdAmount).putFloat(thirdAmount).putFloat(thirdAmount);
         value.putFloat((index >> 16 & 0xFF) / 255.0F).putFloat((index >> 8 & 0xFF) / 255.0F).putFloat((index & 0xFF) / 255.0F).putFloat(1.0F);
         value.flip();
         Render2D.addRenderTask(1, () -> ShaderRegistry.uploadBufferData("shpak_outline", "ShpakOutlineData", value, 0, true, 6));
      }
   }

   public static void drawGradientRoundedRect(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index, int inputIndex, int firstIndex, int secondIndex) {
      drawRectInternal(amount, inputAmount, firstAmount, secondAmount, thirdAmount, thirdAmount, thirdAmount, thirdAmount, index, inputIndex, firstIndex, secondIndex, true);
   }

   public static void renderTexturedRect(Identifier identifier, float secondAmount, float speed, float dist, float amount, float inputAmount, float firstAmount) {
      Render2D.drawTexturedRect(identifier, secondAmount, speed, dist, amount, 1.0F, inputAmount, GlowGradientTable.multiplyAlpha(-1, firstAmount * outlineWidth));
   }

   public static void popTransform() {
      Render2D.setupRender();
      scaleStack.poll();
      fun.shpak.ui.GuiScaleController.applyGuiScale();
   }

   public static void pushScale(float amount, float inputAmount, float firstAmount) {
      Render2D.setupRender();
      float value = fun.shpak.ui.GuiScaleController.getPixelScale();
      float renderScale = value * firstAmount;
      scaleStack.push(new float[]{amount, inputAmount, firstAmount});
      if (Math.abs(1.0F - renderScale) < 1.0E-4F) {
         Render2D.setRenderScale(0.0F, 0.0F, renderScale);
      } else {
         float posZ = value * amount * (1.0F - firstAmount) / (1.0F - renderScale);
         float posZ2 = value * inputAmount * (1.0F - firstAmount) / (1.0F - renderScale);
         Render2D.setRenderScale(posZ, posZ2, renderScale);
      }
   }

   public static int swapColorChannels(int index) {
      return outlineWidth >= 1.0F ? index : index & 16777215 | Math.round((index >>> 24) * outlineWidth) << 24;
   }

   public static void drawRoundedRectWithRadii(float amount, float inputAmount, float firstAmount, float secondAmount, float[] floatValues, int index) {
      float computedAmount = floatValues != null && floatValues.length > 0 ? floatValues[0] : 0.0F;
      float thirdAmount = floatValues != null && floatValues.length > 1 ? floatValues[1] : computedAmount;
      float fourthAmount = floatValues != null && floatValues.length > 2 ? floatValues[2] : computedAmount;
      float fifthAmount = floatValues != null && floatValues.length > 3 ? floatValues[3] : thirdAmount;
      drawRectInternal(amount, inputAmount, firstAmount, secondAmount, computedAmount, thirdAmount, fourthAmount, fifthAmount, index, index, index, index, false);
   }

   public static void renderGlowEffect(float x, float y, float width, float height, float color, int index, float amount) {
      amount *= outlineWidth;
      if (!(width <= 1.0F) && !(height <= 1.0F) && !(amount <= 0.0F)) {
         fun.shpak.util.render.HudPanelRenderer.renderShadow(x, y, width, height, amount, color);
         fun.shpak.util.render.HudPanelRenderer.renderBorder(x, y, width, height, amount, color);
         float alpha = (index >>> 24) / 255.0F * 0.6F * amount;
         if (alpha > 0.001F) {
            Render2D.drawRect(x, y, width, height, index & 16777215 | Math.round(alpha * 255.0F) << 24, color);
         }
      }
   }

   public static void setFeatherOrigin(float x, float y, float feather) {
      featherOriginX = x;
      featherOriginY = y;
      outlineFeather = feather;
   }

   public static void resetFeather() {
      outlineFeather = 0.0F;
   }

   public static void drawRectInternal(
      float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount, int index, int inputIndex, int firstIndex, int secondIndex, boolean enabled
   ) {
      if (!(firstAmount <= 0.0F) && !(secondAmount <= 0.0F)) {
         float computedAmount = Render2D.scaleX(amount) * 2.0F;
         float seventhAmount = Render2D.scaleY(inputAmount) * 2.0F;
         float eighthAmount = Render2D.scale(firstAmount) * 2.0F;
         float ninthAmount = Render2D.scale(secondAmount) * 2.0F;
         Window instance = MinecraftClient.getInstance().getWindow();
         ByteBuffer value = Render2D.acquireByteBuffer(144);
         value.putFloat(instance.getFramebufferWidth()).putFloat(instance.getFramebufferHeight()).putFloat(0.0F).putFloat(0.0F);
         value.putFloat(computedAmount).putFloat(seventhAmount).putFloat(eighthAmount).putFloat(ninthAmount);
         value.putFloat(firstAmount).putFloat(secondAmount).putFloat(enabled ? 1.0F : 0.0F).putFloat(0.0F);
         value.putFloat(thirdAmount).putFloat(fourthAmount).putFloat(fifthAmount).putFloat(sixthAmount);
         ShaderRegistry.render(value, swapColorChannels(index));
         ShaderRegistry.render(value, swapColorChannels(inputIndex));
         ShaderRegistry.render(value, swapColorChannels(firstIndex));
         ShaderRegistry.render(value, swapColorChannels(secondIndex));
         if (outlineFeather != 0.0F) {
            value.putFloat((float)Math.toRadians(outlineFeather))
               .putFloat(Render2D.scaleX(featherOriginX) * 2.0F)
               .putFloat(Render2D.scaleY(featherOriginY) * 2.0F)
               .putFloat(0.0F);
         } else {
            value.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
         }

         value.flip();
         Render2D.addRenderTask(0, () -> ShaderRegistry.uploadBufferData("shpak_rect", "ShpakRectData", value, 0, true, 6));
      }
   }
}
