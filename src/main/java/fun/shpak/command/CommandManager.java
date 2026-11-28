package fun.shpak.command;

import com.mojang.brigadier.CommandDispatcher;
import fun.shpak.command.impl.BindCommand;
import fun.shpak.command.impl.BotCommand;
import fun.shpak.command.impl.ConfigCommand;
import fun.shpak.command.impl.FriendCommand;
import fun.shpak.command.impl.GpsCommand;
import fun.shpak.command.impl.MacroCommand;
import fun.shpak.command.impl.StaffCommand;
import fun.shpak.command.impl.VclipCommand;
import fun.shpak.command.impl.WayCommand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.command.CommandSource;

public class CommandManager {
   public final CommandDispatcher<CommandSource> serverCommandSourceCommandDispatcher = new CommandDispatcher();
   public final List<Command> elements = new ArrayList<>();
   public String commandPrefix = ".";

   public CommandManager() {
      this.initCommands();
   }

   public List<Command> getElements() {
      return this.elements;
   }

   public void registerCommands(Command... commands) {
      for (Command command : commands) {
         command.registerAliases(this.serverCommandSourceCommandDispatcher);
         this.elements.add(command);
      }
   }

   public CommandDispatcher<CommandSource> getDispatcher() {
      return this.serverCommandSourceCommandDispatcher;
   }

   public void initCommands() {
      this.registerCommands(
         new FriendCommand(),
         new ConfigCommand(),
         new MacroCommand(),
         new BotCommand(),
         new GpsCommand(),
         new WayCommand(),
         new BindCommand(),
         new StaffCommand(),
         new VclipCommand()
      );
   }

   public CommandSource getSource() {
      return new ClientCommandSource(null, MinecraftClient.getInstance());
   }

   public void setValue(String inputCommandPrefix) {
      this.commandPrefix = inputCommandPrefix;
   }

   public String getPrefix() {
      return this.commandPrefix;
   }
}
