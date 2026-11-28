package fun.shpak.util.render;
import fun.shpak.util.system.*;

public final class ArgbColor {

   public static int getRed(int count) {
      return count >> 16 & 0xFF;
   }

   public static int getGreen(int count) {
      return count >> 8 & 0xFF;
   }

   public static int getBlue(int count) {
      return count & 0xFF;
   }

   public static int getAlpha(int count) {
      return count >> 24 & 0xFF;
   }

   public static int rgba(int count, int count2, int count3, int index) {
      return (index & 0xFF) << 24 | (count & 0xFF) << 16 | (count2 & 0xFF) << 8 | count3 & 0xFF;
   }

   public static int rgbaFloatAlpha(int count, int count2, int count3, float amount) {
      return rgba(count, count2, count3, Math.round(clampFloat(amount) * 255.0F));
   }

   public static int rgbaIntAlpha(int count, int count2, int count3, int alpha) {
      return rgba(count, count2, count3, alpha);
   }

   public static int multiplyAlpha(int count, float amount) {
      return rgbaFloatAlpha(count, count, count, amount);
   }

   public static int setAlpha(int count, float amount) {
      int count2 = Math.round(getAlpha(count) * clampFloat(amount));
      return count & 16777215 | count2 << 24;
   }

   public static int brighten(int count, float amount) {
      return count & 16777215 | Math.round(clampFloat(amount) * 255.0F) << 24;
   }

   public static int darken(int count, float amount) {
      amount = clampFloat(amount);
      return rgba(
         Math.round(getRed(count) * amount), Math.round(getGreen(count) * amount), Math.round(getBlue(count) * amount), getAlpha(count)
      );
   }

   public static int lerpColor(int count, int count2, float amount) {
      amount = clampFloat(amount);
      return rgba(
         Math.round(getRed(count) + (getRed(count2) - getRed(count)) * amount),
         Math.round(getGreen(count) + (getGreen(count2) - getGreen(count)) * amount),
         Math.round(getBlue(count) + (getBlue(count2) - getBlue(count)) * amount),
         Math.round(getAlpha(count) + (getAlpha(count2) - getAlpha(count)) * amount)
      );
   }

   public static float[] normalizedRgba(int color) {
      return new float[]{getRed(color) / 255.0F, getGreen(color) / 255.0F, getBlue(color) / 255.0F, getAlpha(color) / 255.0F};
   }

   public static int invertColor(int count) {
      return getAlpha(count) == 0 ? count & 16777215 | 16777216 : count;
   }

   public static float clampFloat(float amount) {
      return amount < 0.0F ? 0.0F : Math.min(amount, 1.0F);
   }
}
