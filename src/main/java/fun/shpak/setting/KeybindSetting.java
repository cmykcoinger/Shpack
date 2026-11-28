package fun.shpak.setting;
import fun.shpak.util.system.*;

import fun.shpak.setting.Setting;
import java.util.function.Supplier;

public class KeybindSetting extends Setting {
   public int keyCode;

   public KeybindSetting(String inputName, int count) {
      super(inputName);
      this.keyCode = count;
   }

   public fun.shpak.setting.KeybindSetting setVisibility(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public int getKeyCode() {
      return this.keyCode;
   }

   public void setKeyCode(int count) {
      this.keyCode = count;
   }
}
