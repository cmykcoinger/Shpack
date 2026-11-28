package fun.shpak.util.system;

public interface ThemeDescriptor {
   default int getAlpha() {
      return this.getColor() >> 24 & 0xFF;
   }

   default int getRed() {
      return this.getColor() >> 16 & 0xFF;
   }

   void bind(int index);

   default int getBlue() {
      return this.getColor() & 0xFF;
   }

   default int getGreen() {
      return this.getColor() >> 8 & 0xFF;
   }

   int getColor();

   String getLabel();

   int getDefaultColor();

   default boolean isVisible() {
      return true;
   }
}
