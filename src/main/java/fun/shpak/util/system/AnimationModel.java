package fun.shpak.util.system;

public class AnimationModel {
   public long startTime;
   public double duration;
   public double fromValue;
   public double toValue;
   public double currentValue;
   public double previousValue;
   public EasingFunction easingFunction = EasingFunctions.linear;
   public boolean debugLoggingEnabled = false;
   public Runnable onComplete;

   public boolean advance() {
      this.setPreviousValue(this.getCurrentValue());
      double value = this.getElapsedFraction();
      int index = value < 1.0 ? 1 : 0;
      if (index != 0) {
         this.setCurrentValue(this.lerp(this.getFromValue(), this.getTargetValue(), this.getEasing().ease(value)));
      } else {
         this.setStartTime(0L);
         this.setCurrentValue(this.getTargetValue());
         if (this.onComplete != null) {
            this.onComplete.run();
            this.onComplete = null;
         }
      }

      return (((index) & 1) != 0);
   }

   public AnimationModel animate(double inputToValue, double amount, EasingFunction inputEasingFunction, boolean inputEnabled) {
      if (this.shouldKeepCurrentTarget(inputEnabled, inputToValue)) {
         if (this.isDebugLoggingEnabled()) {
            ClientLogger.logWarn("Анимация отменена: целевое значение совпадает с текущим");
         }
      } else {
         this.setEasing(inputEasingFunction)
            .setDuration(amount * 1000.0)
            .setStartTime(StopwatchTimer.getElapsedMillis())
            .setFromValue(this.getCurrentValue())
            .setToValue(inputToValue);
         if (this.isDebugLoggingEnabled()) {
            ClientLogger.logWarn(
               "#animate { to value: " + this.getTargetValue() + ", from value: " + this.getCurrentValue() + ", duration: " + this.getDuration() + " }"
            );
         }
      }

      return this;
   }

   public boolean isComplete() {
      return this.getElapsedFraction() >= 1.0;
   }

   public double getCurrentValue() {
      return this.currentValue;
   }

   public boolean shouldKeepCurrentTarget(boolean enabled, double amount) {
      return enabled && amount == this.getTargetValue();
   }

   public AnimationModel setStartTime(long inputStartTime) {
      this.startTime = inputStartTime;
      return this;
   }

   public void setValue(double inputPreviousValue) {
      this.startTime = 0L;
      this.duration = 1.0;
      this.fromValue = inputPreviousValue;
      this.toValue = inputPreviousValue;
      this.currentValue = inputPreviousValue;
      this.previousValue = inputPreviousValue;
      this.onComplete = null;
   }

   public AnimationModel setToValue(double inputToValue) {
      this.toValue = inputToValue;
      return this;
   }

   public double getTargetValue() {
      return this.toValue;
   }

   public AnimationModel setPreviousValue(double inputPreviousValue) {
      this.previousValue = inputPreviousValue;
      return this;
   }

   public AnimationModel animateEasing(double inputToValue, double delta, EasingFunction inputEasingFunction) {
      return this.animate(inputToValue, delta, inputEasingFunction, true);
   }

   public AnimationModel setDuration(double inputDuration) {
      this.duration = inputDuration;
      return this;
   }

   public AnimationModel setFromValue(double inputFromValue) {
      this.fromValue = inputFromValue;
      return this;
   }

   public double getDuration() {
      return this.duration;
   }

   public boolean isDebugLoggingEnabled() {
      return this.debugLoggingEnabled;
   }

   public AnimationModel animateLinear(double inputToValue, double delta) {
      return this.animate(inputToValue, delta, EasingFunctions.linear, true);
   }

   public AnimationModel setEasing(EasingFunction inputEasingFunction) {
      this.easingFunction = inputEasingFunction;
      return this;
   }

   public AnimationModel animateLinear(double inputToValue, double delta, boolean enabled) {
      return this.animate(inputToValue, delta, EasingFunctions.linear, enabled);
   }

   public boolean isAnimating() {
      return !this.isComplete();
   }

   public AnimationModel setDebugLoggingEnabled(boolean enabled) {
      this.debugLoggingEnabled = enabled;
      return this;
   }

   public AnimationModel setOnFinish(Runnable runnable) {
      this.onComplete = runnable;
      return this;
   }

   public double lerp(double inputAmount, double delta, double amount) {
      return inputAmount + (delta - inputAmount) * amount;
   }

   public float getPreviousFloat() {
      return (float)this.getPreviousValue();
   }

   public double getPreviousValue() {
      return this.previousValue;
   }

   public double getFromValue() {
      return this.fromValue;
   }

   public EasingFunction getEasing() {
      return this.easingFunction;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public double getElapsedFraction() {
      return (StopwatchTimer.getElapsedMillis() - this.getStartTime()) / this.getDuration();
   }

   public AnimationModel setCurrentValue(double inputCurrentValue) {
      this.currentValue = inputCurrentValue;
      return this;
   }

   public float getValue() {
      return (float)this.getCurrentValue();
   }

   public Runnable getOnFinish() {
      return this.onComplete;
   }
}
