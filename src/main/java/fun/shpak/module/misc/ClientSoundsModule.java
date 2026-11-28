package fun.shpak.module.misc;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;

public class ClientSoundsModule extends Module {
   public static final ClientSoundsModule INSTANCE = new ClientSoundsModule();
   public final fun.shpak.setting.SingleModeSetting soundModeSetting = new fun.shpak.setting.SingleModeSetting(
      "Режим", "Тип 1", "Тип 1", "Тип 2", "Тип 3", "Тип 4", "Тип 5", "Тип 6", "Тип 7", "Тип 8", "Тип 9", "Тип 10"
   );
   public final SliderSetting volumeSlider = new SliderSetting("Громкость", 50.0F, 1.0F, 100.0F, 0.5F);

   public ClientSoundsModule() {
      super("ClientSounds", "Добавляет звуки клиента", Category.MISC);
      this.addSettings(this.soundModeSetting, this.volumeSlider);
   }
}
