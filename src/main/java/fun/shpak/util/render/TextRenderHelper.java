package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.util.math.RandomVectorMath;
import fun.shpak.util.render.ThemeWaveColorCache;
import java.awt.Color;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

public class TextRenderHelper {
   public static final Color color = new Color(36, 218, 118);
   public static final Color color2 = new Color(255, 196, 67);
   public static final Color color3 = new Color(255, 134, 0);
   public static final Color color4 = new Color(239, 72, 54);
   public static final Color color5 = new Color(125, 217, 250);

   public static int blendColors(int color, int color2) {
      return color & 16777215 | color2 << 24;
   }

   public static int applyAlpha(int inputColor, float amount) {
      float[] floatValues = normalizedRgbaComponents(inputColor);
      float[] computedFloatValues = Color.RGBtoHSB((int)(floatValues[0] * 255.0F), (int)(floatValues[1] * 255.0F), (int)(floatValues[2] * 255.0F), null);
      computedFloatValues[2] *= amount;
      computedFloatValues[2] = Math.max(0.0F, Math.min(1.0F, computedFloatValues[2]));
      int computedColor = Color.HSBtoRGB(computedFloatValues[0], computedFloatValues[1], computedFloatValues[2]);
      return setAlphaFloat(computedColor, (int)(floatValues[3] * 255.0F));
   }

   public static int getColor(int color, int color2, float x) {
      x = MathHelper.clamp(x, 0.0F, 1.0F);
      int color3 = MathHelper.lerp(x, getRed(color), getRed(color2));
      int computedColor2 = MathHelper.lerp(x, getGreen(color), getGreen(color2));
      int computedColor3 = MathHelper.lerp(x, getBlue(color), getBlue(color2));
      int index = MathHelper.lerp(x, getAlpha(color), getAlpha(color2));
      return blendQuadColors(color3, computedColor2, computedColor3, index);
   }

   public static int getRainbowColor() {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
   }

   public static int blendQuadColors(int color, int color2, int color3, int index) {
      return index << 24 | color << 16 | color2 << 8 | color3;
   }

   public static int interpolateColor(int color, int color2, float x) {
      x = Math.min(1.0F, Math.max(0.0F, x));
      int color3 = getRed(color);
      int computedColor = getGreen(color);
      int firstColor = getBlue(color);
      int secondColor = getAlpha(color);
      int computedColor2 = getRed(color2);
      int firstColor2 = getGreen(color2);
      int secondColor2 = getBlue(color2);
      int thirdColor2 = getAlpha(color2);
      int index = scaleColor(color3, computedColor2, x);
      int computedIndex = scaleColor(computedColor, firstColor2, x);
      int firstIndex = scaleColor(firstColor, secondColor2, x);
      int secondIndex = scaleColor(secondColor, thirdColor2, x);
      return secondIndex << 24 | index << 16 | computedIndex << 8 | firstIndex;
   }

   public static int withAlpha(int color, float x) {
      return getAlpha(getRed(color), getGreen(color), getBlue(color), getAlpha(color) * x);
   }

   public static int getInterpolatedColor(int color) {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(color);
   }

   public static int rgb(int color, int color2, int color3) {
      return 0xFF000000 | color << 16 | color2 << 8 | color3;
   }

   public static int cycleHalfAlphaWithTheme(int inputColor2) {
      int computedColor = getRainbowColor();
      return interpolateColorsOverTime(10, inputColor2, computedColor, applyAlpha(computedColor, 0.5F));
   }

   public static float getRedFloat(int color) {
      return getRed(color) / 255.0F;
   }

   public static float getGreenFloat(int color) {
      return getGreen(color) / 255.0F;
   }

   public static float getBlueFloat(int color) {
      return getBlue(color) / 255.0F;
   }

   public static float getAlphaFloat(int color) {
      return getAlpha(color) / 255.0F;
   }

   public static int getBlue(int color) {
      return color & 0xFF;
   }

   public static int getGreen(int color) {
      return color >> 8 & 0xFF;
   }

   public static int getAlpha(int color) {
      return color >> 24 & 0xFF;
   }

   public static int getRed(int color) {
      return color >> 16 & 0xFF;
   }

   public static int parseHexColor(String text) {
      if (text != null && text.length() == 7 && text.startsWith("#")) {
         try {
            int intValue = Integer.parseInt(text.substring(1), 16);
            return 0xFF000000 | intValue;
         } catch (NumberFormatException exception) {
            return -16777216;
         }
      } else {
         return -16777216;
      }
   }

