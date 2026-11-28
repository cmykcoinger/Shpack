package fun.shpak.macro;
import fun.shpak.notification.*;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.event.EventManager;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.macro.MacroBinding;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Formatting;

public class MacroManager implements IMinecraft {
   public final List<fun.shpak.macro.MacroBinding> macros = new ArrayList<>();
   public final List<String> macroNames = new ArrayList<>();

   public MacroManager() {
      EventManager.register(this);
   }

   public List<fun.shpak.macro.MacroBinding> getMacros() {
      return this.macros;
   }

   public fun.shpak.macro.MacroBinding getMacro(String text) {
      for (fun.shpak.macro.MacroBinding macro : this.macros) {
         if (macro.getName().equalsIgnoreCase(text)) {
            return macro;
         }
      }

      return null;
   }

   public void addMacro(fun.shpak.macro.MacroBinding macroBinding) {
      if (macroBinding != null && macroBinding.getName() != null && !macroBinding.getName().isBlank() && this.getMacro(macroBinding.getName()) == null) {
         this.macros.add(macroBinding);
         this.macroNames.add(macroBinding.getName());
      }
   }

   public void removeMacro(fun.shpak.macro.MacroBinding macroBinding) {
      if (macroBinding != null) {
         this.macros.remove(macroBinding);
         this.macroNames.remove(macroBinding.getName());
      }
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.player != null
         && IMinecraft.mc.world != null
         && IMinecraft.mc.currentScreen == null
         && IMinecraft.mc.player.networkHandler != null
         && !this.macros.isEmpty()) {
         for (fun.shpak.macro.MacroBinding macroBinding : this.macros) {
            if (macroBinding != null && macroBinding.getKeybind() != null && macroBinding.getKeybind().getKeyCode() == event.getKeyCode()) {
               this.executeMacro(macroBinding);
            }
         }
      }
   }

   public boolean isEmpty() {
      return this.macros.isEmpty();
   }

   public void executeMacro(fun.shpak.macro.MacroBinding macroBinding) {
      String command = macroBinding.getCommand();
      if (command != null && !command.isBlank()) {
         if (command.startsWith("/")) {
            IMinecraft.mc.player.networkHandler.sendChatCommand(command.substring(1));
         } else {
            String prefix = Shpak.INSTANCE.commandManager.getPrefix();
            if (prefix != null && !prefix.isEmpty() && command.startsWith(prefix)) {
               try {
                  Shpak.INSTANCE.commandManager.getDispatcher().execute(command.substring(prefix.length()), Shpak.INSTANCE.commandManager.getSource());
               } catch (CommandSyntaxException exception) {
                  ChatUtil.sendMessage(Formatting.RED + "Ошибка в использовании макроса " + macroBinding.getName() + "!");
               }
            } else {
               IMinecraft.mc.player.networkHandler.sendChatMessage(command);
            }
         }
      }
   }

   public List<String> getMacroNames() {
      return this.macroNames;
   }

   public void clearMacros() {
      if (!this.macros.isEmpty()) {
         this.macros.clear();
      }

      if (!this.macroNames.isEmpty()) {
         this.macroNames.clear();
      }
   }
}
