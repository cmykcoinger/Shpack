package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fun.shpak.command.Command;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.WaypointData;
import fun.shpak.util.system.WaypointStorageManager;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.command.CommandSource;

public class WayCommand extends Command {
   public final Supplier<WaypointStorageManager> waypointManagerSupplier;
   public final Consumer<String> messageConsumer;
   public final Supplier<double[]> coordinateSupplier;

   public WayCommand() {
      this(
         () -> Shpak.INSTANCE.waypointStorage,
         ChatUtil::sendMessage,
         () -> IMinecraft.mc.player == null
            ? null
            : new double[]{IMinecraft.mc.player.getBlockX(), IMinecraft.mc.player.getBlockY(), IMinecraft.mc.player.getBlockZ()}
      );
   }

   public WayCommand(Supplier<WaypointStorageManager> supplier, Consumer<String> consumer, Supplier<double[]> supplier2) {
      super("way");
      this.waypointManagerSupplier = supplier;
      this.messageConsumer = consumer;
      this.coordinateSupplier = supplier2;
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.executes(commandContext -> this.execute(this::showUsage)))
            .then(
               ((LiteralArgumentBuilder)this.literal("add").executes(inputCommandContext -> this.execute(() -> this.sendUsageMessage("add x [y] z"))))
                  .then(
                     this.argument("position", StringArgumentType.greedyString())
                        .suggests((firstCommandContext, suggestionsBuilder) -> this.suggestStoredCoordinates(suggestionsBuilder))
                        .executes(secondCommandContext -> this.execute(() -> this.parseAndAddWaypoint(StringArgumentType.getString(secondCommandContext, "position"))))
                  )
            ))
         .then(this.literal("clear").executes(thirdCommandContext -> this.execute(() -> {
            WaypointStorageManager waypointStorageManager = this.waypointManagerSupplier.get();
            int waypoints = waypointStorageManager.getWaypoints().size();
            waypointStorageManager.clearWaypoints();
            this.messageConsumer.accept(waypoints == 0 ? "Список меток пуст." : "Удалены все метки: " + waypoints + ".");
         })));
   }

   public CompletableFuture<Suggestions> suggestStoredCoordinates(SuggestionsBuilder suggestionsBuilder) {
      double[] doubleValues = this.coordinateSupplier.get();
      if (doubleValues != null) {
         String text = (long)Math.floor(doubleValues[0]) + " " + (long)Math.floor(doubleValues[1]) + " " + (long)Math.floor(doubleValues[2]);
         if (text.startsWith(suggestionsBuilder.getRemaining())) {
            suggestionsBuilder.suggest(text);
         }
      }

      return suggestionsBuilder.buildFuture();
   }

   public void parseAndAddWaypoint(String inputText) {
      String[] textArray = inputText.trim().split("\\s+");
      Integer integer;
      Integer firstInteger;
      Integer secondInteger;
      if (textArray.length == 3) {
         integer = parseInt(textArray[0]);
         firstInteger = parseInt(textArray[1]);
         secondInteger = parseInt(textArray[2]);
      } else if (textArray.length == 2) {
         integer = parseInt(textArray[0]);
         secondInteger = parseInt(textArray[1]);
         double[] doubleValues = this.coordinateSupplier.get();
         firstInteger = doubleValues != null ? (int)Math.floor(doubleValues[1]) : 64;
      } else {
         secondInteger = null;
         firstInteger = null;
         integer = null;
      }

      if (integer != null && firstInteger != null && secondInteger != null) {
         WaypointData waypoint = this.waypointManagerSupplier.get().getWaypoint(null, integer.intValue(), firstInteger.intValue(), secondInteger.intValue());
         this.messageConsumer.accept("Метка добавлена: " + waypoint.getFormattedCoords() + ".");
      } else {
         throw new IllegalArgumentException("Неверные координаты. Пример: .way add -1222 299 -222 или .way add -1222 -222");
      }
   }

   public static Integer parseInt(String inputText) {
      if (inputText != null && !inputText.isEmpty()) {
         try {
            return Integer.parseInt(inputText);
         } catch (NumberFormatException exception) {
            return null;
         }
      } else {
         return null;
      }
   }

   public void showUsage() {
      this.messageConsumer.accept(".way add x [y] z — добавить метку; .way clear — удалить все метки.");
   }

   public void sendUsageMessage(String text) {
      this.messageConsumer.accept("Использование: .way " + text);
   }

   public int execute(Runnable runnable) {
      try {
         runnable.run();
         return 1;
      } catch (IllegalArgumentException | IllegalStateException runtimeException) {
         this.messageConsumer.accept(runtimeException.getMessage());
         return 0;
      }
   }
}
