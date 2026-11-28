package fun.shpak.util.system;

public final class ThemeColorRegistry$SimpleThemeDescriptor implements ThemeDescriptor {
   public final String name;
   public final int defaultColor;
   public int color;

   public ThemeColorRegistry$SimpleThemeDescriptor(String inputName, int inputDefaultColor) {
      this.name = inputName;
      this.color = inputDefaultColor;
      this.defaultColor = inputDefaultColor;
   }

   @Override
   public void bind(int inputColor) {
      this.color = inputColor;
   }

   @Override
   public int getColor() {
      return this.color;
   }

   @Override
   public String getLabel() {
      return this.name;
   }

   @Override
   public int getDefaultColor() {
      return this.defaultColor;
   }
}
