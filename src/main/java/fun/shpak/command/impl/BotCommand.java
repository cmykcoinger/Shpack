package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fun.shpak.command.Command;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.manager.BotSessionManager;
import fun.shpak.manager.BotSessionManager.BotEntry;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.command.CommandSource;

public class BotCommand extends Command {
   public BotCommand() {
      super("bot");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.then(
                              this.literal("connect")
                                 .then(
                                    this.argument("name", StringArgumentType.string())
                                       .then(this.argument("ip", StringArgumentType.string()).executes(this.createCommand(commandContext -> {
                                          String computedText = formatCommandResponse(commandContext, "name");
                                          String firstText = formatCommandResponse(commandContext, "ip");
                                          fun.shpak.manager.BotSessionManager.createBotConnection(computedText, firstText);
                                          log("Подключение выполнено: " + computedText + " -> " + firstText);
                                          return 1;
                                       })))
                                 )
                           ))
                           .then(this.literal("remove").then(this.stringArgument("name", false).executes(this.createCommand(inputCommandContext -> {
                              String secondText = formatCommandResponse(inputCommandContext, "name");
                              log(fun.shpak.manager.BotSessionManager.removeBotByName(secondText) ? "Сессия отключена и удалена: " + secondText : "Сессия не найдена: " + secondText);
                              return 1;
                           })))))
                        .then(
                           this.literal("control")
                              .then(
                                 this.stringArgument("name", false)
                                    .executes(this.createCommand(firstCommandContext -> this.executeControl(formatCommandResponse(firstCommandContext, "name"), false)))
                              )
                        ))
                     .then(
                        this.literal("say")
                           .then(
                              this.stringArgument("name", false)
                                 .then(
                                    this.argument("message", StringArgumentType.greedyString())
                                       .executes(
                                          this.createCommand(
                                             secondCommandContext -> {
                                                String thirdText = formatCommandResponse(secondCommandContext, "name");
                                                log(
                                                   fun.shpak.manager.BotSessionManager.findBotPlayer(thirdText, formatCommandResponse(secondCommandContext, "message"))
                                                      ? "Сообщение отправлено от сессии " + thirdText
                                                      : "Сессия не найдена: " + thirdText
                                                );
                                                return 1;
                                             }
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(this.literal("sayall").then(this.argument("message", StringArgumentType.greedyString()).executes(this.createCommand(thirdCommandContext -> {
                     fun.shpak.manager.BotSessionManager.sendChatToBots(formatCommandResponse(thirdCommandContext, "message"));
                     log("Сообщение отправлено от всех ботов.");
                     return 1;
                  })))))
               .then(((LiteralArgumentBuilder)this.literal("return").executes(this.createCommand(fourthCommandContext -> {
                  log(fun.shpak.manager.BotSessionManager.restoreLastBotSession() ? "Возвращаю предыдущую сессию" : "Нет сохранённой сессии для возврата");
                  return 1;
               }))).then(
                  this.stringArgument("name", true).executes(this.createCommand(fifthCommandContext -> this.executeControl(formatCommandResponse(fifthCommandContext, "name"), true)))
               )))
            .then(this.literal("ignore").executes(this.createCommand(sixthCommandContext -> {
               log("Игнор сообщений ботов: " + (fun.shpak.manager.BotSessionManager.toggleChatForwarding() ? "§aвключен" : "§cвыключен"));
               return 1;
            }))))
         .then(this.literal("list").executes(this.createCommand(seventhCommandContext -> {
            List<fun.shpak.manager.BotSessionManager.BotEntry> entries = fun.shpak.manager.BotSessionManager.getBots();
            log("Текущая сессия: " + fun.shpak.manager.BotSessionManager.getCurrentUsername());
            if (entries.isEmpty()) {
               log("Список сохранённых сессий пуст");
               return 1;
            }

            log("Сохранённые сессии:");

            for (fun.shpak.manager.BotSessionManager.BotEntry botEntry : entries) {
               ChatUtil.sendMessage("§7- §f" + botEntry.botName() + " (§7" + botEntry.serverAddress() + "§f)");
            }

            return 1;
         })));
   }

   public com.mojang.brigadier.Command<CommandSource> createCommand(ToIntFunction<CommandContext<CommandSource>> toIntFunction) {
      return commandContext -> IMinecraft.mc.player == null ? 0 : toIntFunction.applyAsInt(commandContext);
   }

   public int executeControl(String text, boolean enabled) {
      if (text.equalsIgnoreCase(fun.shpak.manager.BotSessionManager.getCurrentUsername())) {
         log("Ты уже управляешь этой сессией: " + text);
         return 1;
      } else {
         boolean success = enabled ? fun.shpak.manager.BotSessionManager.restoreSession(text) : fun.shpak.manager.BotSessionManager.hasSession(text);
         log(success ? "Переключаю на сессию: " + text : "Сессия не найдена: " + text);
         return 1;
      }
   }

   public static String formatCommandResponse(CommandContext<CommandSource> commandContext, String text) {
      return StringArgumentType.getString(commandContext, text);
   }

   public RequiredArgumentBuilder<CommandSource, String> stringArgument(String text, boolean enabled) {
      return this.argument(text, StringArgumentType.string()).suggests((commandContext, suggestionsBuilder) -> {
         fun.shpak.manager.BotSessionManager.getSessionNames(enabled).forEach(suggestionsBuilder::suggest);
         return suggestionsBuilder.buildFuture();
      });
   }

   public static void log(String inputText) {
      ChatUtil.sendMessage("§7[Bot] §f" + inputText);
   }
}
