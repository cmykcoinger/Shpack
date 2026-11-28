package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventSprint extends fun.shpak.event.CancellableEvent {
   public boolean enabled;

   @Override
   public boolean isCancelled() {
      return this.enabled;
   }

   @Override
   public void setCancelled(boolean enabled) {
      this.enabled = enabled;
   }
}