   public static int multiplyAlpha(int color, float x) {
      int color2 = color >> 24 & 0xFF;
      int color3 = (int)(color2 * Math.max(0.0F, Math.min(1.0F, x)));
      return color & 16777215 | color3 << 24;
   }

   public static int combineColors(int color, int color2) {
      return rgba(color, color, color, color2);
   }

   public static int rgba(int color, int color2, int color3, int index) {
      return blendQuadColors(color, color2, color3, index);
   }

   public static int parseHexToRgb(String text) {
      if (text.startsWith("#")) {
         text = text.substring(1);
      }

      if (text.length() != 6) {
         throw new IllegalArgumentException("Недопустимый формат HEX: " + text);
      }

      int color = Integer.parseInt(text.substring(0, 2), 16);
      int color2 = Integer.parseInt(text.substring(2, 4), 16);
      int color3 = Integer.parseInt(text.substring(4, 6), 16);
      return rgb(color, color2, color3);
   }

   public static int lerpColorFloat(int color, int color2, float x) {
      return getAlpha(
         getRed(color) * (1.0F - x) + getRed(color2) * x,
         getGreen(color) * (1.0F - x) + getGreen(color2) * x,
         getBlue(color) * (1.0F - x) + getBlue(color2) * x,
         getAlpha(color) * (1.0F - x) + getAlpha(color2) * x
      );
   }

   public static Color lerpColorRgba(Color color, Color color2, float x) {
      x = Math.min(1.0F, Math.max(0.0F, x));
      return new Color(
         scaleColor(color.getRed(), color2.getRed(), x),
         scaleColor(color.getGreen(), color2.getGreen(), x),
         scaleColor(color.getBlue(), color2.getBlue(), x),
         scaleColor(color.getAlpha(), color2.getAlpha(), x)
      );
   }

   public static int interpolateColorsOverTime(int color, int color2, int... intValues) {
      if (intValues.length == 0) {
         return -1;
      }

      if (intValues.length == 1) {
         return intValues[0];
      }

      int color3 = (int)((System.currentTimeMillis() / color + color2) % 360L);
      color3 = (color3 > 180 ? 360 - color3 : color3) + 180;
      int index = (int)(color3 / 360.0F * intValues.length);
      if (index == intValues.length) {
         index--;
      }

      int computedColor = intValues[index];
      int computedColor2 = intValues[index == intValues.length - 1 ? 0 : index + 1];
      return getLength(computedColor, computedColor2, color3 / 360.0F * intValues.length - index);
   }

   public static int getAlpha(float x, float y, float size, float amount) {
      return new Color((int)x, (int)y, (int)size, (int)amount).getRGB();
   }

   public static int getWaveColor() {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
   }

   public static float[] normalizedRgba(int inputColor) {
      return new float[]{getRedFloat(inputColor), getGreenFloat(inputColor), getBlueFloat(inputColor), getAlphaFloat(inputColor)};
   }

   public static Color getRandomBrightColor() {
      return new Color(Color.HSBtoRGB((float)Math.random(), (float)(0.75 + Math.random() / 4.0), (float)(0.75 + Math.random() / 4.0)));
   }

   public static Color lerpColorHsb(Color inputColor, Color firstColor, float endValue) {
      endValue = Math.min(1.0F, Math.max(0.0F, endValue));
      float[] red = Color.RGBtoHSB(inputColor.getRed(), inputColor.getGreen(), inputColor.getBlue(), null);
      float[] computedRed = Color.RGBtoHSB(firstColor.getRed(), firstColor.getGreen(), firstColor.getBlue(), null);
      Color hsbcolor = Color.getHSBColor(
         lerpFloatFromDouble(red[0], computedRed[0], endValue), lerpFloatFromDouble(red[1], computedRed[1], endValue), lerpFloatFromDouble(red[2], computedRed[2], endValue)
      );
      return new Color(hsbcolor.getRed(), hsbcolor.getGreen(), hsbcolor.getBlue(), scaleColor(inputColor.getAlpha(), firstColor.getAlpha(), endValue));
   }

   public static int cycleWithThemeColor(int inputColor2) {
      int computedColor = getRainbowColor();
      return interpolateColorsOverTime(10, inputColor2, computedColor, applyAlpha(computedColor, 0.3F));
   }

