package fun.shpak.util.system;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.shpak.core.Shpak;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class ThemeConfigManager {
   public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final List<ThemeConfigEntry> elements = new ArrayList<>();

   public static int customColor = -7620097;
   public static boolean loaded;

   public static void saveTheme() {
      File file = getThemeConfigFile();
      if (file != null) {
         try {
            JsonObject json = new JsonObject();
            json.add("current", colorsToJsonArray(ThemeColorRegistry.getAllThemeColors()));
            json.addProperty("custom", customColor);
            JsonArray jsonArray = new JsonArray();

            for (ThemeConfigEntry themeConfigEntry : elements) {
               JsonObject computedJson = new JsonObject();
               computedJson.addProperty("name", themeConfigEntry.getDisplayName());
               computedJson.add("colors", colorsToJsonArray(themeConfigEntry.getPaletteColors()));
               jsonArray.add(computedJson);
            }

            json.add("presets", jsonArray);
            File parentFile = file.getParentFile();
            if (parentFile != null) {
               parentFile.mkdirs();
            }

            Files.writeString(file.toPath(), GSON.toJson(json), StandardCharsets.UTF_8);
         } catch (Exception exception) {
         }
      }
   }

   public static void loadTheme() {
      File file = getThemeConfigFile();
      if (file != null) {
         loaded = true;
         File parentFile = new File(file.getParentFile(), "clickgui2_theme.json");
         if (!file.isFile() && parentFile.isFile()) {
            parentFile.renameTo(file);
         }

         if (file.isFile()) {
            try {
               JsonObject string = JsonParser.parseString(Files.readString(file.toPath(), StandardCharsets.UTF_8)).getAsJsonObject();
               elements.clear();
               if (string.has("presets")) {
                  for (JsonElement element : string.getAsJsonArray("presets")) {
                     JsonObject asJsonObject = element.getAsJsonObject();
                     elements.add(new ThemeConfigEntry(asJsonObject.get("name").getAsString(), jsonArrayToColors(asJsonObject.getAsJsonArray("colors")), null, -1, true));
                  }
               }

               if (string.has("custom")) {
                  customColor = string.get("custom").getAsInt() | 0xFF000000;
               }

               if (string.has("current")) {
                  ThemeColorRegistry.applyTheme(new ThemeConfigEntry("Saved", jsonArrayToColors(string.getAsJsonArray("current")), null, -1, false));
               }
            } catch (Exception exception) {
            }
         }
      }
   }

   public static List<ThemeConfigEntry> getCustomThemes() {
      return elements;
   }

   public static void loadIfNeeded() {
      if (!loaded) {
         loadTheme();
      }
   }

   public static JsonArray colorsToJsonArray(int[] intValues) {
      JsonArray jsonArray = new JsonArray();

      for (int count2 : intValues) {
         jsonArray.add(count2);
      }

      return jsonArray;
   }

   public static void setCustomColor(int count) {
      customColor = count | 0xFF000000;
   }

   public static File getThemeConfigFile() {
      File file = Shpak.INSTANCE != null ? Shpak.INSTANCE.mainDir : null;
      return file == null ? null : new File(file, "clickgui_theme.json");
   }

   public static int getColor() {
      loadIfNeeded();
      return customColor;
   }

   public static int[] jsonArrayToColors(JsonArray jsonArray) {
      int[] result = new int[ThemePalette.values().length];

      for (int index = 0; index < result.length && index < jsonArray.size(); index++) {
         result[index] = jsonArray.get(index).getAsInt();
      }

      return result;
   }
}
