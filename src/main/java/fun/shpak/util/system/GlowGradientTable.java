package fun.shpak.util.system;

public final class GlowGradientTable {
   public static int multiplyAlpha(int count, float amount) {
      return count & 16777215 | Math.round(amount * 255.0F) << 24;
   }

   public static float[] toRgbaFloats(int index) {
      return new float[]{(index >> 16 & 0xFF) / 255.0F, (index >> 8 & 0xFF) / 255.0F, (index & 0xFF) / 255.0F, (index >> 24 & 0xFF) / 255.0F};
   }

   public static int getAlpha(int count) {
      return count >> 24 & 0xFF;
   }

   public static int rgba(int count, int count2, int count3, int index) {
      return index << 24 | count << 16 | count2 << 8 | count3;
   }

   public static int getGreen(int count) {
      return count >> 8 & 0xFF;
   }

   public static int interpolateColor(int count, int count2, float amount) {
      float[] floatValues = toRgbaFloats(count);
      float[] computedFloatValues = toRgbaFloats(count2);
      return rgba(
         (int)MathPrecisionHelper.getSpeed(floatValues[0] * 255.0F, computedFloatValues[0] * 255.0F, amount),
         (int)MathPrecisionHelper.getSpeed(floatValues[1] * 255.0F, computedFloatValues[1] * 255.0F, amount),
         (int)MathPrecisionHelper.getSpeed(floatValues[2] * 255.0F, computedFloatValues[2] * 255.0F, amount),
         (int)MathPrecisionHelper.getSpeed(floatValues[3] * 255.0F, computedFloatValues[3] * 255.0F, amount)
      );
   }

   public static int getBlue(int count) {
      return count & 0xFF;
   }

   public static int getRed(int count) {
      return count >> 16 & 0xFF;
   }
}
