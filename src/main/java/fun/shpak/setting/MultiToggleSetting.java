package fun.shpak.setting;

import java.util.List;
import java.util.function.Supplier;

public class MultiToggleSetting extends Setting {
   public List<BooleanSetting> modes;

   public MultiToggleSetting(String name, BooleanSetting... settings) {
      super(name);
      this.modes = List.of(settings);
   }

   public fun.shpak.setting.MultiToggleSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public void set(String name, boolean enabled) {
      this.getMode(name).set(enabled);
   }

   public fun.shpak.setting.MultiToggleSetting create(String name, BooleanSetting... settings) {
      return new fun.shpak.setting.MultiToggleSetting(name, settings);
   }

   public BooleanSetting getMode(String text) {
      for (BooleanSetting mode : this.modes) {
         if (mode.getName().equalsIgnoreCase(text)) {
            return mode;
         }
      }

      throw new NullPointerException("Unknown list setting entry: " + text);
   }

   public void setModes(List<BooleanSetting> list) {
      this.modes = list;
   }

   public boolean get(String name) {
      return this.getMode(name).get();
   }

   public List<BooleanSetting> getModes() {
      return this.modes;
   }
}
