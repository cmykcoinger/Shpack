package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.config.ConfigManager;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.system.ClientLogger;
import java.io.File;
import java.util.List;
import net.minecraft.command.CommandSource;

public class ConfigCommand extends Command {
   public ConfigCommand() {
      super("config", "cfg");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.then(
                  this.literal("save").then(this.argument("config", StringArgumentType.word()).suggests((commandContext, suggestionsBuilder) -> {
                     ConfigManager.getConfigNames().forEach(suggestionsBuilder::suggest);
                     return suggestionsBuilder.buildFuture();
                  }).executes(inputCommandContext -> {
                     String argument = (String)inputCommandContext.getArgument("config", String.class);

                     try {
                        Shpak.INSTANCE.configManager.loadConfig(argument);
                        ChatUtil.sendMessage("Конфиг " + argument + " успешно сохранён!");
                     } catch (Exception exception) {
                        ChatUtil.sendMessage("Ошибка при сохранении конфига " + argument + "!");
                        ClientLogger.logWarn("Конфиг " + argument + " не сохранён", exception);
                     }

                     return 1;
                  }))
               ))
               .then(this.literal("load").then(this.argument("config", StringArgumentType.word()).suggests((firstCommandContext, inputSuggestionsBuilder) -> {
                  ConfigManager.getConfigNames().forEach(inputSuggestionsBuilder::suggest);
                  return inputSuggestionsBuilder.buildFuture();
               }).executes(secondCommandContext -> {
                  String computedArgument = (String)secondCommandContext.getArgument("config", String.class);

                  try {
                     if (Shpak.INSTANCE.configManager.deleteConfig(computedArgument)) {
                        ChatUtil.sendMessage("Конфиг " + computedArgument + " успешно загружен!");
                     } else {
                        ChatUtil.sendMessage("Конфиг " + computedArgument + " не найден!");
                     }
                  } catch (Exception firstException) {
                     ChatUtil.sendMessage("Ошибка при загрузке конфига " + computedArgument + "!");
                     ClientLogger.logWarn("Конфиг " + computedArgument + " не загружен", firstException);
                  }

                  return 1;
               }))))
            .then(this.literal("list").executes(thirdCommandContext -> {
               List configNames = ConfigManager.getConfigNames();
               if (configNames.isEmpty()) {
                  ChatUtil.sendMessage("Список конфигов пуст!");
               } else {
                  ChatUtil.sendMessage("Конфиги: " + String.join(", ", configNames));
               }

               return 1;
            })))
         .then(this.literal("dir").executes(fourthCommandContext -> {
            try {
               File file = Shpak.INSTANCE.configsDir;
               if (!file.exists()) {
                  file.mkdirs();
               }

               new ProcessBuilder("explorer.exe", file.getAbsolutePath()).start();
               ChatUtil.sendMessage("Папка с конфигами открыта!");
            } catch (Exception secondException) {
               ChatUtil.sendMessage("Ошибка при открытии папки с конфигами!");
               ClientLogger.logWarn("Папка конфигов не открыта", secondException);
            }

            return 1;
         }));
   }
}
