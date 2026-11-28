package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventKey extends fun.shpak.event.CancellableEvent {
   public final int keyCode;
   public final EventKey.Type var;

   public EventKey(int count, EventKey.Type type) {
      this.keyCode = count;
      this.var = type;
   }

   public EventKey.Type getVar() {
      return this.var;
   }

   public boolean matchesKey(int count) {
      return this.keyCode == count;
   }

   public int getKeyCode() {
      return this.keyCode;
   }

   public enum Type {
      KEYBOARD,
      MOUSE;
   }
}
