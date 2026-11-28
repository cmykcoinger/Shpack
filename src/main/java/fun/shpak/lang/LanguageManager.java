package fun.shpak.lang;

import fun.shpak.module.api.Category;
import java.util.HashMap;
import java.util.Map;

public class LanguageManager {
   public final Map<String, String> stringMap = new HashMap<>();
   public final Map<String, String> translations = new HashMap<>();
   public Language currentLanguage = Language.RUSSIAN;

   public LanguageManager() {
      this.initializeCoreTranslations();
      this.initializeModuleTranslations();
      this.initializeSettingTranslations();
   }

   public String translate(String result) {
      if (result != null && !result.isEmpty()) {
         return switch (this.currentLanguage) {
            case RUSSIAN -> result;
            case ENGLISH -> (String)this.stringMap.getOrDefault(result, this.formatEnglishFallback(result));
            case UKRAINIAN -> (String)this.translations.getOrDefault(result, this.formatUkrainianFallback(result));
         };
      } else {
         return result;
      }
   }

   public void initializeCoreTranslations() {
      this.addTranslation("Combat", "Combat", "Бій");
      this.addTranslation("Movement", "Movement", "Рух");
      this.addTranslation("Render", "Render", "Візуал");
      this.addTranslation("Misc", "Misc", "Різне");
      this.addTranslation("Player", "Player", "Гравець");
      this.addTranslation("Язык", "Language", "Мова");
      this.addTranslation("Русский", "Russian", "Російська");
      this.addTranslation("Английский", "English", "Англійська");
      this.addTranslation("Украинский", "Ukrainian", "Українська");
      this.addTranslation("Sprint", "Sprint", "Спринт");
      this.addTranslation("AutoTotem", "Auto Totem", "Авто тотем");
      this.addTranslation("BackTrack", "Back Track", "Бектрек");
      this.addTranslation("Задержка", "Delay", "Затримка");
      this.addTranslation("Максимальный отрыв", "Max Gap", "Максимальний відрив");
      this.addTranslation("Показывать бокс", "Show Box", "Показувати бокс");
      this.addTranslation("Interface", "Interface", "Інтерфейс");
      this.addTranslation("InventoryWalk", "Inventory Walk", "Хода з інвентарем");
      this.addTranslation("NoVignette", "No Vignette", "Без віньєтки");
      this.addTranslation("AirStuck", "Air Stuck", "Зависання в повітрі");
      this.addTranslation("Aura", "Aura", "Аура");
      this.addTranslation("ElytraBoost", "Elytra Boost", "Елітра буст");
      this.addTranslation("FullBright", "Full Bright", "Повна яскравість");
      this.addTranslation("ElytraSwap", "Elytra Swap", "Свап елітр");
      this.addTranslation("PlayerFakeLags", "Fake Lag", "Фейк лаг");
      this.addTranslation("ClientSounds", "Client Sounds", "Звуки клієнта");
      this.addTranslation("ServerHelper", "Server Helper", "Сервер Хелпер");
      this.addTranslation("KTLeave", "KT Leave", "КТ лів");
      this.addTranslation("NoClip", "No Clip", "Без кліпу");
      this.addTranslation("Particles", "Particles", "Частинки");
      this.addTranslation("ElytraMotion", "Elytra Motion", "Рух елітри");
      this.addTranslation("RPSpoofer", "RP Spoofer", "RP спуфер");
      this.addTranslation("AutoExplosion", "Auto Explosion", "Авто вибух");
      this.addTranslation("PacketCriticals", "Packet Criticals", "Пакетні кріти");
      this.addTranslation("EntityESP", "Entity ESP", "ESP сутностей");
      this.addTranslation("NoPush", "No Push", "Без штовхання");
      this.addTranslation("TPLoot", "TP Loot", "ТП лут");
      this.addTranslation("CutDetector", "Cut Detector", "Детектор кату");
      this.addTranslation("NoWeb", "No Web", "Без павутини");
      this.addTranslation("Removals", "Removals", "Видалення");
      this.addTranslation("HandUtil", "Hand Util", "Налаштування рук");
   }

