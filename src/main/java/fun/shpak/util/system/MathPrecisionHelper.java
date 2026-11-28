package fun.shpak.util.system;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MathPrecisionHelper {
   public static float clamp(float amount, float speed, float dist) {
      return Math.min(Math.max(amount, speed), dist);
   }

   public static boolean isHovered(float secondAmount, float speed, float dist, float amount, float inputAmount, float firstAmount) {
      return secondAmount >= dist && secondAmount <= dist + inputAmount && speed >= amount && speed <= amount + firstAmount;
   }

   public static float getAngle(float amount, float speed, float dist) {
      return amount + (speed - amount) * (1.0F - (float)Math.exp(-dist * DeltaTimeHelper.getDeltaTime()));
   }

   public static double roundToStep(double inputAmount, double delta) {
      double amount = Math.round(inputAmount / delta) * delta;
      BigDecimal bigDecimal = new BigDecimal(amount);
      bigDecimal = bigDecimal.setScale(2, RoundingMode.HALF_UP);
      return bigDecimal.doubleValue();
   }

   public static float getSpeed(float amount, float speed, float dist) {
      return amount + (speed - amount) * dist;
   }
}
