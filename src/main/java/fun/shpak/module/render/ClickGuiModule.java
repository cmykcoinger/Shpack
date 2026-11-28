package fun.shpak.module.render;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.ui.ClickGuiScreen;
import fun.shpak.util.IMinecraft;

public class ClickGuiModule extends Module {
   public static final ClickGuiModule clickGuiModule = new ClickGuiModule();
   public final SliderSetting guiScaleSetting = new SliderSetting("Масштаб (%)", 90.0F, 50.0F, 120.0F, 5.0F);
   public final fun.shpak.setting.SingleModeSetting moduleBackgroundMode = new fun.shpak.setting.SingleModeSetting("Фон модулей", "Тема", "Тема", "Сплошной", "Оттенок");
   public final fun.shpak.setting.SingleModeSetting settingsStyleMode = new fun.shpak.setting.SingleModeSetting("Стиль настроек", "Новый", "Новый", "Старый");

   public ClickGuiModule() {
      super("ClickGui", "Меню настройки модулей клиента", Category.RENDER);
      this.setKey(344);
      this.addSettings(this.guiScaleSetting, this.moduleBackgroundMode, this.settingsStyleMode);
   }

   public SliderSetting getGuiScaleSetting() {
      return this.guiScaleSetting;
   }

   public boolean usesLegacySettingsStyle() {
      return this.settingsStyleMode.is("Старый");
   }

   public fun.shpak.setting.SingleModeSetting getModuleBackgroundMode() {
      return this.moduleBackgroundMode;
   }

   @Override
   public void setState(boolean state) {
   }

   @Override
   public void toggle() {
      if (IMinecraft.mc.currentScreen instanceof ClickGuiScreen clickGuiScreen) {
         clickGuiScreen.close();
      } else {
         IMinecraft.mc.setScreen(new ClickGuiScreen());
      }
   }
}