   public void initializeSettingTranslations() {
      this.addTranslation("Зелья", "Potions", "Зілля");
      this.addTranslation("Таргет худ", "Target HUD", "Таргет HUD");
      this.addTranslation("Уведомления", "Notifications", "Сповіщення");
      this.addTranslation("Структуры", "Structures", "Структури");
      this.addTranslation("Стафф", "Staff", "Стаф");
      this.addTranslation("Сессия", "Session", "Сесія");
      this.addTranslation("КейСтроки", "Key Strokes", "Кейстроки");
      this.addTranslation("Информация", "Information", "Інформація");
      this.addTranslation("Обычный", "Default", "Звичайний");
      this.addTranslation("Красивый", "Fancy", "Гарний");
      this.addTranslation("Шейдер", "Shader", "Шейдер");
      this.addTranslation("Нитки", "Threads", "Нитки");
      this.addTranslation("Разлет", "Scatter", "Розліт");
      this.addTranslation("Падение", "Fall", "Падіння");
      this.addTranslation("Возвращаться", "Return", "Повертатися");
      this.addTranslation("Тепаться на спавн", "Teleport to Spawn", "Телепортуватись на спавн");
      this.addTranslation("Картинка 1", "Image 1", "Картинка 1");
      this.addTranslation("Картинка 2", "Image 2", "Картинка 2");
      this.addTranslation("Призраки", "Ghosts", "Привиди");
      this.addTranslation("Райдер", "Rider", "Райдер");
      this.addTranslation("Души", "Souls", "Души");
      this.addTranslation("Кристаллы", "Crystals", "Кристали");
      this.addTranslation("Коллизия", "Collision", "Колізія");
      this.addTranslation("Тест", "Test", "Тест");
      this.addTranslation("Дистанция атаки", "Attack Range", "Дистанція атаки");
      this.addTranslation("Только движение", "Only Movement", "Тільки рух");
      this.addTranslation("Только при Aura", "Only with Aura", "Тільки з Aura");
      this.addTranslation("Только с аурой", "Only with Aura", "Тільки з аурою");
      this.addTranslation("Правая рука X", "Right Hand X", "Права рука X");
      this.addTranslation("Правая рука Y", "Right Hand Y", "Права рука Y");
      this.addTranslation("Правая рука Z", "Right Hand Z", "Права рука Z");
      this.addTranslation("Левая рука X", "Left Hand X", "Ліва рука X");
      this.addTranslation("Левая рука Y", "Left Hand Y", "Ліва рука Y");
      this.addTranslation("Левая рука Z", "Left Hand Z", "Ліва рука Z");
      this.addTranslation("Авто-взлёт", "Auto Takeoff", "Авто зліт");
      this.addTranslation("Обходить Grim", "Bypass Grim", "Обходити Grim");
      this.addTranslation("Крылья", "Wings", "Крила");
      this.addTranslation("Крылья 2", "Wings 2", "Крила 2");
      this.addTranslation("Тряска рук", "Hand Sway", "Тряска рук");
      this.addTranslation("Скан", "Scan", "Скан");
      this.addTranslation("Scan2", "Scan 2", "Scan 2");
      this.addTranslation("Длительность скана", "Scan Duration", "Тривалість скану");
      this.addTranslation("Ширина скана", "Scan Width", "Ширина скану");
   }

