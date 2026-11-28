package fun.shpak.macro;
import fun.shpak.util.system.*;

public class MacroBinding {
   public String name;
   public String command;
   public fun.shpak.setting.KeybindSetting keybindSetting;

   public MacroBinding(String inputName, String name, fun.shpak.setting.KeybindSetting inputKeybindSetting) {
      this.name = inputName;
      this.command = name;
      this.keybindSetting = inputKeybindSetting;
   }

   public String getName() {
      return this.name;
   }

   public String getCommand() {
      return this.command;
   }

   public fun.shpak.setting.KeybindSetting getKeybind() {
      return this.keybindSetting;
   }
}
