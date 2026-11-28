package fun.shpak.util.render;
import fun.shpak.util.system.*;

import fun.shpak.module.render.InterfaceModule;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Render2D;

public class HudPanelRenderer {

   public static boolean renderingGlowRect;

   public static void drawDefaultPanelBorder(float x, float y, float width, float height, float amount) {
      renderBorder(x, y, width, height, amount, 4.5F);
   }

   public static int getTextColor(float alpha) {
      return NumberFormatUtil.rgbaFloat(242, 241, 246, alpha);
   }

   public static int getSecondaryTextColor(float alpha) {
      return NumberFormatUtil.rgbaFloat(160, 162, 175, alpha);
   }

   public static void renderGlowRect(float x, float y, float width, float height, float amount, float color) {
      renderingGlowRect = true;

      try {
         renderBorder(x, y, width, height, amount, color);
      } finally {
         renderingGlowRect = false;
      }
   }

   public static void renderWatermarkBackground(float x, float y, float width, float height, float amount) {
      renderBorder(x, y, width, height, amount, 4.5F);
      if (isSolidPanelStyleEnabled()) {
         drawGlassPanelCorners(x, y, width, Math.min(18.0F, height), amount, 4.5F, 4.5F, height <= 18.0F ? 4.5F : 0.0F, height <= 18.0F ? 4.5F : 0.0F);
      } else if (getBackgroundOpacity() > 0.001F) {
         Render2D.drawQuad(x + 5.0F, y + 17.75F, width - 10.0F, 0.5F, calculatePulseAlpha(amount));
      }
   }

   public static int calculatePulseAlpha(float amount) {
      if (isSolidPanelStyleEnabled()) {
         return 0;
      }

      float speed = getBackgroundOpacity();
      return NumberFormatUtil.rgbaFloat(255, 255, 255, 0.06F * amount * speed);
   }

   public static boolean isAlternatePanelStyleEnabled() {
      return false;
   }

