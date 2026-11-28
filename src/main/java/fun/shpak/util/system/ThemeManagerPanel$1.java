package fun.shpak.util.system;

public final class ThemeManagerPanel$1 implements ThemeDescriptor {
   public final fun.shpak.util.system.ThemeManagerPanel panel;
   public ThemeManagerPanel$1(ThemeManagerPanel thisValue) {
      this.panel = thisValue;
   }

   @Override
   public void bind(int color) {
      ThemeConfigManager.setCustomColor(color);
      this.panel.selectTheme(0);
   }

   @Override
   public int getColor() {
      return ThemeConfigManager.getColor();
   }

   @Override
   public String getLabel() {
      return "Своя";
   }

   @Override
   public int getDefaultColor() {
      return ThemeConfigManager.getColor();
   }
}
