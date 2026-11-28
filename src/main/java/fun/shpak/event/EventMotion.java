package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventMotion extends fun.shpak.event.CancellableEvent {
   public double deltaX;
   public double deltaY;

   public EventMotion(double inputDeltaX, double delta) {
      this.deltaX = inputDeltaX;
      this.deltaY = delta;
   }

   public double getDeltaX() {
      return this.deltaX;
   }

   public double getDeltaY() {
      return this.deltaY;
   }

   public void setDeltaY(double inputDeltaY) {
      this.deltaY = inputDeltaY;
   }

   public void setValue(double inputDeltaX) {
      this.deltaX = inputDeltaX;
   }
}
