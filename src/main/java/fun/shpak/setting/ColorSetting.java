package fun.shpak.setting;

import java.util.function.Supplier;

public class ColorSetting extends Setting {
   public int colorValue;

   public ColorSetting(String inputName, int count) {
      super(inputName);
      this.colorValue = count;
   }

   public fun.shpak.setting.ColorSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public int getColorValue() {
      return this.colorValue;
   }

   public int getRGB() {
      return this.colorValue & 16777215;
   }

   public float getAlpha() {
      return (this.colorValue >> 24 & 0xFF) / 255.0F;
   }

   public String getHex() {
      return String.format("#%06X", this.getRGB());
   }

   public int getRawColor() {
      return this.colorValue;
   }

   public void setColor(int count) {
      this.colorValue = count;
   }
}
