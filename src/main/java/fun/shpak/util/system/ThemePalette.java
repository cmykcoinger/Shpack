package fun.shpak.util.system;

public enum ThemePalette {
   MAIN_CLIENT("Цвет клиента"),
   MAIN("Основной фон"),
   HEADER_RECT("Фон заголовков"),
   OUTLINE("Обводка"),
   FIELD("Активное поле"),
   FIELD_FIELD("Фон активного поля"),
   FIELD_INACTIVE("Неактивное поле"),
   TEXT("Текст"),
   TEXT_INACTIVE("Неактивный текст"),
   TOOLTIP("Текст подсказок"),
   SETTINGS_FIELD("Фон настроек"),
   SETTINGS_FIELD_ACTIV("Фон активных настроек"),
   SETTINGS_OUTLINE("Обводка настроек"),
   ICONS("Цвет иконок"),
   SEPARATOR("Цвет разделителя"),
   MODULE_VISUAL("Визуальные модули"),
   SLIDER("Полоса слайдера"),
   SLIDER_CIRCLE("Круг слайдера"),
   INDICATOR("Активный индикатор"),
   INDICATOR_INACTIVE("Неактивный индикатор"),
   WINDOW_MAIN("Фон окон"),
   WINDOW_INACTIVE("Фон неактивного окна"),
   WINDOW_TEXT("Текст окон"),
   WINDOW_ICON("Иконки окон"),
   WINDOW_OUTLINE("Обводка окон");

   public final String displayName;

   private ThemePalette(String name) {
      this.displayName = name;
   }

   public String getDisplayName() {
      return this.displayName;
   }
}
