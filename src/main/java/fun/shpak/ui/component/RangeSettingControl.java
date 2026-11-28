package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.setting.RangeSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class RangeSettingControl extends fun.shpak.ui.component.SettingControl {
   public final fun.shpak.setting.RangeSetting rangeSetting;
   public final float displayedLowerValue;
   public final float displayedUpperValue;
   public int activeThumb = -1;
   public float cursorOffset;
   public float sliderProgress;

   public RangeSettingControl(fun.shpak.setting.RangeSetting inputRangeSetting) {
      this.rangeSetting = inputRangeSetting;
      this.displayedLowerValue = inputRangeSetting.getLowerValue();
      this.displayedUpperValue = inputRangeSetting.getUpperValue();
      this.setHeight(20.0F);
      this.cursorOffset = 50.0F * this.getNormalizedValue(inputRangeSetting.getLowerValue());
      this.sliderProgress = 50.0F * this.getNormalizedValue(inputRangeSetting.getUpperValue());
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      String text = this.formatRange();
      float speed = this.getTextWidth(text, super.animationSpeed);
      float computedWidth = 50.0F;
      float minimum = this.getX() + this.getWidth() - computedWidth - 5.0F;
      float computedX = minimum - speed - 4.0F;
      this.renderText(this.rangeSetting.getLocalizedName(), computedX - 2.0F, firstAmount);
      float computedY = this.getY() + this.getHeight() / 2.0F - 0.5F;
      float computedHeight = this.getTextHeight(super.animationSpeed);
      float firstHeight = computedHeight + 3.0F;
      float secondHeight = 4.0F;
      float firstY = computedY - computedHeight / 2.0F - 0.5F;
      float secondY = computedY - secondHeight / 2.0F;
      float thirdY = computedY - firstHeight / 2.0F;
      this.cursorOffset = MathPrecisionHelper.getAngle(this.cursorOffset, computedWidth * this.getNormalizedValue(this.rangeSetting.getLowerValue()), 15.0F);
      this.sliderProgress = MathPrecisionHelper.getAngle(this.sliderProgress, computedWidth * this.getNormalizedValue(this.rangeSetting.getUpperValue()), 15.0F);
      int color = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_FIELD) * firstAmount
      );
      GlowOutlineBatchRenderer.drawRoundedRect(minimum, secondY, computedWidth, secondHeight, 0.5F, color);
      GlowOutlineBatchRenderer.drawRoundedOutline(
         minimum,
         secondY,
         computedWidth,
         secondHeight,
         0.5F,
         0.025F,
         ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE),
         ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      GlowOutlineBatchRenderer.drawRoundedRect(
         minimum + this.cursorOffset,
         secondY,
         Math.max(0.0F, this.sliderProgress - this.cursorOffset),
         secondHeight,
         0.5F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SLIDER), ThemeColorRegistry.getAlpha(ThemePalette.SLIDER) * firstAmount)
      );
      float computedAmount = 3.0F;
      int computedColor = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getColor(ThemePalette.SLIDER_CIRCLE), ThemeColorRegistry.getAlpha(ThemePalette.SLIDER_CIRCLE) * firstAmount
      );

      for (float secondAmount : new float[]{this.cursorOffset, this.sliderProgress}) {
         float firstX = MathPrecisionHelper.clamp(minimum + secondAmount - computedAmount, minimum, minimum + computedWidth - computedAmount * 2.0F);
         GlowOutlineBatchRenderer.drawRoundedRect(firstX, computedY - computedAmount, computedAmount * 2.0F, computedAmount * 2.0F, 2.0F, computedColor);
      }

      float secondX = computedX - 2.0F;
      float firstWidth = speed + 4.0F;
      GlowOutlineBatchRenderer.drawRoundedRect(secondX, thirdY, firstWidth, firstHeight, 2.0F, color);
      GlowOutlineBatchRenderer.drawRoundedOutline(
         secondX,
         thirdY,
         firstWidth,
         firstHeight,
         2.0F,
         0.025F,
         ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE),
         ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
      );
      this.renderTextSimple(
         text,
         computedX,
         firstY,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * firstAmount * 0.7F),
         super.animationSpeed,
         0.0F
      );
      if (this.activeThumb != -1) {
         this.updateSliderValue(this.valueAtMouseX(amount, minimum, computedWidth));
      }
   }

   public void setThumbActive(boolean enabled) {
      if (!enabled) {
         this.activeThumb = -1;
      }
   }

   @Override
   public void keyPressed(int count, int keyCode, int inputKeyCode) {
      if (count == 256) {
         this.activeThumb = -1;
      }
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      float computedAmount = 50.0F;
      float computedX = this.getX() + this.getWidth() - computedAmount - 5.0F;
      float computedY = this.getY() + this.getHeight() / 2.0F - 2.0F;
      if (index == 0 && MathPrecisionHelper.isHovered(amount, inputAmount, computedX - 3.0F, computedY - 1.0F, computedAmount + 6.0F, 6.0F)) {
         float angle = computedX + computedAmount * this.getNormalizedValue(this.rangeSetting.getLowerValue());
         float computedAngle = computedX + computedAmount * this.getNormalizedValue(this.rangeSetting.getUpperValue());
         this.activeThumb = !(Math.abs(amount - angle) <= Math.abs(amount - computedAngle)) || amount > computedAngle && angle == computedAngle ? 1 : 0;
         this.updateSliderValue(this.valueAtMouseX(amount, computedX, computedAmount));
      } else if (index == 2 && MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), this.getY(), this.getWidth(), this.getHeight())) {
         this.rangeSetting.setUpperValue(Math.max(this.displayedUpperValue, this.rangeSetting.getLowerValue()));
         this.rangeSetting.setLowerValue(this.displayedLowerValue);
         this.rangeSetting.setUpperValue(this.displayedUpperValue);
      }
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      if (index == 0 && this.activeThumb != -1) {
         float computedAmount = 50.0F;
         float computedX = this.getX() + this.getWidth() - computedAmount - 5.0F;
         this.updateSliderValue(this.valueAtMouseX(amount, computedX, computedAmount));
         this.activeThumb = -1;
      }
   }

   public void updateSliderValue(float amount) {
      if (this.activeThumb == 0) {
         this.rangeSetting.setLowerValue(Math.min(amount, this.rangeSetting.getUpperValue()));
      } else if (this.activeThumb == 1) {
         this.rangeSetting.setUpperValue(Math.max(amount, this.rangeSetting.getLowerValue()));
      }
   }

   public float valueAtMouseX(float amount, float inputAmount, float firstAmount) {
      float max = MathPrecisionHelper.clamp(
         (amount - inputAmount) / firstAmount * (this.rangeSetting.getMax() - this.rangeSetting.getMin()) + this.rangeSetting.getMin(),
         this.rangeSetting.getMin(),
         this.rangeSetting.getMax()
      );
      return (float)MathPrecisionHelper.roundToStep(max, this.rangeSetting.getStep());
   }

   public float getNormalizedValue(float amount) {
      return (amount - this.rangeSetting.getMin()) / (this.rangeSetting.getMax() - this.rangeSetting.getMin());
   }

   public String formatRange() {
      return formatSliderValue(this.rangeSetting.getLowerValue(), this.rangeSetting.getStep())
         + "-"
         + formatSliderValue(this.rangeSetting.getUpperValue(), this.rangeSetting.getStep());
   }

   @Override
   public boolean isVisible() {
      return this.rangeSetting.isVisible();
   }
}
