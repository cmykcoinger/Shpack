package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.command.CommandSource;

public class FriendCommand extends Command {
   public FriendCommand() {
      super("friend", "fr");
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
                     if (!Shpak.INSTANCE.friendStorage.isFriend(argument)) {
                        Shpak.INSTANCE.friendStorage.add(argument);
                        ChatUtil.sendMessage("Игрок " + argument + " добавлен в друзья!");
                     } else {
                        ChatUtil.sendMessage("Игрок " + argument + " уже в списке друзей!");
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
                                    .friendStorage
                                    .getFriendNames()
                                    .stream()
                                    .sorted(String::compareTo)
                                    .filter(inputText -> inputText.startsWith(inputSuggestionsBuilder.getRemaining()))
                                    .forEach(inputSuggestionsBuilder::suggest);
                                 return inputSuggestionsBuilder.buildFuture();
                              }
                           )
                           .executes(secondCommandContext -> {
                              String computedArgument = (String)secondCommandContext.getArgument("player", String.class);
                              if (Shpak.INSTANCE.friendStorage.isFriend(computedArgument)) {
                                 Shpak.INSTANCE.friendStorage.remove(computedArgument);
                                 ChatUtil.sendMessage("Игрок " + computedArgument + " удалён из друзей!");
                              } else {
                                 ChatUtil.sendMessage("Игрок " + computedArgument + " не найден в списке друзей!");
                              }

                              return 1;
                           })
                     )
               ))
            .then(this.literal("list").executes(thirdCommandContext -> {
               if (Shpak.INSTANCE.friendStorage.getFriendNames().isEmpty()) {
                  ChatUtil.sendMessage("Список друзей пуст!");
               } else {
                  StringBuilder builder = new StringBuilder();

                  for (int index = 0; index < Shpak.INSTANCE.friendStorage.getFriendNames().size(); index++) {
                     builder.append(Shpak.INSTANCE.friendStorage.getFriendNames().get(index));
                     if (index < Shpak.INSTANCE.friendStorage.getFriendNames().size() - 1) {
                        builder.append(", ");
                     }
                  }

                  ChatUtil.sendMessage("Друзья: " + builder);
               }

               return 1;
            })))
         .then(this.literal("clear").executes(fourthCommandContext -> {
            if (!Shpak.INSTANCE.friendStorage.isEmpty()) {
               Shpak.INSTANCE.friendStorage.clear();
               ChatUtil.sendMessage("Список друзей очищен!");
            } else {
               ChatUtil.sendMessage("Список друзей пуст!");
            }

            return 1;
         }));
   }
}
