package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.network.packet.Packet;

public class EventPacket extends fun.shpak.event.CancellableEvent {
   public final Packet<?> packet;
   public final EventPacket.Direction direction;

   public EventPacket(Packet<?> packet, EventPacket.Direction direction) {
      this.packet = packet;
      this.direction = direction;
   }

   public Packet<?> getPacket() {
      return this.packet;
   }

   public EventPacket.Direction getDirection() {
      return this.direction;
   }

   public enum Direction {
      SEND,
      RECEIVE;
   }
}
