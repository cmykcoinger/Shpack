package fun.shpak.util.system;

public enum ThemeStyle {
   DEFAULT_PRESET("Стандартная", createPalette(139, 185, 255, 13, 13, 13), 0),
   OCEAN("Океан", createPalette(42, 168, 255, 7, 20, 32), 1),
   EMERALD("Изумруд", createPalette(52, 211, 153, 7, 24, 20), 2),
   SUNSET("Закат", createPalette(255, 112, 91, 31, 13, 20), 3),
   VIOLET("Фиолетовая", createPalette(167, 139, 250, 20, 13, 32), 4),
   RUBY("Рубиновая", createPalette(244, 63, 94, 30, 10, 18), 5),
   GOLD("Золотая", createPalette(250, 190, 60, 29, 22, 8), 6),
   CYBER("Кибер", createPalette(0, 245, 212, 4, 18, 24), 7),
   ICE("Лёд", createPalette(125, 211, 252, 13, 25, 38), 8),
   LAVENDER("Лаванда", createPalette(196, 181, 253, 25, 20, 36), 9),
   FOREST("Лес", createPalette(132, 204, 22, 15, 25, 11), 10),
   MONOCHROME("Монохром", createPalette(210, 210, 215, 16, 16, 18), 11),
   CHERRY("Сакура", createPalette(251, 113, 177, 34, 16, 27), 12);

   public final String name;
   public final int[] paletteColors;
   public final int presetIndex;

   private ThemeStyle(String name, int[] intValues, int count2) {
      this.name = name;
      this.paletteColors = (int[])intValues.clone();
      this.presetIndex = count2;
   }

   public int[] getColors() {
      return this.paletteColors;
   }

   public int getColorCount() {
      return this.presetIndex;
   }

   public String getName() {
      return this.name;
   }

   public static int[] getColor(int count) {
      int count2 = count >> 16 & 0xFF;
      int count3 = count >> 8 & 0xFF;
      int blue = count & 0xFF;
      return createPalette(count2, count3, blue, Math.round(count2 * 0.12F), Math.round(count3 * 0.12F), Math.round(blue * 0.12F));
   }

   public static int[] createPalette(int red, int green, int blue, int inputRed, int inputGreen, int inputBlue) {
      int color = GlowGradientTable.rgba(red, green, blue, 255);
      int computedColor = GlowGradientTable.rgba(inputRed, inputGreen, inputBlue, 230);
      int firstColor = GlowGradientTable.rgba(Math.min(255, inputRed + 15), Math.min(255, inputGreen + 15), Math.min(255, inputBlue + 15), 210);
      int secondColor = GlowGradientTable.rgba(255, 255, 255, 255);
      int thirdColor = GlowGradientTable.rgba(190, 195, 205, 180);
      return new int[]{
         color,
         computedColor,
         GlowGradientTable.rgba(0, 0, 0, 90),
         GlowGradientTable.rgba(255, 255, 255, 18),
         GlowGradientTable.rgba(red, green, blue, 145),
         GlowGradientTable.rgba(red, green, blue, 45),
         firstColor,
         secondColor,
         thirdColor,
         secondColor,
         firstColor,
         GlowGradientTable.rgba(255, 255, 255, 65),
         secondColor,
         secondColor,
         GlowGradientTable.rgba(255, 255, 255, 95),
         color,
         color,
         GlowGradientTable.rgba(Math.min(255, red + 35), Math.min(255, green + 35), Math.min(255, blue + 35), 255),
         GlowGradientTable.rgba(89, 255, 120, 255),
         GlowGradientTable.rgba(255, 85, 95, 255),
         GlowGradientTable.rgba(inputRed, inputGreen, inputBlue, 190),
         firstColor,
         secondColor,
         color,
         GlowGradientTable.rgba(255, 255, 255, 90)
      };
   }
}
