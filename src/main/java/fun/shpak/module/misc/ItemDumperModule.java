package fun.shpak.module.misc;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.setting.KeybindSetting;
import fun.shpak.util.system.TextFormatParser;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.Text.Serialization;
import org.lwjgl.glfw.GLFW;

public class ItemDumperModule extends Module {
   public static final ItemDumperModule INSTANCE = new ItemDumperModule();
   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Кнопка дампа", -1);
   public final fun.shpak.setting.SingleModeSetting bufferFormatSetting = new fun.shpak.setting.SingleModeSetting("Формат в буфер", "Все форматы", "Все форматы", "Коды §", "Формат ${rgb}", "Чистый текст", "JSON");
   public final BooleanSetting saveToFileSetting = new BooleanSetting("Сохранять в файл", true);
   public final BooleanSetting printToChatSetting = new BooleanSetting("Выводить в чат", true);
   public static final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

   public ItemDumperModule() {
      super("ItemDumper", "Дампит полное имя предмета с градиентами, цветами и символами", Category.MISC);
      this.addSettings(this.keybindSetting, this.bufferFormatSetting, this.saveToFileSetting, this.printToChatSetting);
   }

   @Override
   public void onEnable() {
      this.dumpHeldItem();
      this.toggle();
      super.onEnable();
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.currentScreen == null && IMinecraft.mc.player != null) {
         if (event.getKeyCode() == this.keybindSetting.getKeyCode()) {
            this.dumpHeldItem();
         }
      }
   }

   public void dumpHeldItem() {
      if (IMinecraft.mc.player != null) {
         ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
         if (mainHandStack.isEmpty()) {
            mainHandStack = IMinecraft.mc.player.getOffHandStack();
         }

         if (mainHandStack.isEmpty()) {
            AlertTimer.showAlert("Возьмите предмет в руку!", null);
            AlertTimer.playSound("gui_boolean3_disable.wav");
         } else {
            String id = Registries.ITEM.getId(mainHandStack.getItem()).toString();
            Text computedName = mainHandStack.getName();
            String string = computedName.getString();
            String text = toLegacyFormattedString(computedName);
            String computedText = toRgbMarkupString(computedName);
            List entries = collectTextColors(computedName);
            StringBuilder builder = new StringBuilder("new int[]{");

            for (int index = 0; index < entries.size(); index++) {
               builder.append(entries.get(index));
               if (index < entries.size() - 1) {
                  builder.append(", ");
               }
            }

            builder.append("}");
            StringBuilder computedBuilder = new StringBuilder();
            computedBuilder.append("=== ITEM DUMP [").append(simpleDateFormat.format(new Date())).append("] ===\n");
            computedBuilder.append("ID: ").append(id).append(" (Count: ").append(mainHandStack.getCount()).append(")\n");
            computedBuilder.append("Чистое имя: ").append(string).append("\n");
            computedBuilder.append("Формат § (Minecraft): ").append(text).append("\n");
            computedBuilder.append("Формат ${rgb} (HUD/Sadnes): ").append(computedText).append("\n");
            computedBuilder.append("Массив цветов: ").append(builder).append("\n");
            LoreComponent loreComponent = (LoreComponent)mainHandStack.get(DataComponentTypes.LORE);
            if (loreComponent != null && !loreComponent.lines().isEmpty()) {
               computedBuilder.append("--- Lore ---\n");

               for (Text firstText : loreComponent.lines()) {
                  computedBuilder.append("  ").append(toLegacyFormattedString(firstText)).append("\n");
               }
            }

            computedBuilder.append("=========================================\n");

            this.copyToClipboard(switch (this.bufferFormatSetting.getCurrentMode()) {
               case "Коды §" -> text;
               case "Формат ${rgb}" -> computedText;
               case "Чистый текст" -> string;
               case "JSON" -> Serialization.toJsonString(computedName, IMinecraft.mc.world != null ? IMinecraft.mc.world.getRegistryManager() : null);
               default -> computedBuilder.toString();
            });
            if (this.saveToFileSetting.get()) {
               this.appendDumpToFile(computedBuilder.toString());
            }

            if (this.printToChatSetting.get()) {
               ChatUtil.sendMessage(Text.literal("§a[ItemDumper] §fПредмет: ").append(computedName.copy()));
               ChatUtil.sendMessage("§7§: §f" + text.replace("§", "&"));
               ChatUtil.sendMessage("§7${rgb}: §f" + computedText);
               ChatUtil.sendMessage("§a✔ Скопировано в буфер обмена!");
            }

            AlertTimer.showAlert(computedText + " " + TextFormatParser.resetColorTag() + "скопирован в буфер!", null);
            AlertTimer.playSound("gui_boolean3_enable.wav");
         }
      }
   }

   public void copyToClipboard(String text) {
      try {
         if (IMinecraft.mc.keyboard != null) {
            IMinecraft.mc.keyboard.setClipboard(text);
         } else if (IMinecraft.mc.getWindow() != null) {
            GLFW.glfwSetClipboardString(IMinecraft.mc.getWindow().getHandle(), text);
         }
      } catch (Throwable throwable) {
         try {
            GLFW.glfwSetClipboardString(IMinecraft.mc.getWindow().getHandle(), text);
         } catch (Throwable throwable2) {
            ClientLogger.logError("Дамп не скопирован в буфер обмена", throwable2);
         }
      }
   }

   public void appendDumpToFile(String text) {
      try {
         File file = Shpak.INSTANCE != null && Shpak.INSTANCE.mainDir != null ? Shpak.INSTANCE.mainDir : new File("C:\\readysrsClient", "client");
         if (!file.exists()) {
            file.mkdirs();
         }

         File computedFile = new File(file, "item_dumps.txt");

         try (PrintWriter printWriter = new PrintWriter(new FileWriter(computedFile, StandardCharsets.UTF_8, true))) {
            printWriter.println(text);
         }
      } catch (Throwable exception) {
         ClientLogger.logWarn("Дамп предметов не записан в файл", exception);
      }
   }

   public static String toLegacyFormattedString(Text text) {
      if (text == null) {
         return "";
      }

      StringBuilder builder = new StringBuilder();
      int[] intValues = new int[]{-1};
      text.visit((style, inputText) -> {
         if (style != null && style.getColor() != null) {
            int color = style.getColor().getRgb() & 16777215;
            if (color != intValues[0]) {
               builder.append("§#");
               String computedText = Integer.toHexString(color);

               for (int index = computedText.length(); index < 6; index++) {
                  builder.append('0');
               }

               builder.append(computedText);
               intValues[0] = color;
            }
         } else if (intValues[0] != -1) {
            builder.append("§r");
            intValues[0] = -1;
         }

         if (style != null) {
            if (style.isBold()) {
               builder.append("§l");
            }

            if (style.isItalic()) {
               builder.append("§o");
            }

            if (style.isUnderlined()) {
               builder.append("§n");
            }

            if (style.isStrikethrough()) {
               builder.append("§m");
            }

            if (style.isObfuscated()) {
               builder.append("§k");
            }
         }

         builder.append(inputText);
         return Optional.empty();
      }, Style.EMPTY);
      return builder.toString();
   }

   public static String toRgbMarkupString(Text text) {
      if (text == null) {
         return "";
      }

      StringBuilder builder = new StringBuilder();
      int[] intValues = new int[]{Integer.MIN_VALUE};
      text.asOrderedText().accept((index, style, inputIndex) -> {
         int color = style.getColor() == null ? 16777215 : style.getColor().getRgb() & 16777215;
         if (intValues[0] != color) {
            builder.append(TextFormatParser.rgbTag(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF));
            intValues[0] = color;
         }

         builder.appendCodePoint(inputIndex);
         return true;
      });
      return builder.isEmpty() ? text.getString() : builder.toString();
   }

   public static List<Integer> collectTextColors(Text text) {
      ArrayList result = new ArrayList();
      if (text == null) {
         return result;
      }

      text.asOrderedText().accept((index, style, inputIndex) -> {
         int color = style.getColor() == null ? 16777215 : style.getColor().getRgb() & 16777215;
         if (result.isEmpty() || (Integer)result.get(result.size() - 1) != color) {
            result.add(color);
         }

         return true;
      });
      return result;
   }
}
