package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.module.api.Module;
import fun.shpak.util.ChatUtil;
import fun.shpak.module.api.ModuleRegistry;
import java.lang.reflect.Field;
import java.util.Optional;
import net.minecraft.command.CommandSource;
import org.lwjgl.glfw.GLFW;

public class BindCommand extends Command {
   public BindCommand() {
      super("bind");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      literalArgumentBuilder.then(this.literal("add").then(this.argument("module", StringArgumentType.word()).suggests((commandContext, suggestionsBuilder) -> {
         String remaining = suggestionsBuilder.getRemaining().toLowerCase();
         fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().stream().map(Module::getName).filter(inputText -> inputText.toLowerCase().startsWith(remaining)).forEach(suggestionsBuilder::suggest);
         return suggestionsBuilder.buildFuture();
      }).then(this.argument("key", StringArgumentType.word()).suggests((inputCommandContext, inputSuggestionsBuilder) -> {
         String computedRemaining = inputSuggestionsBuilder.getRemaining().toUpperCase();

         for (Field field : GLFW.class.getDeclaredFields()) {
            String name = field.getName();
            if (name.startsWith("GLFW_KEY_")) {
               String computedText = name.replace("GLFW_KEY_", "");
               if (computedText.startsWith(computedRemaining)) {
                  inputSuggestionsBuilder.suggest(computedText);
               }
            }
         }

         if ("NONE".startsWith(computedRemaining)) {
            inputSuggestionsBuilder.suggest("NONE");
         }

         return inputSuggestionsBuilder.buildFuture();
      }).executes(firstCommandContext -> {
         String argument = (String)firstCommandContext.getArgument("module", String.class);
         Optional module = this.findModule(argument);
         if (module.isEmpty()) {
            ChatUtil.sendMessage("Модуль " + argument + " не найден");
            return 1;
         }

         Module computedModule = (Module)module.get();
         String computedArgument = ((String)firstCommandContext.getArgument("key", String.class)).toUpperCase();
         int bindKey = this.parseKey(computedArgument);
         if (bindKey == -1) {
            ChatUtil.sendMessage("Клавиша " + computedArgument + " не найдена");
         } else {
            computedModule.setKey(bindKey);
            ChatUtil.sendMessage("Модуль " + computedModule.getName() + " привязан к клавише " + computedArgument);
         }

         return 1;
      }))));
      literalArgumentBuilder.then(this.literal("remove").then(this.argument("module", StringArgumentType.word()).executes(secondCommandContext -> {
         String firstArgument = (String)secondCommandContext.getArgument("module", String.class);
         Optional firstModule = this.findModule(firstArgument);
         if (firstModule.isEmpty()) {
            ChatUtil.sendMessage("Модуль " + firstArgument + " не найден");
            return 1;
         } else {
            Module secondModule = (Module)firstModule.get();
            secondModule.setKey(-1);
            ChatUtil.sendMessage("Привязка клавиши для модуля " + secondModule.getName() + " удалена");
            return 1;
         }
      })));
      literalArgumentBuilder.then(this.literal("clear").executes(thirdCommandContext -> {
         fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().forEach(inputModule -> inputModule.setKey(-1));
         ChatUtil.sendMessage("Все привязки клавиш удалены");
         return 1;
      }));
      literalArgumentBuilder.then(
         this.literal("list")
            .executes(
               fourthCommandContext -> {
                  StringBuilder builder = new StringBuilder("Список привязанных модулей: ");
                  boolean modules = fun.shpak.module.api.ModuleRegistry.INSTANCE
                     .getModules()
                     .stream()
                     .filter(thirdModule -> thirdModule.getKey() != -1)
                     .peek(fourthModule -> builder.append("Модуль: ").append(fourthModule.getName()).append(" -> Клавиша: ").append(fourthModule.getKey()).append("\n"))
                     .findAny()
                     .isPresent();
                  if (!modules) {
                     ChatUtil.sendMessage("Нет привязанных модулей");
                  } else {
                     ChatUtil.sendMessage(builder.toString());
                  }

                  return 1;
               }
            )
      );
   }

   public int parseKey(String inputText) {
      if ("NONE".equalsIgnoreCase(inputText)) {
         return -1;
      }

      try {
         return GLFW.class.getField("GLFW_KEY_" + inputText).getInt(null);
      } catch (NoSuchFieldException | IllegalAccessException exception) {
         return -1;
      }
   }

   public Optional<Module> findModule(String inputText) {
      return fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().stream().filter(module -> module.getName().equalsIgnoreCase(inputText)).findFirst();
   }
}
