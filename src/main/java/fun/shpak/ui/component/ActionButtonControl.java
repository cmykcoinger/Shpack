package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.setting.ActionSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class ActionButtonControl extends fun.shpak.ui.component.SettingControl {
   public final fun.shpak.setting.ActionSetting multiBooleanSetting;
   public final EasingTimer yAnim = new EasingTimer();

   public ActionButtonControl(fun.shpak.setting.ActionSetting actionSetting) {
      this.multiBooleanSetting = actionSetting;
      this.setHeight(19.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      float computedX = this.getX() + (this.getWidth() - 120.0F) / 2.0F;
      float computedY = this.getY() + 2.0F;
      this.yAnim.setExpanded(MathPrecisionHelper.isHovered(amount, inputAmount, computedX, computedY, 120.0F, 14.0F));
      this.yAnim.setSpeed(0.25F);
      int color = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_FIELD) * firstAmount
      );
      int alpha = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      GlowOutlineBatchRenderer.drawRoundedRect(computedX, computedY, 120.0F, 14.0F, 2.0F, color);
      GlowOutlineBatchRenderer.drawRoundedOutline(
         computedX, computedY, 120.0F, 14.0F, 2.0F, 0.05F, alpha, ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      String buttonName = this.multiBooleanSetting.getButtonName();
      String text = buttonName != null && !buttonName.isEmpty() && !buttonName.equals("Click") ? buttonName : this.multiBooleanSetting.getLocalizedName();
      float fontSize = super.animationSpeed / 2.0F + 1.0F;
      float firstX = computedX + (120.0F - fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, fontSize)) / 2.0F;
      float firstY = computedY + (14.0F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(fontSize)) / 2.0F - 1.0F;
      int computedColor = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * firstAmount);
      fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, firstX, firstY, computedColor, fontSize);
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      float computedX = this.getX() + (this.getWidth() - 120.0F) / 2.0F;
      float computedY = this.getY() + 2.0F;
      if (MathPrecisionHelper.isHovered(amount, inputAmount, computedX, computedY, 120.0F, 14.0F) && index == 0) {
         this.multiBooleanSetting.run();
      }

      super.mouseClicked(amount, inputAmount, index);
   }

   @Override
   public boolean isVisible() {
      return this.multiBooleanSetting.isVisible();
   }

   public fun.shpak.setting.ActionSetting getMultiBooleanSetting() {
      return this.multiBooleanSetting;
   }
}
