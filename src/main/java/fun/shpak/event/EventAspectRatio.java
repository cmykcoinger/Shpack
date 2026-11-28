package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventAspectRatio extends fun.shpak.event.CancellableEvent {
   public float ratio;

   public float getRatio() {
      return this.ratio;
   }

   public void setRatio(float inputRatio) {
      this.ratio = inputRatio;
   }
}
