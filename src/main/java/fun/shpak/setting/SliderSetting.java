package fun.shpak.setting;

import java.util.function.Supplier;
import net.minecraft.util.math.MathHelper;

public class SliderSetting extends Setting {
   public float value;
   public final float min;
   public final float max;
   public final float step;
   public boolean integer;

   public SliderSetting(String inputName, float inputValue, float speed, float dist, float inputStep) {
      super(inputName);
      this.value = inputValue;
      this.min = speed;
      this.max = dist;
      this.step = inputStep;
   }

   public SliderSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public float getMax() {
      return this.max;
   }

   public float getStep() {
      return this.step;
   }

   public float getMin() {
      return this.min;
   }

   public void setInteger(boolean enabled) {
      this.integer = enabled;
   }

   public boolean isInteger() {
      return this.integer;
   }

   public float getValue() {
      return this.getNumberValue().floatValue();
   }

   public Number getNumberValue() {
      return MathHelper.clamp(this.value, this.getMin(), this.getMax());
   }

   public void setValue(float inputValue) {
      this.value = MathHelper.clamp(inputValue, this.getMin(), this.getMax());
   }
}
