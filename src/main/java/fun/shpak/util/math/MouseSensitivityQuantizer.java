package fun.shpak.util.math;
import fun.shpak.util.system.*;

import fun.shpak.util.IMinecraft;

public class MouseSensitivityQuantizer implements IMinecraft {
   public static float snapAngle(float amount) {
      return getStepCount(amount) * getRotationStep();
   }

   public static float getRotationStep() {
      return (float)(getSensitivityMultiplier() * 0.15);
   }

   public static float getSensitivityMultiplier() {
      double amount = getMouseSensitivity();
      double computedAmount = amount * 0.6F + 0.2F;
      return (float)(computedAmount * computedAmount * computedAmount * 8.0);
   }

   public static float getStepCount(float amount) {
      float computedAmount = getRotationStep();
      return computedAmount <= 0.0F ? amount : Math.round(amount / computedAmount);
   }

   public static double getMouseSensitivity() {
      if (IMinecraft.mc != null && IMinecraft.mc.options != null) {
         try {
            return (Double)IMinecraft.mc.options.getMouseSensitivity().getValue();
         } catch (Throwable exception) {
            return 0.5;
         }
      } else {
         return 0.5;
      }
   }
}
