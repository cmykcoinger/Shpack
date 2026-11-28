package fun.shpak.util.system;

import fun.shpak.util.render.ScissorUtil;

public final class ComponentLayoutHelper {
   public static int scissorDepth;

   public static void resetScissor() {
      scissorDepth = 0;
      ScissorUtil.disableScissor();
   }

   public static void pushLayoutScissor(float inputAmount, float speed, float dist, float amount) {
      scissorDepth++;
      ScissorUtil.pushRoundedScissor(inputAmount, speed, Math.max(0.0F, dist), Math.max(0.0F, amount), 2.0F);
   }

   public static void popLayoutScissor() {
      if (scissorDepth > 0) {
         scissorDepth--;
         ScissorUtil.popScissor();
      }
   }
}
