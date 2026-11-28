package fun.shpak.util.system;

public class ActionButtonComponent extends fun.shpak.ui.component.SettingControl {

   public final ModeSettingHolder modeSettingHolder;

   public ActionButtonComponent(ModeSettingHolder inputModeSettingHolder) {
      this.modeSettingHolder = inputModeSettingHolder;
      this.setHeight(14.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float dist) {
      int count = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * dist);
      float fontHeight = this.getY() + 7.0F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(6.5F) / 2.0F - 1.0F;
      this.drawClippedLabel(this.modeSettingHolder.getLocalizedName(), this.getX() + 5.0F, fontHeight, count, 13.0F, this.getX() + this.getWidth() - 5.0F);
   }

   @Override
   public boolean isVisible() {
      return this.modeSettingHolder.isVisible();
   }
}
