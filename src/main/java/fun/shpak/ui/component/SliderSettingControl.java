package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class SliderSettingControl extends fun.shpak.ui.component.SettingControl {
   public final SliderSetting sliderSetting;
   public final float speed;
   public boolean sliderDragging;
   public float animatedValue;

   public SliderSettingControl(SliderSetting sliderSetting) {
      this.sliderSetting = sliderSetting;
      this.speed = sliderSetting.getValue();
      this.setHeight(this.isCompact() ? 20.0F : 22.0F);
      this.animatedValue = this.getNormalizedValue();
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      this.setHeight(this.isCompact() ? 20.0F : 22.0F);
      super.render(amount, inputAmount, firstAmount);
      String text = this.formatCurrentValue();
      float minimum = this.getTrackX();
      float computedWidth = this.getTrackWidth();
      float valueBadgeX = this.getValueBadgeX();
      float centerY = this.getCenterY();
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getRawColor(ThemePalette.TEXT), ThemeColorRegistry.getRawAlpha(ThemePalette.TEXT) * firstAmount);
      if (this.isCompact()) {
         this.renderText(this.sliderSetting.getLocalizedName(), super.modeDropdown != null ? valueBadgeX - 19.0F : valueBadgeX - 2.0F, firstAmount);
      } else {
         float computedX = super.modeDropdown != null ? this.getDropdownX() - 4.0F : this.getX() + this.getWidth() - 5.0F;
         this.drawClippedLabel(this.sliderSetting.getLocalizedName(), this.getX() + 5.0F, this.getY() + 2.5F, color, super.animationSpeed, computedX);
      }

      float computedHeight = this.getTextHeight(super.animationSpeed);
      float firstHeight = computedHeight + 3.0F;
      float secondHeight = 4.0F;
      float computedY = centerY - secondHeight / 2.0F;
      this.animatedValue = MathPrecisionHelper.getAngle(this.animatedValue, this.getNormalizedValue(), 15.0F);
      float firstWidth = computedWidth * this.animatedValue;
      int computedColor = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getRawAlpha(ThemePalette.SETTINGS_FIELD) * firstAmount
      );
      GlowOutlineBatchRenderer.drawRoundedRect(minimum, computedY, computedWidth, secondHeight, 0.5F, computedColor);
      GlowOutlineBatchRenderer.drawRoundedOutline(
         minimum,
         computedY,
         computedWidth,
         secondHeight,
         0.5F,
         0.025F,
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE),
         ThemeColorRegistry.getRawAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      GlowOutlineBatchRenderer.drawRoundedRect(
         minimum,
         computedY,
         firstWidth,
         secondHeight,
         0.5F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SLIDER), ThemeColorRegistry.getAlpha(ThemePalette.SLIDER) * firstAmount)
      );
      float computedAmount = 3.0F;
      float firstX = MathPrecisionHelper.clamp(minimum + firstWidth - computedAmount, minimum, minimum + computedWidth - computedAmount * 2.0F);
      GlowOutlineBatchRenderer.drawRoundedRect(
         firstX,
         centerY - computedAmount,
         computedAmount * 2.0F,
         computedAmount * 2.0F,
         2.0F,
         GlowGradientTable.multiplyAlpha(
            ThemeColorRegistry.getColor(ThemePalette.SLIDER_CIRCLE), ThemeColorRegistry.getAlpha(ThemePalette.SLIDER_CIRCLE) * firstAmount
         )
      );
      float secondWidth = this.getValueBadgeWidth();
      float secondX = valueBadgeX - 2.0F;
      float firstY = centerY - firstHeight / 2.0F;
      GlowOutlineBatchRenderer.drawRoundedRect(secondX, firstY, secondWidth, firstHeight, 2.0F, computedColor);
      GlowOutlineBatchRenderer.drawRoundedOutline(
         secondX,
         firstY,
         secondWidth,
         firstHeight,
         2.0F,
         0.025F,
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE),
         ThemeColorRegistry.getRawAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      float thirdX = secondX + (secondWidth - this.getTextWidth(text, super.animationSpeed)) / 2.0F;
      this.renderTextSimple(
         text,
         thirdX,
         centerY - computedHeight / 2.0F - 0.5F,
         GlowGradientTable.multiplyAlpha(color, GlowGradientTable.getAlpha(color) / 255.0F * 0.7F),
         super.animationSpeed,
         0.0F
      );
      this.setBounds(this.getDropdownX(), amount, inputAmount, firstAmount);
      if (this.sliderDragging) {
         float value = this.calculateSliderProgress(amount);
         if (this.sliderSetting.getName().equals("Масштаб (%)") && value != this.sliderSetting.getValue()) {
            this.sliderDragging = false;
         }

         this.sliderSetting.setValue(value);
      }
   }

   public void setSliderDragging(boolean enabled) {
      this.sliderDragging = enabled;
   }

   @Override
   public void charTyped(char character, int index) {
      this.handleCharTyped(character, index);
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.handleKeyPressed(keyCode, inputKeyCode, firstKeyCode);
      if (keyCode == 256) {
         this.sliderDragging = false;
      }
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (!this.handleMouseClick(this.getDropdownX(), amount, inputAmount, index)) {
         float computedAmount = this.isCompact() ? 4.0F : 8.0F;
         if (index == 0 && MathPrecisionHelper.isHovered(amount, inputAmount, this.getTrackX(), this.getCenterY() - computedAmount / 2.0F, this.getTrackWidth(), computedAmount)) {
            this.sliderDragging = true;
            this.sliderSetting.setValue(this.calculateSliderProgress(amount));
         } else if (index == 2 && MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), this.getY(), this.getWidth(), this.getHeight())) {
            this.sliderSetting.setValue(this.speed);
         }
      }
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      if (index == 0 && this.sliderDragging) {
         this.sliderSetting.setValue(this.calculateSliderProgress(amount));
         this.sliderDragging = false;
      }
   }

   public float getTrackWidth() {
      return this.isCompact() ? 50.0F : this.getWidth() - 10.0F - this.getValueBadgeWidth() - 6.0F;
   }

   public SliderSetting getSliderSetting() {
      return this.sliderSetting;
   }

   public float calculateSliderProgress(float amount) {
      float trackX = MathPrecisionHelper.clamp(
         (amount - this.getTrackX()) / this.getTrackWidth() * (this.sliderSetting.getMax() - this.sliderSetting.getMin()) + this.sliderSetting.getMin(),
         this.sliderSetting.getMin(),
         this.sliderSetting.getMax()
      );
      return (float)MathPrecisionHelper.roundToStep(trackX, this.sliderSetting.getStep());
   }

   public float getNormalizedValue() {
      return (this.sliderSetting.getValue() - this.sliderSetting.getMin()) / (this.sliderSetting.getMax() - this.sliderSetting.getMin());
   }

   public float getTrackX() {
      return this.isCompact() ? this.getX() + this.getWidth() - 55.0F : this.getX() + 5.0F;
   }

   public float getValueBadgeX() {
      return this.isCompact()
         ? this.getTrackX() - this.getTextWidth(this.formatCurrentValue(), super.animationSpeed) - 4.0F
         : this.getX() + this.getWidth() - 5.0F - this.getValueBadgeWidth() + 2.0F;
   }

   public float getCenterY() {
      return this.isCompact() ? this.getY() + this.getHeight() / 2.0F - 0.5F : this.getY() + 15.0F;
   }

   public String formatCurrentValue() {
      return formatSliderValue(this.sliderSetting.getValue(), this.sliderSetting.getStep());
   }

   public float getValueBadgeWidth() {
      if (this.isCompact()) {
         return this.getTextWidth(this.formatCurrentValue(), super.animationSpeed) + 4.0F;
      }

      float computedSpeed = this.getTextWidth(formatSliderValue(this.sliderSetting.getMin(), this.sliderSetting.getStep()), super.animationSpeed);
      float firstSpeed = this.getTextWidth(formatSliderValue(this.sliderSetting.getMax(), this.sliderSetting.getStep()), super.animationSpeed);
      return Math.max(computedSpeed, firstSpeed) + 6.0F;
   }

   public float getDropdownX() {
      return this.isCompact() ? this.getValueBadgeX() - 15.0F : this.getX() + this.getWidth() - 13.0F;
   }

   public boolean isCompact() {
      return ClickGuiModule.clickGuiModule.usesLegacySettingsStyle();
   }

   @Override
   public boolean isVisible() {
      return this.sliderSetting.isVisible();
   }
}
