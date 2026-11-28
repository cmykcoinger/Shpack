package fun.shpak.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import fun.shpak.core.Shpak;
import fun.shpak.lang.Language;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.Setting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.setting.RangeSetting;
import fun.shpak.util.player.NotificationData;
import fun.shpak.util.render.DraggableElement;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.config.ConfigFileNames;
import fun.shpak.util.system.InterfaceElementRegistry;
import fun.shpak.setting.KeybindSetting;
import fun.shpak.setting.TextSetting;
import fun.shpak.macro.MacroBinding;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;

public class ConfigManager {

   public final Gson gson = new GsonBuilder().setPrettyPrinting().create();
   public String configName = "default";

   public ConfigManager() {
      this.reloadConfiguration();
      Runtime.getRuntime().addShutdownHook(new Thread(this::saveAll));
   }

   public synchronized void saveConfig() throws Exception {
      this.loadConfig(this.configName);
   }

   public File getLegacyGlobalsFile() {
      return new File(Shpak.INSTANCE.mainDir, "globals.wonder");
   }

   public JsonObject readJson(File file) throws Exception {
      try (
         InputStream inputStream = Files.newInputStream(file.toPath());
         InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
      ) {
         return JsonParser.parseReader(reader).getAsJsonObject();
      }
   }

   public void writeJson(File file, JsonObject jsonObject) throws Exception {
      try (OutputStreamWriter outputStreamWriter = new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8)) {
         outputStreamWriter.write(this.gson.toJson(jsonObject));
      }
   }

   public void reloadConfiguration() {
      try {
         this.loadGlobalConfig();
         this.deleteConfig(this.configName);
      } catch (Exception exception) {
         ClientLogger.logWarn("Конфиг не загружен, клиент стартует с настройками по умолчанию", exception);
      }
   }

   public void saveGlobalConfig() throws Exception {
      JsonObject jsonObject = new JsonObject();
      jsonObject.add("version", new JsonPrimitive(2));
      jsonObject.add("config", new JsonPrimitive(this.configName));
      jsonObject.add("language", new JsonPrimitive(Shpak.INSTANCE.languageManager.getCurrentLanguage().name()));
      JsonArray jsonArray = new JsonArray();
      Shpak.INSTANCE.friendStorage.getFriendNames().forEach(jsonArray::add);
      jsonObject.add("friends", jsonArray);
      JsonArray computedJsonArray = new JsonArray();
      Shpak.INSTANCE.staffStorage.getStaffNames().forEach(computedJsonArray::add);
      jsonObject.add("staffs", computedJsonArray);
      JsonArray firstJsonArray = new JsonArray();
      Shpak.INSTANCE.macroManager.getMacros().forEach(macroBinding -> {
         JsonObject json = new JsonObject();
         json.addProperty("name", macroBinding.getName());
         json.addProperty("command", macroBinding.getCommand());
         json.addProperty("key", macroBinding.getKeybind().getKeyCode());
         firstJsonArray.add(json);
      });
      jsonObject.add("macros", firstJsonArray);
      this.writeJson(this.getDefaultConfigFile(), jsonObject);
   }

   public File getConfigFile(String text) {
      return new File(Shpak.INSTANCE.configsDir, fun.shpak.config.ConfigFileNames.resolvePath(text) + ".shpak");
   }

   public File resolveConfigFile(File file, File inputFile) {
      return !file.exists() && inputFile.exists() ? inputFile : file;
   }

   public JsonObject serializeElements() {
      return new JsonObject();
   }

   public JsonObject serializeDraggableElements() {
      JsonObject jsonObject = new JsonObject();

      for (DraggableElement draggableElement : InterfaceElementRegistry.draggableElementMap.values()) {
         JsonObject jsonObject2 = new JsonObject();
         jsonObject2.add("x", new JsonPrimitive(draggableElement.getX()));
         jsonObject2.add("y", new JsonPrimitive(draggableElement.getY()));
         jsonObject2.add("scale", new JsonPrimitive(draggableElement.getScale()));
         jsonObject.add(draggableElement.getName(), jsonObject2);
      }

      return jsonObject;
   }

   public synchronized void loadConfig(String text) throws Exception {
      JsonObject jsonObject = new JsonObject();
      jsonObject.add("version", new JsonPrimitive(2));
      jsonObject.add("name", new JsonPrimitive(fun.shpak.config.ConfigFileNames.resolvePath(text)));
      jsonObject.add("modules", this.serializeModules());
      jsonObject.add("hud", this.serializeElements());
      jsonObject.add("draggables", this.serializeDraggableElements());
      this.writeJson(this.getConfigFile(text), jsonObject);
      this.configName = fun.shpak.config.ConfigFileNames.resolvePath(text);
   }

   public JsonObject serializeModules() {
      JsonObject result = new JsonObject();
      ObjectListIterator iterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

      while (iterator.hasNext()) {
         Module module = (Module)iterator.next();

         try {
            JsonObject json = new JsonObject();
            json.add("toggled", new JsonPrimitive(module.isEnabled()));
            json.add("bind", new JsonPrimitive(module.getKey()));
            JsonObject computedJson = new JsonObject();

            for (Setting setting : module.getSettings()) {
               try {
                  switch (setting) {
                     case BooleanSetting booleanSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(booleanSetting.get()));
                        break;
                     case SliderSetting sliderSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(sliderSetting.getNumberValue().floatValue()));
                        break;
                     case fun.shpak.setting.SingleModeSetting singleModeSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(singleModeSetting.getCurrentMode()));
                        break;
                     case fun.shpak.setting.TextSetting textSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(textSetting.getValue()));
                        break;
                     case fun.shpak.setting.KeybindSetting keybindSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(keybindSetting.getKeyCode()));
                        break;
                     case fun.shpak.setting.ColorSetting colorSetting:
                        computedJson.add(setting.getName(), new JsonPrimitive(colorSetting.getRawColor()));
                        break;
                     case fun.shpak.setting.RangeSetting rangeSetting:
                        JsonObject firstJson = new JsonObject();
                        firstJson.add("from", new JsonPrimitive(rangeSetting.getLowerValue()));
                        firstJson.add("to", new JsonPrimitive(rangeSetting.getUpperValue()));
                        computedJson.add(rangeSetting.getName(), firstJson);
                        break;
                     case fun.shpak.setting.MultiToggleSetting multiToggleSetting:
                        JsonObject secondJson = new JsonObject();

                        for (BooleanSetting firstBooleanSetting : multiToggleSetting.getModes()) {
                           secondJson.add(firstBooleanSetting.getName(), new JsonPrimitive(firstBooleanSetting.get()));
                        }

                        computedJson.add(multiToggleSetting.getName(), secondJson);
                        continue;
                     default:
                  }
               } catch (Exception exception) {
                  ClientLogger.logError("Настройка " + module.getName() + "." + setting.getName() + " не сохранена", exception);
               }
            }

            json.add("settings", computedJson);
            result.add(module.getName(), json);
         } catch (Exception firstException) {
            ClientLogger.logError("Модуль " + module.getName() + " не сохранён в конфиг", firstException);
         }
      }

      return result;
   }

   public void loadLanguage(JsonObject json) {
      if (json.has("language")) {
         try {
            Shpak.INSTANCE.languageManager.setLanguage(Language.valueOf(json.get("language").getAsString()));
         } catch (Exception exception) {
            ClientLogger.logError("Язык из конфига не распознан, оставлен текущий", exception);
         }
      }
   }

   public void deserializeModules(JsonObject json) {
      LinkedHashMap<Module, Boolean> entries = new LinkedHashMap<>();
      ObjectListIterator iterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

      while (iterator.hasNext()) {
         Module module = (Module)iterator.next();

         try {
            JsonObject computedName = json.has(module.getName())
               ? json.get(module.getName()).getAsJsonObject()
               : (module.getName().equals("Interface") && json.has("Sadnes") ? json.get("Sadnes").getAsJsonObject() : null);
            int index = computedName != null && computedName.has("toggled") && computedName.get("toggled").getAsBoolean() ? 1 : 0;
            entries.put(module, Boolean.valueOf((((index) & 1) != 0)));
            if (module.isEnabled()) {
               module.setState(false);
            }
         } catch (Exception exception) {
            ClientLogger.logError("Состояние модуля " + module.getName() + " не прочитано, модуль выключен", exception);
         }
      }

      iterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

      while (iterator.hasNext()) {
         Module computedModule = (Module)iterator.next();

         try {
            String firstName = json.has(computedModule.getName()) ? computedModule.getName() : (computedModule.getName().equals("Interface") && json.has("Sadnes") ? "Sadnes" : null);
            if (firstName != null) {
               JsonObject asJsonObject = json.get(firstName).getAsJsonObject();
               if (asJsonObject.has("bind")) {
                  computedModule.setKey(asJsonObject.get("bind").getAsInt());
               }

               if (asJsonObject.has("settings")) {
                  JsonObject computedAsJsonObject = asJsonObject.get("settings").getAsJsonObject();

                  for (Setting setting : computedModule.getSettings()) {
                     try {
                        JsonElement secondName = computedAsJsonObject.has(setting.getName())
                           ? computedAsJsonObject.get(setting.getName())
                           : (
                              setting.getName().equals("Стекло") && computedAsJsonObject.has("Эффект стекла")
                                 ? new JsonPrimitive(!"Выкл".equals(computedAsJsonObject.get("Эффект стекла").getAsString()))
                                 : null
                           );
                        if (secondName != null) {
                           switch (setting) {
                              case BooleanSetting booleanSetting:
                                 booleanSetting.set(secondName.getAsBoolean());
                                 break;
                              case SliderSetting sliderSetting:
                                 sliderSetting.setValue(secondName.getAsFloat());
                                 break;
                              case fun.shpak.setting.SingleModeSetting singleModeSetting:
                                 singleModeSetting.setMode(secondName.getAsString());
                                 break;
                              case fun.shpak.setting.TextSetting textSetting:
                                 textSetting.setText(secondName.getAsString());
                                 break;
                              case fun.shpak.setting.KeybindSetting keybindSetting:
                                 keybindSetting.setKeyCode(secondName.getAsInt());
                                 break;
                              case fun.shpak.setting.ColorSetting colorSetting:
                                 colorSetting.setColor(secondName.getAsInt());
                                 break;
                              case fun.shpak.setting.RangeSetting rangeSetting:
                                 JsonObject firstAsJsonObject = secondName.getAsJsonObject();
                                 if (firstAsJsonObject.has("from")) {
                                    rangeSetting.setLowerValue(firstAsJsonObject.get("from").getAsFloat());
                                 }

                                 if (firstAsJsonObject.has("to")) {
                                    rangeSetting.setUpperValue(firstAsJsonObject.get("to").getAsFloat());
                                 }
                                 break;
                              case fun.shpak.setting.MultiToggleSetting multiToggleSetting:
                                 JsonObject secondAsJsonObject = secondName.getAsJsonObject();

                                 for (BooleanSetting firstBooleanSetting : multiToggleSetting.getModes()) {
                                    if (secondAsJsonObject.has(firstBooleanSetting.getName())) {
                                       firstBooleanSetting.set(secondAsJsonObject.get(firstBooleanSetting.getName()).getAsBoolean());
                                    }
                                 }
                                 continue;
                              default:
                           }
                        }
                     } catch (Exception firstException) {
                        ClientLogger.logError("Настройка " + computedModule.getName() + "." + setting.getName() + " не загружена, оставлено значение по умолчанию", firstException);
                     }
                  }
               }
            }
         } catch (Exception secondException) {
            ClientLogger.logError("Модуль " + computedModule.getName() + " не загружен из конфига", secondException);
         }
      }

      for (Entry<Module, Boolean> entry : entries.entrySet()) {
         try {
            ((Module)entry.getKey()).setState((Boolean)entry.getValue());
         } catch (Exception thirdException) {
            ClientLogger.logWarn("Модуль " + ((Module)entry.getKey()).getName() + " не переключился при загрузке конфига", thirdException);
         }
      }
   }

   public File getDefaultConfigFile() {
      return new File(Shpak.INSTANCE.mainDir, "globals.shpak");
   }

   public static List<String> getConfigNames() {
      File file = Shpak.INSTANCE.configsDir;
      if (file != null && file.isDirectory()) {
         File[] fileArray = file.listFiles((inputFile, text) -> {
            String computedText = text.toLowerCase();
            return computedText.endsWith(".shpak") || computedText.endsWith(".wonder");
         });
         return fileArray == null ? List.of() : Arrays.stream(fileArray).map(File::getName).map(fun.shpak.config.ConfigFileNames::stripExtension).distinct().sorted().toList();
      } else {
         return List.of();
      }
   }

   public void deserializeElements(JsonObject json) {
   }

   public File getLegacyConfigFile(String text) {
      return new File(Shpak.INSTANCE.configsDir, fun.shpak.config.ConfigFileNames.resolvePath(text) + ".wonder");
   }

   public synchronized boolean deleteConfig(String text) throws Exception {
      File file = this.resolveConfigFile(this.getConfigFile(text), this.getLegacyConfigFile(text));
      if (!file.exists()) {
         return false;
      }

      JsonObject jsonObject = this.readJson(file);
      this.loadLanguage(jsonObject);
      if (jsonObject.has("modules")) {
         this.deserializeModules(jsonObject.get("modules").getAsJsonObject());
      }

      if (jsonObject.has("hud")) {
         this.deserializeElements(jsonObject.get("hud").getAsJsonObject());
      }

      if (jsonObject.has("draggables")) {
         this.deserializeDraggableElements(jsonObject.get("draggables").getAsJsonObject());
      }

      this.configName = fun.shpak.config.ConfigFileNames.resolvePath(text);
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient.player != null && minecraftClient.world != null && InterfaceModule.isArmorHudEnabled()) {
         NotificationData.notifyInfo("Config " + this.configName + " Loaded");
      }

      return true;
   }

   public void loadGlobalConfig() throws Exception {
      File defaultConfigFile = this.resolveConfigFile(this.getDefaultConfigFile(), this.getLegacyGlobalsFile());
      if (defaultConfigFile.exists()) {
         JsonObject json = this.readJson(defaultConfigFile);
         if (json.has("config")) {
            this.configName = fun.shpak.config.ConfigFileNames.resolvePath(json.get("config").getAsString());
         }

         this.loadLanguage(json);
         if (json.has("friends")) {
            for (JsonElement element : json.get("friends").getAsJsonArray()) {
               if (!Shpak.INSTANCE.friendStorage.isFriend(element.getAsString())) {
                  Shpak.INSTANCE.friendStorage.add(element.getAsString());
               }
            }
         }

         if (json.has("staffs")) {
            for (JsonElement firstElement : json.get("staffs").getAsJsonArray()) {
               if (!Shpak.INSTANCE.staffStorage.contains(firstElement.getAsString())) {
                  Shpak.INSTANCE.staffStorage.add(firstElement.getAsString());
               }
            }
         }

         if (json.has("macros")) {
            for (JsonElement secondElement : json.get("macros").getAsJsonArray()) {
               try {
                  String text;
                  String firstName;
                  int keyCode;
                  if (secondElement.isJsonObject()) {
                     JsonObject asJsonObject = secondElement.getAsJsonObject();
                     text = asJsonObject.has("name") ? asJsonObject.get("name").getAsString() : "";
                     firstName = asJsonObject.has("command") ? asJsonObject.get("command").getAsString() : "";
                     keyCode = asJsonObject.has("key") ? asJsonObject.get("key").getAsInt() : -1;
                  } else {
                     String[] asString = secondElement.getAsString().split(":", 3);
                     if (asString.length < 3) {
                        continue;
                     }

                     text = asString[0];
                     firstName = asString[1];
                     keyCode = Integer.parseInt(asString[2]);
                  }

                  if (!text.isBlank() && Shpak.INSTANCE.macroManager.getMacro(text) == null) {
                     Shpak.INSTANCE.macroManager.addMacro(new fun.shpak.macro.MacroBinding(text, firstName, new fun.shpak.setting.KeybindSetting("bind", keyCode)));
                  }
               } catch (Exception exception) {
                  ClientLogger.logError("Макрос из конфига пропущен", exception);
               }
            }
         }
      }
   }

   public synchronized void saveAll() {
      try {
         this.saveGlobalConfig();
         this.saveConfig();
      } catch (Exception exception) {
         ClientLogger.logWarn("Конфиг не сохранён, изменения этой сессии потеряны", exception);
      }
   }

   public void deserializeDraggableElements(JsonObject json) {
      for (String text : json.keySet()) {
         DraggableElement draggableElement = InterfaceElementRegistry.draggableElementMap.get(text);
         if (draggableElement == null && text.startsWith("Sadnes.")) {
            draggableElement = InterfaceElementRegistry.draggableElementMap.get("Interface." + text.substring("Sadnes.".length()));
         }

         if (draggableElement != null) {
            JsonObject asJsonObject = json.get(text).getAsJsonObject();
            if (asJsonObject.has("x")) {
               draggableElement.setX(asJsonObject.get("x").getAsFloat());
            }

            if (asJsonObject.has("y")) {
               draggableElement.setY(asJsonObject.get("y").getAsFloat());
            }

            if (asJsonObject.has("scale")) {
               draggableElement.setScale(Math.clamp(asJsonObject.get("scale").getAsFloat(), 0.5F, 2.0F));
            }
         }
      }
   }
}
