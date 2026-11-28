package fun.shpak.util.input;
import fun.shpak.util.math.*;

import net.minecraft.util.math.MathHelper;

public final class MouseMotionTracker {

   public static long lastSampleNanos;
   public static long lastSignificantMovementMillis;
   public static float yawVelocity;
   public static float pitchVelocity;
   public static float angularSpeed;

   public static void onMouseDelta(double amount, double inputAmount) {
      long computedGlobalTimer = System.nanoTime();
      if (lastSampleNanos == 0L) {
         lastSampleNanos = computedGlobalTimer;
      } else {
         float computedAmount = MathHelper.clamp((float)(computedGlobalTimer - lastSampleNanos) / 1.0E9F, 0.001F, 0.125F);
         lastSampleNanos = computedGlobalTimer;
         float firstAmount = (float)(amount * 0.15);
         float secondAmount = (float)(inputAmount * 0.15);
         float endValue = (float)Math.sqrt(firstAmount * firstAmount + secondAmount * secondAmount) / computedAmount;
         float progress = MathHelper.clamp(computedAmount / 0.035F, 0.0F, 1.0F);
         yawVelocity = MathHelper.lerp(progress, yawVelocity, firstAmount / computedAmount);
         pitchVelocity = MathHelper.lerp(progress, pitchVelocity, secondAmount / computedAmount);
         angularSpeed = MathHelper.lerp(progress, angularSpeed, endValue);
         if (endValue > 4.0F) {
            lastSignificantMovementMillis = System.currentTimeMillis();
         }
      }
   }

   public static float getRecentMovementWeight() {
      return getMovementFade(120L);
   }

   public static float getMovementFade(long timestamp) {
      long currentTimeMillis = System.currentTimeMillis() - lastSignificantMovementMillis;
      if (currentTimeMillis > timestamp) {
         return 0.0F;
      }

      float progress = MathHelper.clamp(1.0F - (float)currentTimeMillis / (float)timestamp, 0.0F, 1.0F);
      return progress * progress * (3.0F - 2.0F * progress);
   }

   public static float getAngularSpeed() {
      return hasRecentMovement() ? angularSpeed : 0.0F;
   }

   public static float getYawVelocity() {
      return hasRecentMovement() ? yawVelocity : 0.0F;
   }

   public static float getPitchVelocity() {
      return hasRecentMovement() ? pitchVelocity : 0.0F;
   }

   public static void reset() {
      lastSampleNanos = 0L;
      lastSignificantMovementMillis = 0L;
      yawVelocity = 0.0F;
      pitchVelocity = 0.0F;
      angularSpeed = 0.0F;
   }

   public static boolean hasRecentMovement() {
      return System.currentTimeMillis() - lastSignificantMovementMillis <= 120L;
   }
}
