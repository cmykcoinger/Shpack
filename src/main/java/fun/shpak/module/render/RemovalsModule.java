package fun.shpak.module.render;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;

public class RemovalsModule extends Module {
   public static final RemovalsModule INSTANCE = new RemovalsModule();
   public final fun.shpak.setting.MultiToggleSetting removalsElementsSetting = new fun.shpak.setting.MultiToggleSetting(
      "Элементы",
      new BooleanSetting("Огонь", false),
      new BooleanSetting("Плохие эффекты", false),
      new BooleanSetting("Оверлей в блоке", false),
      new BooleanSetting("Частицы", false),
      new BooleanSetting("Погода", false),
      new BooleanSetting("Облака", false),
      new BooleanSetting("Блок-сущности", false),
      new BooleanSetting("Тени", false),
      new BooleanSetting("Анимацию тотема", false),
      new BooleanSetting("Иссушение на сердцах", false),
      new BooleanSetting("Тряска рук", false),
      new BooleanSetting("Свечение", false)
   );

   public RemovalsModule() {
      super("Removals", "Убирает выбранные элементы рендера", Category.RENDER);
      this.addSettings(this.removalsElementsSetting);
   }

   public boolean isOverlayRemoved() {
      return this.isFeatureRemoved("Анимацию тотема");
   }

   public boolean isFeatureRemoved(String inputName) {
      return this.isEnabled() && this.removalsElementsSetting.get(inputName);
   }

   public boolean isWeatherRemoved() {
      return this.isFeatureRemoved("Иссушение на сердцах");
   }

   public boolean isHandBobbingRemoved() {
      return this.isFeatureRemoved("Тряска рук");
   }

   public boolean isFogRemoved() {
      return this.isFeatureRemoved("Свечение");
   }
}
