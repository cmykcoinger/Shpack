package fun.shpak.util.system;

import net.minecraft.client.MinecraftClient;

public class EasingTimer {
   public float factor;
   public float durationMs;
   public float currentProgress;
   public float targetProgress = 0.0F;
   public float deltaSpeed = 1.0F;
   public float speed;
   public long lastUpdateNanos = System.nanoTime();

   public float getFactor() {
      return this.factor;
   }

   public void setExpanded(boolean expanded) {
      float interpolatedProgress = this.getInterpolatedProgress();
      float amount = this.currentProgress * 20.0F;
      this.durationMs = this.factor;
      float computedAmount = expanded ? 1.0F : -1.0F;
      this.factor = MathPrecisionHelper.clamp(this.factor + computedAmount * amount * interpolatedProgress, this.targetProgress, this.deltaSpeed);
   }

   public void setSpeed(float inputCurrentProgress) {
      this.setCurrentProgress(0.0F, 1.0F, inputCurrentProgress, DeltaTimeHelper.getTickDelta());
   }

   public float getProgress() {
      return this.speed;
   }

   public void setFactor(float inputFactor) {
      this.factor = inputFactor;
   }

   public float getDurationMs() {
      return this.durationMs;
   }

   public void setDurationMs(float inputDurationMs) {
      this.durationMs = inputDurationMs;
   }

   public void setProgress(float inputSpeed) {
      this.speed = inputSpeed;
   }

   public void setCurrentProgress(float inputTargetProgress, float speed, float dist, float amount) {
      this.currentProgress = dist;
      this.targetProgress = inputTargetProgress;
      this.deltaSpeed = speed;
      this.speed = MathPrecisionHelper.getSpeed(this.durationMs, this.factor, MinecraftClient.getInstance().isPaused() ? 1.0F : amount);
   }

   public float getInterpolatedProgress() {
      long computedLastUpdateNanos = System.nanoTime();
      float interpolatedProgress = (float)(computedLastUpdateNanos - this.lastUpdateNanos) / 1.0E9F;
      this.lastUpdateNanos = computedLastUpdateNanos;
      return interpolatedProgress;
   }
}
