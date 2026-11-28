package fun.shpak.util.animation;
import fun.shpak.util.math.*;

import fun.shpak.util.system.EasingFunction;
import fun.shpak.util.system.EasingFunctions;
import net.minecraft.util.math.MathHelper;

public class FloatInterpolator {
   public float currentValue;
   public float targetValue;
   public float fromValue;
   public float speed;
   public EasingFunction easing;
   public long startedAtNanos;
   public double durationSeconds;
   public boolean running;

   public FloatInterpolator(float inputCurrentValue, float speed, EasingFunction easingFunction) {
      this.currentValue = inputCurrentValue;
      this.targetValue = inputCurrentValue;
      this.fromValue = inputCurrentValue;
      this.speed = speed;
      this.easing = easingFunction != null ? easingFunction : EasingFunctions.linear;
      this.startedAtNanos = 0L;
      this.durationSeconds = 0.0;
      this.running = false;
   }

   public FloatInterpolator(float inputCurrentValue, float speed) {
      this(inputCurrentValue, speed, EasingFunctions.linear);
   }

   public float getValue() {
      return this.currentValue;
   }

   public void setSpeed(float duration) {
      this.speed = duration;
      this.durationSeconds = 1.0 / duration;
   }

   public boolean isComplete() {
      return this.getElapsedFraction() >= 1.0;
   }

   public void setEasing(EasingFunction easingFunction) {
      this.easing = easingFunction != null ? easingFunction : EasingFunctions.linear;
   }

   public double getElapsedFraction() {
      if (!this.running) {
         return 1.0;
      }

      long currentTimeNanos = System.nanoTime();
      double amount = (currentTimeNanos - this.startedAtNanos) / 1.0E9;
      return MathHelper.clamp(amount / this.durationSeconds, 0.0, 1.0);
   }

   public void snapTo(float speed) {
      this.currentValue = speed;
      this.targetValue = speed;
      this.fromValue = speed;
      this.running = false;
   }

   public float getTargetValue() {
      return this.targetValue;
   }

   public boolean isRunning() {
      return !this.isComplete();
   }

   public void setTarget(float inputYawSpeed) {
      if (this.targetValue != inputYawSpeed || !this.running) {
         this.targetValue = inputYawSpeed;
         this.fromValue = this.currentValue;
         this.startedAtNanos = System.nanoTime();
         this.durationSeconds = 1.0 / this.speed * 2.0;
         this.running = true;
      }

      if (this.isComplete()) {
         this.currentValue = this.targetValue;
         this.running = false;
      } else {
         double value = this.getElapsedFraction();
         float progress = (float)this.easing.ease(value);
         this.currentValue = MathHelper.lerp(progress, this.fromValue, this.targetValue);
      }
   }
}
