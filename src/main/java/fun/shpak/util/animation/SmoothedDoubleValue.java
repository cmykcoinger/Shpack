package fun.shpak.util.animation;
import fun.shpak.util.system.*;

public final class SmoothedDoubleValue {
   public final long durationMillis;
   public long startedAtNanos = System.nanoTime();
   public double previousValue;
   public double targetValue;

   public SmoothedDoubleValue(long inputDurationMillis) {
      this.durationMillis = inputDurationMillis;
   }

   public double getValue() {
      double currentTimeNanos = (System.nanoTime() - this.startedAtNanos) / 1000000L;
      double delta = this.durationMillis > 0L ? Math.min(currentTimeNanos / this.durationMillis, 1.0) : 1.0;
      double amount = 1.0 - (1.0 - delta) * (1.0 - delta);
      return this.previousValue + (this.targetValue - this.previousValue) * amount;
   }

   public fun.shpak.util.animation.SmoothedDoubleValue snapTo(double inputPreviousValue) {
      this.previousValue = inputPreviousValue;
      this.targetValue = inputPreviousValue;
      this.startedAtNanos = System.nanoTime();
      return this;
   }

   public double getTargetValue() {
      return this.targetValue;
   }

   public void setTarget(double inputCurrentSeconds) {
      if (!(Math.abs(inputCurrentSeconds - this.targetValue) < 1.0E-6)) {
         this.previousValue = this.getValue();
         this.targetValue = inputCurrentSeconds;
         this.startedAtNanos = System.nanoTime();
      }
   }
}
