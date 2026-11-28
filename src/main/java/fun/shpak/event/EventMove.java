package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.util.math.MathHelper;

public class EventMove extends fun.shpak.event.CancellableEvent {
   public float forward;
   public float strafe;

   public EventMove(float inputForward, float speed) {
      this.forward = inputForward;
      this.strafe = speed;
   }

   public float getForward() {
      return this.forward;
   }

   public void setValue(float inputForward) {
      this.forward = inputForward;
   }

   public void setStrafe(float inputStrafe) {
      this.strafe = inputStrafe;
   }

   public float getStrafe() {
      return this.strafe;
   }

   public void correctMovement(float targetYaw, float sourceYaw) {
      float value = this.getForward();
      float computedStrafe = this.getStrafe();
      double angleDegrees = MathHelper.wrapDegrees(Math.toDegrees(this.getSpeed(sourceYaw, value, computedStrafe)));
      if (value != 0.0F || computedStrafe != 0.0F) {
         float computedForward = 0.0F;
         float firstStrafe = 0.0F;
         float computedAmount = Float.MAX_VALUE;

         for (float computedIndex = -1.0F; computedIndex <= 1.0F; computedIndex++) {
            for (float index = -1.0F; index <= 1.0F; index++) {
               if (index != 0.0F || computedIndex != 0.0F) {
                  double computedAngleDegrees = MathHelper.wrapDegrees(Math.toDegrees(this.getSpeed(targetYaw, computedIndex, index)));
                  double firstAmount = Math.abs(angleDegrees - computedAngleDegrees);
                  if (firstAmount < computedAmount) {
                     computedAmount = (float)firstAmount;
                     computedForward = computedIndex;
                     firstStrafe = index;
                  }
               }
            }
         }

         this.setValue(computedForward);
         this.setStrafe(firstStrafe);
      }
   }

   public double getSpeed(float amount, double inputAmount, double delta) {
      if (inputAmount < 0.0) {
         amount += 180.0F;
      }

      float speed = 1.0F;
      if (inputAmount < 0.0) {
         speed = -0.5F;
      } else if (inputAmount > 0.0) {
         speed = 0.5F;
      }

      if (delta > 0.0) {
         amount -= 90.0F * speed;
      }

      if (delta < 0.0) {
         amount += 90.0F * speed;
      }

      return Math.toRadians(amount);
   }
}
