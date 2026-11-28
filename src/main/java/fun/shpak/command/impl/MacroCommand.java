package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fun.shpak.command.Command;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.setting.KeybindSetting;
import fun.shpak.macro.MacroBinding;
import java.lang.reflect.Field;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.command.CommandSource;
import org.lwjgl.glfw.GLFW;

public class MacroCommand extends Command {

   public MacroCommand() {
      super("macro", "mac");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.then(
                  this.literal("add")
                     .then(
                        this.argument("кнопка", StringArgumentType.word())
                           .suggests((commandContext, suggestionsBuilder) -> suggestKeyNames(suggestionsBuilder))
                           .then(this.argument("сообщение", StringArgumentType.greedyString()).executes(inputCommandContext -> {
                              this.createMacro((String)inputCommandContext.getArgument("кнопка", String.class), (String)inputCommandContext.getArgument("сообщение", String.class));
                              return 1;
                           }))
                     )
               ))
               .then(
                  this.literal("remove")
                     .then(this.argument("кнопка", StringArgumentType.word()).suggests((firstCommandContext, inputSuggestionsBuilder) -> suggestMacroNames(inputSuggestionsBuilder)).executes(secondCommandContext -> {
                        this.removeMacro((String)secondCommandContext.getArgument("кнопка", String.class));
                        return 1;
                     }))
               ))
            .then(this.literal("list").executes(thirdCommandContext -> {
               this.listMacros();
               return 1;
            })))
         .then(this.literal("clear").executes(fourthCommandContext -> {
            if (Shpak.INSTANCE.macroManager.isEmpty()) {
               ChatUtil.sendMessage("Список макросов пуст!");
            } else {
               Shpak.INSTANCE.macroManager.clearMacros();
               ChatUtil.sendMessage("Все макросы удалены!");
            }

            return 1;
         }));
   }

   public static CompletableFuture<Suggestions> suggestMacroNames(SuggestionsBuilder suggestionsBuilder) {
      String remaining = suggestionsBuilder.getRemaining().toUpperCase(Locale.ROOT);
      Shpak.INSTANCE.macroManager.getMacroNames().stream().filter(inputText -> inputText.toUpperCase(Locale.ROOT).startsWith(remaining)).forEach(suggestionsBuilder::suggest);
      return suggestionsBuilder.buildFuture();
   }

   public void removeMacro(String inputText) {
      if (Shpak.INSTANCE.macroManager.isEmpty()) {
         ChatUtil.sendMessage("Список макросов пуст!");
      } else {
         fun.shpak.macro.MacroBinding macro = Shpak.INSTANCE.macroManager.getMacro(inputText);
         if (macro == null) {
            ChatUtil.sendMessage("На кнопке " + inputText.toUpperCase(Locale.ROOT) + " нет макроса!");
         } else {
            Shpak.INSTANCE.macroManager.removeMacro(macro);
            ChatUtil.sendMessage("Макрос с кнопки " + macro.getName() + " удалён!");
         }
      }
   }

   public static int getKeyCode(String text) {
      try {
         Field field = GLFW.class.getField("GLFW_KEY_" + text);
         return field.getInt(null);
      } catch (ReflectiveOperationException exception) {
         return -1;
      }
   }

   public static CompletableFuture<Suggestions> suggestKeyNames(SuggestionsBuilder suggestionsBuilder) {
      String remaining = suggestionsBuilder.getRemaining().toUpperCase(Locale.ROOT);

      for (Field field : GLFW.class.getDeclaredFields()) {
         String computedName = field.getName();
         if (computedName.startsWith("GLFW_KEY_")) {
            String length = computedName.substring("GLFW_KEY_".length());
            if (!length.equals("UNKNOWN") && !length.equals("LAST") && length.startsWith(remaining)) {
               suggestionsBuilder.suggest(length);
            }
         }
      }

      return suggestionsBuilder.buildFuture();
   }

   public void listMacros() {
      if (Shpak.INSTANCE.macroManager.isEmpty()) {
         ChatUtil.sendMessage("Список макросов пуст!");
      } else {
         ChatUtil.sendMessage("Макросы:");

         for (fun.shpak.macro.MacroBinding macroBinding : Shpak.INSTANCE.macroManager.getMacros()) {
            ChatUtil.sendMessage(macroBinding.getName() + " → " + macroBinding.getCommand());
         }
      }
   }

   public void createMacro(String inputText, String inputName) {
      String computedText = inputText.toUpperCase(Locale.ROOT);
      if (inputName.isBlank()) {
         ChatUtil.sendMessage("Сообщение макроса не может быть пустым!");
      } else if (Shpak.INSTANCE.macroManager.getMacro(computedText) != null) {
         ChatUtil.sendMessage("На кнопке " + computedText + " уже есть макрос!");
      } else {
         int keyCode = getKeyCode(computedText);
         if (keyCode == -1) {
            ChatUtil.sendMessage("Неизвестная кнопка: " + computedText);
         } else {
            Shpak.INSTANCE.macroManager.addMacro(new fun.shpak.macro.MacroBinding(computedText, inputName, new fun.shpak.setting.KeybindSetting("bind", keyCode)));
            ChatUtil.sendMessage("Макрос на кнопку " + computedText + " добавлен!");
         }
      }
   }
}
