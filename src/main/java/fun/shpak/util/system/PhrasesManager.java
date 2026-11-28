package fun.shpak.util.system;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.shpak.core.Shpak;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class PhrasesManager {

   public static String PRICE_LABEL = "Цена";
   public static List<String> AUTH_COMMANDS = List.of("Зарегистрируйтесь", "/reg", "/register");
   public static List<String> AUTH_PROMPT_MARKERS = List.of("Авторизуйтесь", "Войдите в игру", "/login");
   public static Pattern ACTION_BAR_PATTERN = Pattern.compile("(.*через )(\\d[\\d.,]*)( ?сек.*)");

   public static String readString(JsonObject json, String text, String inputText) {
      JsonElement element = json.get(text);
      return element != null && element.isJsonPrimitive() ? element.getAsString() : inputText;
   }

   public static List<String> readStringList(JsonObject json, String text, List<String> value) {
      JsonElement element = json.get(text);
      if (element != null && element.isJsonArray()) {
         JsonArray asJsonArray = element.getAsJsonArray();
         ArrayList size = new ArrayList(asJsonArray.size());

         for (JsonElement firstElement : asJsonArray) {
            if (firstElement.isJsonPrimitive()) {
               size.add(firstElement.getAsString());
            }
         }

         return size.isEmpty() ? value : List.copyOf(size);
      } else {
         return value;
      }
   }

   public static void loadPhrases() {
         File file = new File(Shpak.INSTANCE.mainDir, "phrases.json");
         if (!file.exists()) {
            return;
         }

         try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            JsonObject computedReader = JsonParser.parseReader(reader).getAsJsonObject();
            PRICE_LABEL = readString(computedReader, "priceMarker", PRICE_LABEL);
            AUTH_COMMANDS = readStringList(computedReader, "registerTriggers", AUTH_COMMANDS);
            AUTH_PROMPT_MARKERS = readStringList(computedReader, "loginTriggers", AUTH_PROMPT_MARKERS);
            ACTION_BAR_PATTERN = readPattern(computedReader, "actionBarCooldown", ACTION_BAR_PATTERN);
            ClientLogger.logInfo("Фразы сервера загружены из {}", "phrases.json");
         } catch (Exception exception) {
            ClientLogger.logError("Файл phrases.json не прочитан, используются встроенные фразы", exception);
         }
   }

   public static Pattern readPattern(JsonObject jsonObject, String text, Pattern pattern) {
      String name = readString(jsonObject, text, null);
      if (name == null) {
         return pattern;
      }

      try {
         return Pattern.compile(name);
      } catch (PatternSyntaxException patternSyntaxException) {
         ClientLogger.logError("Регулярка '" + text + "' в phrases.json некорректна, взята встроенная", patternSyntaxException);
         return pattern;
      }
   }
}
