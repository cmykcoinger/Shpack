package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.core.Shpak;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.WaypointData;
import net.minecraft.command.CommandSource;

public class GpsCommand extends Command {
   public GpsCommand() {
      super("gps");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)literalArgumentBuilder.executes(commandContext -> {
               ChatUtil.sendMessage(".gps x z — добавить метку; .gps remove — удалить последнюю. Все команды: .way help");
               return 1;
            }))
            .then(
               this.argument("X", IntegerArgumentType.integer(-30000000, 30000000))
                  .then(
                     this.argument("Z", IntegerArgumentType.integer(-30000000, 30000000))
                        .executes(
                           inputCommandContext -> this.execute(
                              () -> {
                                 Shpak.INSTANCE.waypointStorage.saveWaypoints();
                                 if (IMinecraft.mc.player == null) {
                                    throw new IllegalStateException("Сначала зайди в мир или на сервер.");
                                 }

                                 WaypointData waypoint = Shpak.INSTANCE
                                    .waypointStorage
                                    .getWaypoint(
                                       null,
                                       ((Integer)inputCommandContext.getArgument("X", Integer.class)).intValue(),
                                       IMinecraft.mc.player.getBlockY(),
                                       ((Integer)inputCommandContext.getArgument("Z", Integer.class)).intValue()
                                    );
                                 ChatUtil.sendMessage("Метка «" + waypoint.getName() + "» добавлена: " + waypoint.getFormattedCoords() + ".");
                              }
                           )
                        )
                  )
            ))
         .then(this.literal("remove").executes(firstCommandContext -> this.execute(() -> {
            Shpak.INSTANCE.waypointStorage.saveWaypoints();
            WaypointData selectedWaypoint = Shpak.INSTANCE.waypointStorage.getSelectedWaypoint();
            if (selectedWaypoint == null) {
               ChatUtil.sendMessage("Список меток пуст.");
            } else {
               Shpak.INSTANCE.waypointStorage.addWaypoint(selectedWaypoint);
               ChatUtil.sendMessage("Метка «" + selectedWaypoint.getName() + "» удалена.");
            }
         })));
   }

   public int execute(Runnable runnable) {
      try {
         runnable.run();
         return 1;
      } catch (IllegalArgumentException | IllegalStateException exception) {
         ChatUtil.sendMessage(exception.getMessage());
         return 0;
      }
   }
}
