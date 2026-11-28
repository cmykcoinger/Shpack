package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventPreTick extends fun.shpak.event.CancellableEvent {
   public final boolean pre;

   public EventPreTick(boolean enabled) {
      this.pre = enabled;
   }

   public boolean isPost() {
      return !this.pre;
   }

   public boolean isPre() {
      return this.pre;
   }
}
