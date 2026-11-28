package fun.shpak.setting;

import java.util.function.Supplier;

public class BooleanSetting extends Setting {
   public boolean state;

   public BooleanSetting(String inputName, boolean enabled) {
      super(inputName);
      this.state = enabled;
   }

   public BooleanSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public static BooleanSetting create(String inputName, boolean enabled) {
      return new BooleanSetting(inputName, enabled);
   }

   public void set(boolean enabled) {
      this.state = enabled;
   }

   public boolean get() {
      return this.state;
   }
}
