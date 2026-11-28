package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.command.CommandSource;

public class StaffCommand extends Command {
   public StaffCommand() {
      super("staff");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.then(
                  this.literal("add").then(this.argument("player", StringArgumentType.word()).suggests((commandContext, suggestionsBuilder) -> {
                     for (PlayerListEntry playerListEntry : IMinecraft.mc.getNetworkHandler().getPlayerList()) {
                        String profile = playerListEntry.getProfile().getName();
                        if (profile.toLowerCase().startsWith(suggestionsBuilder.getRemaining().toLowerCase())) {
                           suggestionsBuilder.suggest(profile);
                        }
                     }

                     return suggestionsBuilder.buildFuture();
                  }).executes(inputCommandContext -> {
                     String argument = (String)inputCommandContext.getArgument("player", String.class);
                     if (!Shpak.INSTANCE.staffStorage.contains(argument)) {
                        Shpak.INSTANCE.staffStorage.add(argument);
                        ChatUtil.sendMessage("Игрок " + argument + " добавлен в список стаффов!");
                     } else {
                        ChatUtil.sendMessage("Игрок " + argument + " уже в списке стаффов!");
                     }

                     return 1;
                  }))
               ))
               .then(
                  this.literal("remove")
                     .then(
                        this.argument("player", StringArgumentType.word())
                           .suggests(
                              (firstCommandContext, inputSuggestionsBuilder) -> {
                                 Shpak.INSTANCE
                                    .staffStorage
                                    .getStaffNames()
                                    .stream()
                                    .sorted(String::compareTo)
                                    .filter(inputText -> inputText.startsWith(inputSuggestionsBuilder.getRemaining()))
                                    .forEach(inputSuggestionsBuilder::suggest);
                                 return inputSuggestionsBuilder.buildFuture();
                              }
                           )
                           .executes(secondCommandContext -> {
                              String computedArgument = (String)secondCommandContext.getArgument("player", String.class);
                              if (Shpak.INSTANCE.staffStorage.contains(computedArgument)) {
                                 Shpak.INSTANCE.staffStorage.remove(computedArgument);
                                 ChatUtil.sendMessage("Игрок " + computedArgument + " удалён из списка стаффов!");
                              } else {
                                 ChatUtil.sendMessage("Игрок " + computedArgument + " не найден в списке стаффов!");
                              }

                              return 1;
                           })
                     )
               ))
            .then(this.literal("list").executes(thirdCommandContext -> {
               StringBuilder builder = new StringBuilder();
               if (Shpak.INSTANCE.staffStorage.getStaffNames().isEmpty()) {
                  ChatUtil.sendMessage("Список стаффов пуст!");
               } else {
                  for (int index = 0; index < Shpak.INSTANCE.staffStorage.getStaffNames().size(); index++) {
                     builder.append(Shpak.INSTANCE.staffStorage.getStaffNames().get(index));
                     if (index < Shpak.INSTANCE.staffStorage.getStaffNames().size() - 1) {
                        builder.append(", ");
                     }
                  }

                  builder.append(".");
                  ChatUtil.sendMessage("Стаффы: " + builder);
               }

               return 1;
            })))
         .then(this.literal("clear").executes(fourthCommandContext -> {
            if (!Shpak.INSTANCE.staffStorage.isEmpty()) {
               Shpak.INSTANCE.staffStorage.clear();
               ChatUtil.sendMessage("Список стаффов очищен!");
            } else {
               ChatUtil.sendMessage("Список стаффов пуст!");
            }

            return 1;
         }));
   }
}
