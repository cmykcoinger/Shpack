package fun.shpak.util.render;
import fun.shpak.util.system.*;

import fun.shpak.util.render.TextRenderHelper;
import java.util.Arrays;

public final class ThemeWaveColorCache {
   public static final fun.shpak.util.render.ThemeWaveColorCache INSTANCE = new fun.shpak.util.render.ThemeWaveColorCache();

   public final int[] cachedColors = new int[10];
   public final long[] cachedTicks = new long[10];

   public ThemeWaveColorCache() {
      Arrays.fill(this.cachedTicks, Long.MIN_VALUE);
   }

   public int getWaveColor(int index) {
      int computedIndex = Math.floorMod(index, 360) * 10 / 360;
      long currentTimeMillis = System.currentTimeMillis() / 16L;
      if (this.cachedTicks[computedIndex] != currentTimeMillis) {
         this.cachedTicks[computedIndex] = currentTimeMillis;
         this.cachedColors[computedIndex] = this.calculateWaveColor(computedIndex);
      }

      return this.cachedColors[computedIndex];
   }

   public int calculateWaveColor(int index) {
      int color = ThemeColorRegistry.getColor(ThemePalette.MAIN_CLIENT);
      int computedColor = ThemeColorRegistry.getColor(ThemePalette.SLIDER_CIRCLE);
      double amount = index / 10.0 * 3600.0;
      double currentTimeMillis = (System.currentTimeMillis() + amount) % 3600.0 / 3600.0;
      float computedAmount = (float)(0.5 - 0.5 * Math.cos(currentTimeMillis * Math.PI * 2.0));
      return 0xFF000000 | TextRenderHelper.interpolateColor(color, computedColor, computedAmount * 0.6F) & 16777215;
   }
}
