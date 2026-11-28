package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventWindowResize extends fun.shpak.event.CancellableEvent {
   public int syncId;

   public EventWindowResize(int syncId) {
      this.syncId = syncId;
   }
}