   public static int setAlphaFloat(int inputColor, float amount) {
      return rgbaDoublesToInt(getRed(inputColor), getGreen(inputColor), getBlue(inputColor), getAlpha(inputColor) * amount / 255.0F);
   }

   public static int[] generateGradientPalette(int inputColor, int firstColor, int index) {
      int[] result = new int[index];

      for (int computedIndex = 0; computedIndex < index; computedIndex++) {
         double amount = (double)computedIndex / (index - 1);
         result[computedIndex] = lerpColor(inputColor, firstColor, amount);
      }

      return result;
   }

   public static int getAnimatedHsbColor(int color, int color2, float x, float y, float size) {
      int color3 = (int)((System.currentTimeMillis() / color + color2) % 360L);
      float amount = color3 / 360.0F;
      int computedColor = Color.HSBtoRGB(amount, x, y);
      return rgba(getRed(computedColor), getGreen(computedColor), getBlue(computedColor), Math.max(0, Math.min(255, (int)(size * 255.0F))));
   }

   public static int getLength(int color, int color2, float x) {
      float[] floatValues = normalizedArgbComponents(color);
      float[] computedFloatValues = normalizedArgbComponents(color2);
      return blendQuadColors(
         (int)RandomVectorMath.lerp(floatValues[0] * 255.0F, computedFloatValues[0] * 255.0F, x),
         (int)RandomVectorMath.lerp(floatValues[1] * 255.0F, computedFloatValues[1] * 255.0F, x),
         (int)RandomVectorMath.lerp(floatValues[2] * 255.0F, computedFloatValues[2] * 255.0F, x),
         (int)RandomVectorMath.lerp(floatValues[3] * 255.0F, computedFloatValues[3] * 255.0F, x)
      );
   }

   public static float[] normalizedRgbaComponents(int inputColor) {
      return new float[]{getRed(inputColor) / 255.0F, getGreen(inputColor) / 255.0F, getBlue(inputColor) / 255.0F, getAlphaFloat(inputColor)};
   }

   public static int darkenColor(int inputColor, int firstColor) {
      return lerpColorFloat(inputColor, firstColor, 0.5F);
   }

   public static int lightenColor(int color, int color2) {
      color2 = Math.max(0, Math.min(255, color2));
      return color2 << 24 | color & 16777215;
   }

   public static int lerpColor(int color, int color2, double amount) {
      amount = (float)RandomVectorMath.clampDouble(0.0, 1.0, amount);
      return rgba(
         RandomVectorMath.lerpNumber(getRed(color), getRed(color2), amount),
         RandomVectorMath.lerpNumber(getGreen(color), getGreen(color2), amount),
         RandomVectorMath.lerpNumber(getBlue(color), getBlue(color2), amount),
         RandomVectorMath.lerpNumber(getAlpha(color), getAlpha(color2), amount)
      );
   }

   public static Color oscillateColor(int index, int inputIndex, Color inputColor, Color inputColor2, boolean enabled) {
      int computedIndex = 0;
      if (index == 0) {
         computedIndex = inputIndex % 360;
      } else {
         computedIndex = (int)((System.currentTimeMillis() / index + inputIndex) % 360L);
      }

      computedIndex = (computedIndex >= 180 ? 360 - computedIndex : computedIndex) * 2;
      boolean computedEnabled = enabled;
      return computedEnabled ? lerpColorHsb(inputColor, inputColor2, computedIndex / 360.0F) : lerpColorRgba(inputColor, inputColor2, computedIndex / 360.0F);
   }

   public static int scaleRgbKeepAlpha(int color, float x) {
      return getAlpha(getRed(color) * x, getGreen(color) * x, getBlue(color) * x, getAlpha(color));
   }

   public static int cycleColors(int color, int color2, int... intValues) {
      int color3 = (int)((System.currentTimeMillis() / color + color2) % 360L);
      color3 = (color3 > 180 ? 360 - color3 : color3) + 180;
      int index = (int)(color3 / 360.0F * intValues.length);
      if (index == intValues.length) {
         index--;
      }

      int computedColor = intValues[index];
      int firstColor = intValues[index == intValues.length - 1 ? 0 : index + 1];
      return interpolateColor(computedColor, firstColor, color3 / 360.0F * intValues.length - index);
   }

   public static int cycleWithThemeColorAlpha(int inputColor, int inputColor2, float amount) {
      int computedColor = getRainbowColor();
      return cycleColors(inputColor, inputColor2, computedColor, applyAlpha(computedColor, amount));
   }

