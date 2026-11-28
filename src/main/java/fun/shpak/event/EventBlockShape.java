package fun.shpak.event;
import fun.shpak.util.system.*;

import net.minecraft.util.math.BlockPos;

public class EventBlockShape extends fun.shpak.event.CancellableEvent {
   public final BlockPos blockPos;

   public EventBlockShape(BlockPos blockPos) {
      this.blockPos = blockPos;
   }

   public BlockPos getBlockPos() {
      return this.blockPos;
   }
}