   public void initializeModuleTranslations() {
      this.addTranslation("TargetESP", "Target ESP", "ESP цілі");
      this.addTranslation("BlockOverlay", "Block Overlay", "Підсвітка блоку");
      this.addTranslation("Скан", "Scan", "Скан");
      this.addTranslation("Scan2", "Scan 2", "Скан 2");
      this.addTranslation("Длительность скана", "Scan Duration", "Тривалість скану");
      this.addTranslation("Ширина скана", "Scan Width", "Ширина скану");
      this.addTranslation("CustomWorld", "Custom World", "Світ");
      this.addTranslation("CustomFOG", "Custom Fog", "Власний туман");
      this.addTranslation("Объёмный", "Volumetric", "Об'ємний");
      this.addTranslation("Дымка", "Haze", "Серпанок");
      this.addTranslation("Неон", "Neon", "Неон");
      this.addTranslation("Пепел", "Ash", "Попіл");
      this.addTranslation("Токсичный", "Toxic", "Токсичний");
      this.addTranslation("По режиму", "By Mode", "За режимом");
      this.addTranslation("Цвет тумана", "Fog Color", "Колір туману");
      this.addTranslation("Цвет свечения", "Glow Color", "Колір світіння");
      this.addTranslation("Плотность", "Density", "Щільність");
      this.addTranslation("Сила", "Strength", "Сила");
      this.addTranslation("Уровень", "Level", "Рівень");
      this.addTranslation("Толщина", "Thickness", "Товщина");
      this.addTranslation("Дальность", "Range", "Дальність");
      this.addTranslation("Отступ", "Offset", "Відступ");
      this.addTranslation("Туман на небе", "Sky Fog", "Туман на небі");
      this.addTranslation("Качество", "Quality", "Якість");
      this.addTranslation("Низкое", "Low", "Низька");
      this.addTranslation("Среднее", "Medium", "Середня");
      this.addTranslation("Высокое", "High", "Висока");
      this.addTranslation("Ультра", "Ultra", "Ультра");
      this.addTranslation("Уровень от игрока", "Level From Player", "Рівень від гравця");
      this.addTranslation("Убрать ванильный туман", "Hide Vanilla Fog", "Прибрати ванільний туман");
      this.addTranslation("Режим", "Mode", "Режим");
      this.addTranslation("Мод", "Mode", "Режим");
      this.addTranslation("Стиль", "Style", "Стиль");
      this.addTranslation("Стиль Таргет HUD", "Target HUD Style", "Стиль Таргет HUD");
      this.addTranslation("Классический", "Classic", "Класичний");
      this.addTranslation("Скорость", "Speed", "Швидкість");
      this.addTranslation("Скорость анимации", "Animation Speed", "Швидкість анімації");
      this.addTranslation("Скорость вращения", "Rotation Speed", "Швидкість обертання");
      this.addTranslation("Дистанция", "Distance", "Дистанція");
      this.addTranslation("Размер", "Size", "Розмір");
      this.addTranslation("Прозрачность", "Opacity", "Прозорість");
      this.addTranslation("Прозрачность фона", "Background Opacity", "Прозорість фону");
      this.addTranslation("Блюр", "Blur", "Блюр");
      this.addTranslation("Стекло", "Glass", "Скло");
      this.addTranslation("Эффект стекла", "Glass Effect", "Ефект скла");
      this.addTranslation("Стеклянный контур", "Glass Outline", "Скляний контур");
      this.addTranslation("Парящая тень", "Floating Shadow", "Тінь, що ширяє");
      this.addTranslation("Оптическая линза", "Optical Lens", "Оптична лінза");
      this.addTranslation("Контур темы", "Theme Outline", "Контур теми");
      this.addTranslation("Стекло + Тень", "Glass + Shadow", "Скло + Тінь");
      this.addTranslation("Максимальный", "Maximum", "Максимальний");
      this.addTranslation("Свечение", "Glow", "Світіння");
      this.addTranslation("Сила свечения", "Glow Strength", "Сила світіння");
      this.addTranslation("Сила анимации", "Animation Strength", "Сила анімації");
      this.addTranslation("Плавность", "Smoothness", "Плавність");
      this.addTranslation("Анимация", "Animation", "Анімація");
      this.addTranslation("Анимация крыльев", "Wing Animation", "Анімація крил");
      this.addTranslation("Анимация свинга", "Swing Animation", "Анімація свінгу");
      this.addTranslation("Плавная анимация", "Smooth Animation", "Плавна анімація");
      this.addTranslation("Тип частиц", "Particle Type", "Тип частинок");
      this.addTranslation("Количество", "Count", "Кількість");
      this.addTranslation("Приоритет", "Priority", "Пріоритет");
      this.addTranslation("Ротация", "Rotation", "Ротація");
      this.addTranslation("SpookyTime", "SpookyTime", "SpookyTime");
      this.addTranslation("SpookyNew", "SpookyNew", "SpookyNew");
      this.addTranslation("SpookyHuman", "SpookyHuman", "SpookyHuman");
      this.addTranslation("Neuro", "Neuro", "Neuro");
      this.addTranslation("Крит система", "Crit system", "Крит система");
      this.addTranslation("CombatConstructor", "CombatConstructor", "CombatConstructor");
      this.addTranslation("CombatConstructor2", "CombatConstructor2", "CombatConstructor2");
      this.addTranslation("Умные криты", "Smart crits", "Розумні криты");
      this.addTranslation("Обход", "Bypass", "Обхід");
      this.addTranslation("Сервер", "Server", "Сервер");
      this.addTranslation("После лута", "After Loot", "Після луту");
      this.addTranslation("Элементы", "Elements", "Елементи");
      this.addTranslation("Ватермарка", "Watermark", "Ватермарка");
      this.addTranslation("Броня", "Armor HUD", "Броня");
      this.addTranslation("Армор HUD", "Armor HUD", "Армор HUD");
      this.addTranslation("Аррай лист", "Array List", "Список модулів");
      this.addTranslation("Горячие клавиши", "Key Binds", "Гарячі клавіші");
   }

   public void addTranslation(String text, String name, String desc) {
      this.stringMap.put(text, name);
      this.translations.put(text, desc);
   }

   public Language getCurrentLanguage() {
      return this.currentLanguage;
   }

   public String formatEnglishFallback(String text) {
      return text.chars().allMatch(index -> index < 128) ? this.humanizeIdentifier(text) : text;
   }

   public String translateCategory(Category category) {
      return this.translate(category.getDisplayName());
   }

   public void cycleLanguage() {
      this.currentLanguage = this.currentLanguage.next();
   }

   public String humanizeIdentifier(String result) {
      if (result.indexOf(32) >= 0) {
         return result;
      }

      String name = result.replaceAll("([a-z])([A-Z])", "$1 $2");
      name = name.replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2");
      return name.trim();
   }

   public void setLanguage(Language language) {
      this.currentLanguage = language == null ? Language.RUSSIAN : language;
   }

   public String formatUkrainianFallback(String text) {
      if (this.translations.containsKey(text)) {
         return this.translations.get(text);
      } else {
         return text.chars().allMatch(index -> index < 128) ? this.humanizeIdentifier(text) : text;
      }
   }
}
