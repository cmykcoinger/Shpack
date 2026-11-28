package fun.shpak.util.system;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.stream.IntStream;

public final class ThemeColorRegistry {
   public static final EnumMap<ThemePalette, ThemeDescriptor> cacheMap = new EnumMap<>(ThemePalette.class);
   public static int selectedPresetIndex = 0;

   static {
      for (ThemePalette themePalette : ThemePalette.values()) {
         cacheMap.put(themePalette, new ThemeColorRegistry$SimpleThemeDescriptor(themePalette.getDisplayName(), 0));
      }

      ThemeStyle themeStyle = ThemeStyle.DEFAULT_PRESET;
      applyTheme(new ThemeConfigEntry(themeStyle.getName(), themeStyle.getColors(), null, -1, false));
      ThemeConfigManager.loadTheme();
   }

   public static int getColor(ThemePalette themePalette) {
      ThemeConfigManager.loadIfNeeded();
      ThemeDescriptor desc = cacheMap.get(themePalette);
      return desc == null ? -1 : desc.getColor();
   }

   public static void reloadThemePresets() {
      ArrayList entries = new ArrayList();

      for (ThemeStyle themeStyle : ThemeStyle.values()) {
         entries.add(new ThemeConfigEntry(themeStyle.getName(), themeStyle.getColors(), null, themeStyle.getColorCount(), false));
      }

      entries.addAll(ThemeConfigManager.getCustomThemes());
      int[] intValues = Arrays.stream(ThemePalette.values()).mapToInt(ThemeColorRegistry::getColor).toArray();
      selectedPresetIndex = IntStream.range(0, entries.size())
         .filter(index -> Arrays.equals(intValues, ((ThemeConfigEntry)entries.get(index)).getPaletteColors()))
         .findFirst()
         .orElse(-1);
   }

   public static int[] getAllThemeColors() {
      int[] allThemeColors = new int[ThemePalette.values().length];

      for (int index = 0; index < allThemeColors.length; index++) {
         allThemeColors[index] = getColor(ThemePalette.values()[index]);
      }

      return allThemeColors;
   }

   public static int getRawColor(ThemePalette themePalette) {
      return ThemeStyle.MONOCHROME.getColors()[themePalette.ordinal()];
   }

   public static float getAlpha(ThemePalette themePalette) {
      return cacheMap.get(themePalette).getAlpha() / 255.0F;
   }

   public static int getSelectedPresetIndex() {
      return selectedPresetIndex;
   }

   public static void applyTheme(ThemeConfigEntry themeConfigEntry) {
      for (int index = 0; index < Math.min(themeConfigEntry.getPaletteColors().length, ThemePalette.values().length); index++) {
         cacheMap.get(ThemePalette.values()[index]).bind(themeConfigEntry.getPaletteColors()[index]);
      }
   }

   public static float getRawAlpha(ThemePalette themePalette) {
      return (getRawColor(themePalette) >>> 24) / 255.0F;
   }
}
