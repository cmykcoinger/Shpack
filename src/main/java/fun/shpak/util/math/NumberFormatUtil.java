package fun.shpak.util.math;

import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.StopwatchTimer;
import java.util.regex.Pattern;
import net.minecraft.util.math.MathHelper;

public final class NumberFormatUtil {
   public static final Pattern LEGACY_FORMAT_PATTERN = Pattern.compile("(?i)§[0-9a-f-or]");

   public static int colorWithAlpha(float alpha) {
      return multiplyAlpha(0, alpha);
   }

   public static int getColor(int startColor, int endColor, float progress) {
      progress = Math.max(0.0F, Math.min(1.0F, progress));
      int a = (int)(getAlpha(startColor) + (getAlpha(endColor) - getAlpha(startColor)) * progress);
      int r = (int)(getRed(startColor) + (getRed(endColor) - getRed(startColor)) * progress);
      int g = (int)(getGreen(startColor) + (getGreen(endColor) - getGreen(startColor)) * progress);
      int b = (int)(getBlue(startColor) + (getBlue(endColor) - getBlue(startColor)) * progress);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static int getGreen(int color) {
      return color >> 8 & 0xFF;
   }

   public static int getRed(int color) {
      return color >> 16 & 0xFF;
   }

   public static int getBlue(int color) {
      return color & 0xFF;
   }

   public static int rgbaFloat(int red, int green, int blue, float alpha) {
      return toRgba(red, green, blue, Math.round(alpha * 255.0F));
   }

   public static int adjustAlpha(int color, float factor) {
      return getAlpha(color, Math.round(getAlpha(color) * factor));
   }

   public static int getAlpha(int color, int alpha) {
      return toRgba(getRed(color), getGreen(color), getBlue(color), alpha);
   }

   public static int toRgba(int red, int green, int blue, int alpha) {
      return MathHelper.clamp(alpha, 0, 255) << 24 | MathHelper.clamp(red, 0, 255) << 16 | MathHelper.clamp(green, 0, 255) << 8 | MathHelper.clamp(blue, 0, 255);
   }

   public static int getAlpha(int color) {
      return color >>> 24;
   }

   public static int getSpeed(int color, float alpha) {
      return getAlpha(color, Math.round(alpha * 255.0F));
   }

   public static int multiplyAlpha(int index, float alpha) {
      int color = TextRenderHelper.getInterpolatedColor(index);
      return getWidth(color, alpha);
   }

   public static int rgbToColorInt(float r, float g, float b) {
      return rgbaToColorInt(r, g, b, 1.0F);
   }

   public static String stripFormatting(String text) {
      return text != null && !text.isEmpty() ? LEGACY_FORMAT_PATTERN.matcher(text).replaceAll("") : "";
   }

   public static int applyAlphaToRgb(int color, float factor) {
      return toRgba(Math.round(getRed(color) * factor), Math.round(getGreen(color) * factor), Math.round(getBlue(color) * factor), getAlpha(color));
   }

   public static int rgbaToColorInt(float r, float g, float b, float a) {
      return toRgba(Math.round(r * 255.0F), Math.round(g * 255.0F), Math.round(b * 255.0F), Math.round(a * 255.0F));
   }

   public static int rgbIntToColorInt(int r, int g, int b) {
      return toRgba(r, g, b, 255);
   }

   public static int argbToColorInt(int speed, int index, int startColor, int endColor) {
      int elapsedMillis = (int)((StopwatchTimer.getElapsedMillis() / speed + index) % 360L);
      elapsedMillis = elapsedMillis >= 180 ? 360 - elapsedMillis : elapsedMillis;
      return lerpArgb(startColor, endColor, elapsedMillis / 180.0F);
   }

   public static int formatHexColor(int index) {
      int color = TextRenderHelper.getInterpolatedColor(index);
      return argbToColorInt(
         10, index, color, toRgba(Math.round(getRed(color) * 0.75F), Math.round(getGreen(color) * 0.75F), Math.round(getBlue(color) * 0.75F), getAlpha(color))
      );
   }

   public static int getWidth(int color, float alphaFactor) {
      return color & 16777215 | MathHelper.clamp((int)(getAlpha(color) * alphaFactor), 0, 255) << 24;
   }

   public static int blendRgbColors(int gray, int alpha) {
      return toRgba(gray, gray, gray, alpha);
   }

   public static int getHeight(int gray, float alpha) {
      return blendRgbColors(gray, Math.round(alpha * 255.0F));
   }

   public static int invertColorInt(int gray) {
      return rgbIntToColorInt(gray, gray, gray);
   }

   public static int lerpArgb(int startColor, int endColor, float progress) {
      progress = MathHelper.clamp(progress, 0.0F, 1.0F);
      return toRgba(
         (int)Math.round(getRed(startColor) + (double)(getRed(endColor) - getRed(startColor)) * progress),
         (int)Math.round(getGreen(startColor) + (double)(getGreen(endColor) - getGreen(startColor)) * progress),
         (int)Math.round(getBlue(startColor) + (double)(getBlue(endColor) - getBlue(startColor)) * progress),
         (int)Math.round(getAlpha(startColor) + (double)(getAlpha(endColor) - getAlpha(startColor)) * progress)
      );
   }
}
