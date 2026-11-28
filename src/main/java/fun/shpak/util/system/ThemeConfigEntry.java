package fun.shpak.util.system;

public class ThemeConfigEntry {
   public final String displayName;
   public final int[] paletteColors;
   public final String author;
   public final int presetIndex;
   public boolean customPreset;

   public ThemeConfigEntry(String inputDisplayName, int[] inputPaletteColors, String name, int count, boolean enabled) {
      this.displayName = inputDisplayName;
      this.paletteColors = inputPaletteColors;
      this.author = name != null ? name : "Unknown";
      this.customPreset = enabled;
      this.presetIndex = count;
   }

   public int[] getPaletteColors() {
      return this.paletteColors;
   }

   public int getPresetIndex() {
      return this.presetIndex;
   }

   public String getDisplayName() {
      return this.displayName;
   }
}
