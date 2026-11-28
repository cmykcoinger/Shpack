package fun.shpak.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import fun.shpak.util.IMinecraft;
import net.minecraft.command.CommandSource;

public abstract class Command implements IMinecraft {
   public final String commandText;
   public final String[] aliases;

   public Command(String inputCommandText, String... stringArray) {
      this.commandText = inputCommandText;
      this.aliases = stringArray;
   }

   public String getCommandText() {
      return this.commandText;
   }

   public abstract void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder);

   public String[] getAliases() {
      return this.aliases;
   }

   public void register(CommandDispatcher<CommandSource> commandDispatcher, String text) {
      LiteralArgumentBuilder literalArgumentBuilder = LiteralArgumentBuilder.literal(text);
      this.build(literalArgumentBuilder);
      commandDispatcher.register(literalArgumentBuilder);
   }

   public <T> RequiredArgumentBuilder<CommandSource, T> argument(String text, ArgumentType<T> argumentType) {
      return RequiredArgumentBuilder.argument(text, argumentType);
   }

   public LiteralArgumentBuilder<CommandSource> literal(String text) {
      return LiteralArgumentBuilder.literal(text);
   }

   public void registerAliases(CommandDispatcher<CommandSource> commandDispatcher) {
      this.register(commandDispatcher, this.commandText);

      for (String text : this.aliases) {
         this.register(commandDispatcher, text);
      }
   }
}
