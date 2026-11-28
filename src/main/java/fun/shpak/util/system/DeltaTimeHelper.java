package fun.shpak.util.system;

import net.minecraft.client.MinecraftClient;

public final class DeltaTimeHelper {
   public static long lastFrameNanos = System.nanoTime();
   public static float deltaTime = 0.016666668F;

   public static float getDeltaTime() {
      return deltaTime;
   }

   public static void resetDelta() {
      long computedLastFrameNanos = System.nanoTime();
      deltaTime = (float)(computedLastFrameNanos - lastFrameNanos) / 1.0E9F;
      lastFrameNanos = computedLastFrameNanos;
      if (deltaTime > 0.05F) {
         deltaTime = 0.05F;
      }
   }

   public static float getTickDelta() {
      return MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(true);
   }
}
