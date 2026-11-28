package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.util.math.Vec3d;

public class EventPosition extends fun.shpak.event.CancellableEvent {
   public Vec3d pos;

   public EventPosition(Vec3d vec3d) {
      this.pos = vec3d;
   }

   public EventPosition() {
   }

   public Vec3d getPos() {
      return this.pos;
   }

   public void setPos(Vec3d vec3d) {
      this.pos = vec3d;
   }
}
