package fun.shpak.util.system;

import fun.shpak.setting.Setting;
import java.util.function.Supplier;

public class ModeSettingHolder extends Setting {
   public ModeSettingHolder(String inputName) {
      super(inputName);
   }

   public ModeSettingHolder setVisibility(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }
}
