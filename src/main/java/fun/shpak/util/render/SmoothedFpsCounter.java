package fun.shpak.util.render;
import fun.shpak.util.math.*;

import fun.shpak.util.IMinecraft;
import net.minecraft.util.math.MathHelper;

public final class SmoothedFpsCounter implements IMinecraft {
   public static int smoothedFps;

   public SmoothedFpsCounter() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static int getFps() {
      return smoothedFps;
   }

   public static void sampleFps() {
      int currentFps = IMinecraft.mc.getCurrentFps();
      smoothedFps = MathHelper.lerp(0.5F, currentFps, smoothedFps);
   }
}
