package fun.shpak.event;
import fun.shpak.util.system.*;

import fun.shpak.event.EventManager;
import java.lang.reflect.InvocationTargetException;

public class CancellableEvent {
   public boolean cancelled;

   public boolean isCancelled() {
      return this.cancelled;
   }

   public void cancel() {
      this.cancelled = true;
   }

   public void setCancelled(boolean enabled) {
      this.cancelled = enabled;
   }

   public void dispatch() {
      try {
         EventManager.call(this);
      } catch (IllegalAccessException | InvocationTargetException | InstantiationException exception) {
         throw new RuntimeException("Failed to Invoke Method", exception);
      }
   }
}
