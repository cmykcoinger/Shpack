package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventRotation extends fun.shpak.event.CancellableEvent {
   public float yaw;
   public float pitch;
   public float roll;

   public EventRotation(float inputYaw, float speed, float dist) {
      this.yaw = inputYaw;
      this.pitch = speed;
      this.roll = dist;
   }

   public float getRoll() {
      return this.roll;
   }

   public void setRoll(float inputRoll) {
      this.roll = inputRoll;
   }

   public void setPitch(float inputPitch) {
      this.pitch = inputPitch;
   }

   public float getYaw() {
      return this.yaw;
   }

   public float getPitch() {
      return this.pitch;
   }

   public void setYaw(float inputYaw) {
      this.yaw = inputYaw;
   }
}
