package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventMovementInput extends fun.shpak.event.CancellableEvent {
   public float forward;
   public float strafe;
   public boolean jump;
   public boolean sneak;

   public EventMovementInput(float forward, float strafe, boolean jumping, boolean sneaking) {
      this.forward = forward;
      this.strafe = strafe;
      this.jump = jumping;
      this.sneak = sneaking;
   }

   public void setSneak(boolean enabled) {
      this.sneak = enabled;
   }

   public void setJump(boolean enabled) {
      this.jump = enabled;
   }

   public void setForward(float inputForward) {
      this.forward = inputForward;
   }

   public void setStrafe(float inputStrafe) {
      this.strafe = inputStrafe;
   }

   public float getStrafe() {
      return this.strafe;
   }

   public float getForward() {
      return this.forward;
   }

   public boolean isJump() {
      return this.jump;
   }

   public boolean isSneak() {
      return this.sneak;
   }
}