   public static void renderOutline(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      if (!(thirdAmount <= 0.001F) && !(firstAmount <= 0.5F) && !(secondAmount <= 0.5F)) {
         int color = fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
         Render2D.drawCornerGlow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.getSpeed(color, 0.35F * thirdAmount), fourthAmount, 4.0F, 1.1F, 0.85F);
         Render2D.drawCornerGlow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.getSpeed(color, 0.55F * thirdAmount), fourthAmount, 1.4F, 1.3F, 0.65F);
      }
   }

   public static float getBackgroundOpacity() {
      return 1.0F;
   }

   public static boolean isDecoratedPanelStyleEnabled() {
      return false;
   }

   public static boolean isGlowEnabled() {
      InterfaceModule interfaceModule = InterfaceModule.interfaceModule;
      return interfaceModule != null && interfaceModule.isEnabled() && interfaceModule.armorHudSetting.get();
   }

   public static boolean isAlternateShadowStyleEnabled() {
      return false;
   }

   public static void renderShadowWithBounds(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      if (!(thirdAmount <= 0.001F) && !(firstAmount <= 0.5F) && !(secondAmount <= 0.5F)) {
         Render2D.drawCornerGlow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.rgbaFloat(255, 255, 255, 0.2F * thirdAmount), fourthAmount, 3.2F, 1.0F, 0.85F);
         Render2D.drawCornerGlow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.rgbaFloat(255, 255, 255, 0.28F * thirdAmount), fourthAmount, 1.2F, 1.3F, 0.6F);
      }
   }

   public static boolean isShadowEnabled() {
      return false;
   }

   public static void renderBorder(float x, float y, float width, float height, float amount, float color) {
      if (!(amount <= 0.001F)) {
         float computedAmount = getBackgroundOpacity();
         int computedColor = 460048;
         int firstColor = 262922;
         if (isSolidPanelStyleEnabled()) {
            renderGlowRectWithColor(x, y, width, height, amount, color, 1315864);
         } else if (isDecoratedPanelStyleEnabled()) {
            float firstAmount = isGlowEnabled() ? 0.45F : 0.0F;
            float secondAmount = isGlowEnabled() ? 2.5F : 0.0F;
            float thirdAmount = isGlowEnabled() ? 1.8F : 0.0F;
            float fourthAmount = isGlowEnabled() ? 1.0F : 0.0F;
            Render2D.drawCircleGlowOffset(
               x,
               y,
               width,
               height,
               amount,
               color,
               3.0F,
               NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(computedColor), NumberFormatUtil.getGreen(computedColor), NumberFormatUtil.getBlue(computedColor), 0.72F * amount * computedAmount),
               firstAmount,
               secondAmount,
               thirdAmount,
               fourthAmount
            );
            if (computedAmount > 0.001F) {
               Render2D.drawRect(
                  x,
                  y,
                  width,
                  height,
                  NumberFormatUtil.rgbaFloat(
                     NumberFormatUtil.getRed(firstColor), NumberFormatUtil.getGreen(firstColor), NumberFormatUtil.getBlue(firstColor), 0.22F * amount * computedAmount
                  ),
                  color
               );
            }
         } else if (computedAmount > 0.001F) {
            Render2D.drawRect(x, y, width, height, NumberFormatUtil.rgbaFloat(12, 13, 17, 1.0F * amount * computedAmount), color);
         }

         if (isAlternatePanelStyleEnabled()) {
            renderShadowWithBounds(x, y, width, height, amount, color);
         }

         if (isAlternateShadowStyleEnabled()) {
            renderOutline(x, y, width, height, amount, color);
         }
      }
   }

   public static boolean isOpticalLensGlowEnabled(String text) {
      return "Оптическая линза".equals(text) && isGlowEnabled();
   }

   public static void renderGlowRectWithColor(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int color) {
      Render2D.drawCircleGlow(
         amount,
         inputAmount,
         firstAmount,
         secondAmount,
         thirdAmount,
         fourthAmount,
         4.0F,
         NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(color), NumberFormatUtil.getGreen(color), NumberFormatUtil.getBlue(color), 0.5F * thirdAmount)
      );
   }

   public static boolean isSolidPanelStyleEnabled() {
      return false;
   }

   public static void drawGlassPanelCorners(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount, float seventhAmount) {
      if (isSolidPanelStyleEnabled() && !(thirdAmount <= 0.001F)) {
         Render2D.drawRoundedRectWithCorners(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.rgbaFloat(22, 22, 26, 0.94F * thirdAmount), fourthAmount, fifthAmount, sixthAmount, seventhAmount);
      }
   }

   public static void renderShadowWithAlpha(float x, float y, float width, float height, float amount, float color, int inputColor) {
      if (!(amount <= 0.001F)) {
         float computedAmount = getBackgroundOpacity();
         if (isSolidPanelStyleEnabled()) {
            renderGlowRectWithColor(x, y, width, height, amount, color, inputColor);
         } else if (isDecoratedPanelStyleEnabled()) {
            float firstAmount = isGlowEnabled() ? 0.45F : 0.0F;
            float secondAmount = isGlowEnabled() ? 2.5F : 0.0F;
            float thirdAmount = isGlowEnabled() ? 1.8F : 0.0F;
            float fourthAmount = isGlowEnabled() ? 1.0F : 0.0F;
            Render2D.drawCircleGlowOffset(
               x,
               y,
               width,
               height,
               amount,
               color,
               3.0F,
               NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(inputColor), NumberFormatUtil.getGreen(inputColor), NumberFormatUtil.getBlue(inputColor), 0.72F * amount * computedAmount),
               firstAmount,
               secondAmount,
               thirdAmount,
               fourthAmount
            );
            if (computedAmount > 0.001F) {
               Render2D.drawRect(
                  x,
                  y,
                  width,
                  height,
                  NumberFormatUtil.rgbaFloat(
                     NumberFormatUtil.getRed(inputColor), NumberFormatUtil.getGreen(inputColor), NumberFormatUtil.getBlue(inputColor), 0.22F * amount * computedAmount
                  ),
                  color
               );
            }
         } else if (computedAmount > 0.001F) {
            Render2D.drawRect(
               x,
               y,
               width,
               height,
               NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(inputColor), NumberFormatUtil.getGreen(inputColor), NumberFormatUtil.getBlue(inputColor), 1.0F * amount * computedAmount),
               color
            );
         }

         if (isAlternatePanelStyleEnabled()) {
            renderShadowWithBounds(x, y, width, height, amount, color);
         }

         if (isAlternateShadowStyleEnabled()) {
            renderOutline(x, y, width, height, amount, color);
         }
      }
   }

   public static void renderShadow(float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      if (!(thirdAmount <= 0.001F)) {
         Render2D.drawCornerShadow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.rgbaFloat(0, 0, 0, 0.16F * thirdAmount), fourthAmount, 1.0F, 5.0F, 1.0F, 1.0F);
         Render2D.drawCornerShadow(amount, inputAmount, firstAmount, secondAmount, NumberFormatUtil.rgbaFloat(0, 0, 0, 0.2F * thirdAmount), fourthAmount, 0.4F, 2.0F, 1.0F, 0.8F);
      }
   }
}