   public static void setShaderColor(Color color, float x) {
      float y = color.getRed() / 255.0F;
      float size = color.getGreen() / 255.0F;
      float amount = color.getBlue() / 255.0F;
      RenderSystem.setShaderColor(y, size, amount, x);
   }

   public static int grayscaleRgb(int color) {
      return rgba(color, color, color, 255);
   }

   public static int rgbaDoublesToInt(double inputColor, double delta, double inputColor3, double amount) {
      return blendQuadColors((int)inputColor, (int)delta, (int)inputColor3, (int)amount);
   }

   public static MutableText createGradientText(String text, int color, int color2) {
      MutableText mutableText = Text.empty();

      for (int characterIndex = 0; characterIndex < text.length(); characterIndex++) {
         int color3 = interpolateColor(color, color2, (float)characterIndex / text.length());
         MutableText mutableText3 = Text.literal(String.valueOf(text.charAt(characterIndex))).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(color3)));
         mutableText.append(mutableText3);
      }

      return mutableText;
   }

   public static Color colorFromFloats(float x, float y, float size, float amount) {
      float computedAmount = 1800.0F;
      float currentTimeMillis = (float)(System.currentTimeMillis() % (int)computedAmount) + (y - x) * amount;

      while (currentTimeMillis > computedAmount) {
         currentTimeMillis -= computedAmount;
      }

      currentTimeMillis /= computedAmount;
      if (currentTimeMillis > 1.0F) {
         currentTimeMillis = 1.0F - (currentTimeMillis - 1.0F);
      }

      return Color.getHSBColor(++currentTimeMillis, size, 1.0F);
   }

   public static Text replaceTextContent(Text result, String text, String inputText) {
      if (result != null && text != null && inputText != null) {
         String string = result.getString();
         String computedText = string.replace(text, inputText);
         return Text.literal(computedText);
      } else {
         return result;
      }
   }

   public static void setGlColor4d(double firstAmount, double delta, double amount, double inputAmount) {
      GL11.glColor4d(firstAmount, delta, amount, inputAmount);
   }

   public static Color interpolateColorWithoutWave(int index, int inputIndex, Color inputColor, Color firstColor) {
      return oscillateColor(index, inputIndex, inputColor, firstColor, false);
   }

   public static int blendColorsAdditive(int speed, int index) {
      long currentTimeMillis = System.currentTimeMillis();
      long result = (currentTimeMillis / speed + index) % 360L;
      return (int)result;
   }

   public static int scaleColor(int color, int color2, double x) {
      return getLength(color, color2, (float)x);
   }

   public static float[] normalizedArgbComponents(int index) {
      return new float[]{(index >> 16 & 0xFF) / 255.0F, (index >> 8 & 0xFF) / 255.0F, (index & 0xFF) / 255.0F, (index >> 24 & 0xFF) / 255.0F};
   }

   public static void setShaderColorFromInt(int inputColor) {
      setShaderColor(inputColor, (inputColor >> 24 & 0xFF) / 255.0F);
   }

   public static void setShaderColor(int color, float x) {
      float y = (color >> 16 & 0xFF) / 255.0F;
      float size = (color >> 8 & 0xFF) / 255.0F;
      float amount = (color & 0xFF) / 255.0F;
      RenderSystem.setShaderColor(y, size, amount, x);
   }

   public static float lerpFloat(float x, float y, float size) {
      return x + size * (y - x);
   }

   public static float lerpFloatFromDouble(float inputAmount, float delta, double amount) {
      return lerpDouble(inputAmount, delta, (float)amount).floatValue();
   }

   public static int multiplyRgbByFloat(int inputColor, float amount) {
      return rgbaDoublesToInt(getRedFloat(inputColor) * amount, getGreenFloat(inputColor) * amount, getBlueFloat(inputColor) * amount, getAlphaFloat(inputColor));
   }

   public static void setShaderColorFromColor(Color inputColor) {
      if (inputColor == null) {
         inputColor = Color.white;
      }

      setGlColor4d(inputColor.getRed() / 255.0F, inputColor.getGreen() / 255.0F, inputColor.getBlue() / 255.0F, inputColor.getAlpha() / 255.0F);
   }

   public static Double lerpDouble(double inputAmount, double delta, double amount) {
      return inputAmount + (delta - inputAmount) * amount;
   }
}
