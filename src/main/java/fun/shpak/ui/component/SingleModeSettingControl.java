package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.setting.SingleModeSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.List;

public class SingleModeSettingControl extends fun.shpak.ui.component.SettingControl {
   public static fun.shpak.ui.component.SingleModeSettingControl currentExpandedMultiBoolean = null;
   public final fun.shpak.setting.SingleModeSetting modeSetting;
   public final EasingTimer easingTimer = new EasingTimer();
   public final EasingTimer[] easingTimers;
   public boolean expanded;

   public SingleModeSettingControl(fun.shpak.setting.SingleModeSetting singleModeSetting) {
      this.modeSetting = singleModeSetting;
      List list = singleModeSetting.getModesList();
      this.easingTimers = new EasingTimer[list.size()];

      for (int index = 0; index < list.size(); index++) {
         this.easingTimers[index] = new EasingTimer();
         boolean enabled = ((String)list.get(index)).equals(singleModeSetting.getCurrentMode());
         this.easingTimers[index].setExpanded(enabled);
         this.easingTimers[index].setFactor(enabled ? 1.0F : 0.0F);
         this.easingTimers[index].setProgress(enabled ? 1.0F : 0.0F);
      }

      this.easingTimer.setExpanded(false);
      this.easingTimer.setFactor(0.0F);
      this.easingTimer.setProgress(0.0F);
      this.setHeight(18.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      float computedX = this.getX() + this.getWidth() - 71.0F;
      float computedY = this.getY() + this.getHeight() / 2.0F - 6.0F;
      this.renderText(this.modeSetting.getLocalizedName(), super.modeDropdown != null ? computedX - 19.0F : computedX - 4.0F, firstAmount);
      this.layoutDropdown(computedX - 15.0F);
      this.setBounds(computedX - 15.0F, amount, inputAmount, firstAmount);
      if (this.easingTimer.getProgress() < 1.0F) {
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX,
            computedY,
            66.0F,
            11.0F,
            2.0F,
            GlowGradientTable.multiplyAlpha(
               ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_FIELD) * firstAmount
            )
         );
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX + 53.0F,
            computedY,
            0.75F,
            11.0F,
            0.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * firstAmount)
         );
         GlowOutlineBatchRenderer.drawRoundedOutline(
            computedX,
            computedY,
            66.0F,
            11.0F,
            2.0F,
            0.025F,
            GlowGradientTable.multiplyAlpha(
               ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE)
            ),
            ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * firstAmount
         );
         this.drawSelectedMode(computedX, computedY, firstAmount);
      }
   }

   public boolean isMouseOverDropdown(float amount, float speed) {
      if (this.expanded && !(this.easingTimer.getProgress() <= 0.0F)) {
         float dist = this.getX() + this.getWidth() - 71.0F;
         float computedY = this.getY() + this.getHeight() / 2.0F - 6.0F;
         return MathPrecisionHelper.isHovered(
            amount, speed, dist, computedY, 66.0F, 11.0F + this.modeSetting.getModesList().size() * 11 * this.easingTimer.getProgress()
         );
      } else {
         return false;
      }
   }

   @Override
   public void charTyped(char character, int index) {
      this.handleCharTyped(character, index);
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.handleKeyPressed(keyCode, inputKeyCode, firstKeyCode);
   }

   public void drawDropdownBackground(float amount, float inputAmount) {
      float progress = this.easingTimer.getProgress();
      if (!(progress <= 0.0F)) {
         float computedX = this.getX() + this.getWidth() - 71.0F;
         float computedY = this.getY() + this.getHeight() / 2.0F - 6.0F;
         float computedHeight = 11.0F + this.modeSetting.getModesList().size() * 11 * progress;
         GlowOutlineBatchRenderer.renderGlowEffect(computedX, computedY, 66.0F, computedHeight, 2.0F, ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), progress);
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX + 53.0F,
            computedY,
            0.75F,
            11.0F,
            0.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * progress)
         );
         GlowOutlineBatchRenderer.drawRoundedOutline(
            computedX,
            computedY,
            66.0F,
            computedHeight,
            2.0F,
            0.025F,
            ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE),
            ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * progress
         );
         this.drawSelectedMode(computedX, computedY, progress);
         this.drawDropdownEntries(computedX, computedY, amount, inputAmount, progress);
      }
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (index != 0 && index != 1) {
         if (this.expanded) {
            this.expanded = false;
         }

         super.mouseClicked(amount, inputAmount, index);
      } else {
         float computedX = this.getX() + this.getWidth() - 71.0F;
         float computedY = this.getY() + this.getHeight() / 2.0F - 6.0F;
         float computedAmount = 66.0F;
         float firstAmount = 11.0F;
         if (!this.handleMouseClick(computedX - 15.0F, amount, inputAmount, index)) {
            if (MathPrecisionHelper.isHovered(amount, inputAmount, computedX, computedY, computedAmount, firstAmount)) {
               this.expanded = ((((!this.expanded ? 1 : 0)) & 1) != 0);
               if (this.expanded && currentExpandedMultiBoolean != null && currentExpandedMultiBoolean != this) {
                  currentExpandedMultiBoolean.setDropdownExpanded(false);
               }

               if (this.expanded) {
                  currentExpandedMultiBoolean = this;
               }
            } else if (this.expanded && this.easingTimer.getProgress() > 0.0F) {
               List<String> modesList = this.modeSetting.getModesList();
               float progress = 11.0F + modesList.size() * 11.0F * this.easingTimer.getProgress();
               if (MathPrecisionHelper.isHovered(amount, inputAmount, computedX, computedY, computedAmount, progress)) {
                  float secondAmount = 0.0F;
                  float computedProgress = this.easingTimer.getProgress();

                  for (String currentMode : modesList) {
                     float thirdAmount = computedY + 11.0F + secondAmount * computedProgress;
                     if (MathPrecisionHelper.isHovered(amount, inputAmount, computedX, thirdAmount, computedAmount, 11.0F)) {
                        this.modeSetting.setMode(currentMode);
                        this.expanded = false;
                        return;
                     }

                     secondAmount += 11.0F;
                  }

                  this.expanded = false;
               } else {
                  this.expanded = false;
               }
            } else {
               super.mouseClicked(amount, inputAmount, index);
            }
         }
      }
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setDropdownExpanded(boolean enabled) {
      this.expanded = enabled;
   }

   public void setExpanded() {
      this.expanded = false;
      if (currentExpandedMultiBoolean == this) {
         currentExpandedMultiBoolean = null;
      }

      this.easingTimer.setFactor(0.0F);
      this.easingTimer.setProgress(0.0F);
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      super.mouseReleased(amount, inputAmount, index);
   }

   public void updateDropdownAnimation() {
      this.easingTimer.setExpanded(this.expanded);
      this.easingTimer.setSpeed(0.36F);
   }

   public fun.shpak.setting.SingleModeSetting getColorSetting() {
      return this.modeSetting;
   }

   public void drawSelectedMode(float amount, float inputAmount, float firstAmount) {
      this.drawClippedLabel(
         this.modeSetting.getCurrentLocalizedMode(),
         amount + 3.0F,
         inputAmount + 1.75F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * firstAmount),
         super.animationSpeed - 1.0F,
         amount + 52.0F
      );
      float computedAmount = amount + 56.0F;
      float secondAmount = inputAmount + 2.5F;
      float textWidth = fun.shpak.ui.UiFonts.ICONS.getStringWidth("\ue313", super.animationSpeed / 2.0F) / 2.0F;
      float fontHeight = fun.shpak.ui.UiFonts.ICONS.getFontHeight(super.animationSpeed / 2.0F) / 2.0F;
      float thirdAmount = this.easingTimer.getProgress() * 180.0F;
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.ICONS), ThemeColorRegistry.getAlpha(ThemePalette.ICONS) * firstAmount);
      this.renderTextStyled("\ue313", computedAmount + 1.5F, secondAmount - 1.5F, color, super.animationSpeed - 1.0F, -135.0F + thirdAmount, computedAmount + 1.5F + textWidth, secondAmount - 1.5F + fontHeight);
      float progress = this.easingTimer.getProgress();
      this.renderTextStyled(
         "\ue313",
         computedAmount - 1.5F + (1.0F - progress),
         secondAmount + 1.5F - 0.5F,
         color,
         super.animationSpeed - 1.0F,
         45.0F - thirdAmount,
         computedAmount - 1.5F + (1.0F - progress) + textWidth,
         secondAmount + 1.5F - 0.5F + fontHeight
      );
   }

   @Override
   public EasingTimer getEasingTimer() {
      return this.easingTimer;
   }

   public void drawDropdownEntries(float inputX, float amount, float inputAmount, float firstAmount, float secondAmount) {
      float computedAmount = 0.0F;
      List modesList = this.modeSetting.getModesList();

      for (int index = 0; index < modesList.size(); index++) {
         this.easingTimers[index].setExpanded(((String)modesList.get(index)).equals(this.modeSetting.getCurrentMode()));
         this.easingTimers[index].setSpeed(0.3F);
         float thirdAmount = amount + 11.0F + computedAmount * secondAmount;
         int computedIndex = MathPrecisionHelper.isHovered(inputAmount, firstAmount, inputX, thirdAmount, 66.0F, 11.0F) && secondAmount > 0.0F ? 1 : 0;
         GlowOutlineBatchRenderer.drawRoundedRect(
            inputX,
            thirdAmount - 1.0F,
            66.0F,
            1.0F,
            0.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * secondAmount)
         );
         float progress = this.easingTimers[index].getProgress();
         if (progress > 0.0F || computedIndex != 0) {
            float alpha = progress > 0.0F ? 0.13725491F * progress * secondAmount : 0.05882353F * secondAmount;
            if (computedIndex != 0 && progress > 0.0F) {
               alpha = Math.min(1.0F, alpha + 0.039215688F * secondAmount);
            }

            GlowOutlineBatchRenderer.drawRoundedRectWithRadii(
               inputX,
               thirdAmount - 0.5F,
               66.0F,
               11.0F,
               index == modesList.size() - 1 ? new float[]{0.0F, 0.0F, 2.0F, 2.0F} : new float[]{0.0F, 0.0F, 0.0F, 0.0F},
               GlowGradientTable.multiplyAlpha(GlowGradientTable.rgba(255, 255, 255, 55), alpha)
            );
         }

         this.drawClippedLabel(
            this.modeSetting.getLocalizedMode((String)modesList.get(index)),
            inputX + 3.0F,
            thirdAmount + 4.5F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight((super.animationSpeed - 1.0F) / 2.0F) / 2.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * secondAmount),
            super.animationSpeed - 1.0F,
            inputX + 64.0F
         );
         computedAmount += 11.0F;
      }
   }

   @Override
   public boolean isVisible() {
      return this.modeSetting.isVisible();
   }
}
