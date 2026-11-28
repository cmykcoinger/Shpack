package fun.shpak.util.system;

public final class StopwatchTimer {
   public static long baseTimeMillis;
   public static boolean initialized;

   public static void reset() {
      baseTimeMillis = System.currentTimeMillis();
      initialized = true;
   }

   public static void resetStopwatch() {
      initialized = false;
   }

   public static long getElapsedMillis() {
      return initialized ? baseTimeMillis : System.currentTimeMillis();
   }
}
