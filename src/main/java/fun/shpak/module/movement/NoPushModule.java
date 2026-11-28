package fun.shpak.module.movement;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;

public class NoPushModule extends Module {
   public static final NoPushModule INSTANCE = new NoPushModule();
   public fun.shpak.setting.MultiToggleSetting noPushMode = new fun.shpak.setting.MultiToggleSetting(
      "Коллизия", new BooleanSetting("Блоки", true), new BooleanSetting("Вода", false), new BooleanSetting("Удочик", true), new BooleanSetting("Игроки", true)
   );

   public NoPushModule() {
      super("NoPush", "Отключает коллизию", Category.MOVEMENT);
      this.addSettings(this.noPushMode);
   }

   public void setNoPushMode(fun.shpak.setting.MultiToggleSetting multiToggleSetting) {
      this.noPushMode = multiToggleSetting;
   }

   public fun.shpak.setting.MultiToggleSetting getNoPushMode() {
      return this.noPushMode;
   }
}
