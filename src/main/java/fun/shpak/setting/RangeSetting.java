package fun.shpak.setting;
import fun.shpak.util.math.*;

import fun.shpak.setting.Setting;
import java.util.function.Supplier;
import net.minecraft.util.math.MathHelper;

public class RangeSetting extends Setting {
   public float currentMin;
   public float currentMax;
   public final float min;
   public final float max;
   public final float step;

   public RangeSetting(String name, float defaultMin, float defaultMax, float min, float max, float step) {
      super(name);
      this.min = min;
      this.max = max;
      this.step = step;
      this.currentMin = MathHelper.clamp(defaultMin, min, max);
      this.currentMax = MathHelper.clamp(defaultMax, this.currentMin, max);
   }

   public boolean isInRange(float angle) {
      return angle >= this.currentMin && angle <= this.currentMax;
   }

   public float getMin() {
      return this.min;
   }

   public float getMax() {
      return this.max;
   }

   public float getStep() {
      return this.step;
   }

   public fun.shpak.setting.RangeSetting setVisibility(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public float getRandomValue() {
      return this.currentMin + (float)Math.random() * (this.currentMax - this.currentMin);
   }

   public void setLowerValue(float angle) {
      this.currentMin = MathHelper.clamp(angle, this.min, this.currentMax);
   }

   public float getLowerValue() {
      return this.currentMin;
   }

   public float getUpperValue() {
      return this.currentMax;
   }

   public void setUpperValue(float angle) {
      this.currentMax = MathHelper.clamp(angle, this.currentMin, this.max);
   }
}
