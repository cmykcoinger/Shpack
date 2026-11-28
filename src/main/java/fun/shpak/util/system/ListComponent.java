package fun.shpak.util.system;

import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.Setting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.List;
import java.util.stream.Collectors;

public class ListComponent extends fun.shpak.ui.component.SettingControl {
   public static ListComponent currentExpandedList = null;
   public final fun.shpak.setting.MultiToggleSetting modeSetting;
   public final EasingTimer easingTimer = new EasingTimer();
   public final EasingTimer[] easingTimers;
   public boolean expanded;

   public ListComponent(fun.shpak.setting.MultiToggleSetting multiToggleSetting) {
      this.modeSetting = multiToggleSetting;
      List list = multiToggleSetting.getModes();
      this.easingTimers = new EasingTimer[list.size()];

      for (int index = 0; index < list.size(); index++) {
         this.easingTimers[index] = new EasingTimer();
         this.easingTimers[index].setExpanded(((BooleanSetting)list.get(index)).get());
      }

      this.setHeight(18.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      float computedX = this.getDropdownX();
      float computedY = this.getExpandedHeight();
      this.renderText(this.modeSetting.getLocalizedName(), super.modeDropdown != null ? computedX - 19.0F : computedX - 4.0F, firstAmount);
      this.layoutDropdown(computedX - 15.0F);
      this.setBounds(computedX - 15.0F, amount, inputAmount, firstAmount);
      if (this.easingTimer.getProgress() < 1.0F) {
         this.drawDropdownFrame(computedX, computedY, 11.0F, firstAmount);
         this.drawSelectionSummary(computedX, computedY, firstAmount);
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

   public boolean isMouseOverList(float amount, float inputAmount) {
      return this.expanded
         && !(this.easingTimer.getProgress() <= 0.0F)
         && MathPrecisionHelper.isHovered(
            amount, inputAmount, this.getDropdownX(), this.getExpandedHeight(), 66.0F, 11.0F + this.modeSetting.getModes().size() * 12 * this.easingTimer.getProgress()
         );
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (index != 0 && index != 1) {
         if (this.expanded) {
            this.expanded = false;
         }

         super.mouseClicked(amount, inputAmount, index);
      } else {
         float size = this.getDropdownX();
         float expandedHeight = this.getExpandedHeight();
         if (!this.handleMouseClick(size - 15.0F, amount, inputAmount, index)) {
            if (MathPrecisionHelper.isHovered(amount, inputAmount, size, expandedHeight, 66.0F, 11.0F)) {
               this.expanded = ((((!this.expanded ? 1 : 0)) & 1) != 0);
               if (this.expanded && currentExpandedList != null && currentExpandedList != this) {
                  currentExpandedList.setDropdownExpanded(false);
               }

               if (this.expanded) {
                  currentExpandedList = this;
               }
            } else if (this.expanded && this.easingTimer.getProgress() > 0.0F) {
               float modes = 11.0F + this.modeSetting.getModes().size() * 12 * this.easingTimer.getProgress();
               if (MathPrecisionHelper.isHovered(amount, inputAmount, size, expandedHeight, 66.0F, modes)) {
                  float computedAmount = 0.0F;

                  for (BooleanSetting booleanSetting : this.modeSetting.getModes()) {
                     if (MathPrecisionHelper.isHovered(amount, inputAmount, size, expandedHeight + 12.0F + computedAmount * this.easingTimer.getFactor(), 66.0F, 12.0F)) {
                        booleanSetting.set(!booleanSetting.get());
                        return;
                     }

                     computedAmount += 12.0F;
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

   public void setExpanded() {
      this.expanded = false;
      if (currentExpandedList == this) {
         currentExpandedList = null;
      }

      this.easingTimer.setFactor(0.0F);
      this.easingTimer.setProgress(0.0F);
   }

   public void drawDropdownBackground(float amount, float inputAmount) {
      float alpha = this.easingTimer.getProgress();
      if (!(alpha <= 0.0F)) {
         float computedX = this.getDropdownX();
         float computedY = this.getExpandedHeight();
         List modes = this.modeSetting.getModes();
         float computedHeight = 11.0F + modes.size() * 12 * alpha;
         GlowOutlineBatchRenderer.renderGlowEffect(computedX, computedY, 66.0F, computedHeight, 2.0F, ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), alpha);
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX + 53.0F,
            computedY,
            0.75F,
            11.0F,
            0.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * alpha)
         );
         GlowOutlineBatchRenderer.drawRoundedOutline(
            computedX,
            computedY,
            66.0F,
            computedHeight,
            2.0F,
            0.025F,
            ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE),
            ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE)
         );
         this.drawSelectionSummary(computedX, computedY, alpha);
         this.drawDropdownEntries(computedX, computedY, amount, inputAmount, alpha);
      }
   }

   public void setDropdownExpanded(boolean enabled) {
      this.expanded = enabled;
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      super.mouseReleased(amount, inputAmount, index);
   }

   public void toggleListExpansion() {
      this.easingTimer.setExpanded(this.expanded);
      this.easingTimer.setSpeed(0.36F);
   }

   public void drawDropdownFrame(float inputAmount, float speed, float dist, float amount) {
      GlowOutlineBatchRenderer.drawRoundedRect(
         inputAmount,
         speed,
         66.0F,
         dist,
         2.0F,
         GlowGradientTable.multiplyAlpha(
            ThemeColorRegistry.getColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_FIELD) * amount
         )
      );
      GlowOutlineBatchRenderer.drawRoundedRect(
         inputAmount + 53.0F,
         speed,
         0.75F,
         11.0F,
         0.0F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * amount)
      );
      GlowOutlineBatchRenderer.drawRoundedOutline(
         inputAmount,
         speed,
         66.0F,
         dist,
         2.0F,
         0.025F,
         GlowGradientTable.multiplyAlpha(
            ThemeColorRegistry.getColor(ThemePalette.SETTINGS_OUTLINE), ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE)
         ),
         ThemeColorRegistry.getAlpha(ThemePalette.SETTINGS_OUTLINE) * amount
      );
   }

   public void drawDropdownEntries(float inputX, float amount, float inputAmount, float firstAmount, float alpha) {
      if (!(alpha < 0.01F)) {
         float computedAmount = 0.0F;
         List modes = this.modeSetting.getModes();

         for (int index = 0; index < modes.size(); index++) {
            BooleanSetting booleanSetting = (BooleanSetting)modes.get(index);
            this.easingTimers[index].setExpanded(booleanSetting.get());
            this.easingTimers[index].setSpeed(booleanSetting.get() ? 0.45F : 0.2F);
            float secondAmount = amount + 12.0F + computedAmount * alpha;
            int computedIndex = MathPrecisionHelper.isHovered(inputAmount, firstAmount, inputX, secondAmount, 66.0F, 12.0F) && alpha > 0.0F ? 1 : 0;
            GlowOutlineBatchRenderer.drawRoundedRect(
               inputX,
               secondAmount - 1.0F,
               66.0F,
               1.0F,
               0.0F,
               GlowGradientTable.multiplyAlpha(
                  ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * alpha
               )
            );
            float progress = this.easingTimers[index].getProgress();
            if (progress > 0.0F || computedIndex != 0) {
               float computedAlpha = progress > 0.0F ? 0.13725491F * progress * alpha : 0.05882353F * alpha;
               if (computedIndex != 0 && progress > 0.0F) {
                  computedAlpha = Math.min(1.0F, computedAlpha + 0.039215688F * alpha);
               }

               GlowOutlineBatchRenderer.drawRoundedRectWithRadii(
                  inputX,
                  secondAmount - 0.5F,
                  66.0F,
                  12.0F,
                  index == modes.size() - 1 ? new float[]{0.0F, 0.0F, 2.0F, 2.0F} : new float[]{0.0F, 0.0F, 0.0F, 0.0F},
                  GlowGradientTable.multiplyAlpha(GlowGradientTable.rgba(255, 255, 255, progress > 0.0F ? 55 : 25), computedAlpha)
               );
            }

            this.drawClippedLabel(
               booleanSetting.getLocalizedName(),
               inputX + 3.0F,
               secondAmount + 1.5F,
               GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), alpha),
               super.animationSpeed - 1.0F,
               inputX + (progress > 0.2 ? 55 : 64)
            );
            if (progress > 0.0F) {
               this.renderTextClipped(
                  "\ue5ca",
                  inputX + 57.0F,
                  secondAmount + 2.0F,
                  GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.ICONS), progress * alpha),
                  super.animationSpeed - 1.0F
               );
            }

            computedAmount += 12.0F;
         }
      }
   }

   public float getDropdownX() {
      return this.getX() + this.getWidth() - 71.0F;
   }

   public void drawSelectionSummary(float amount, float inputAmount, float firstAmount) {
      String modes = this.modeSetting.getModes().stream().filter(BooleanSetting::get).map(Setting::getLocalizedName).collect(Collectors.joining(", "));
      if (modes.isEmpty()) {
         modes = "Пусто";
      }

      this.drawClippedLabel(
         modes,
         amount + 3.0F,
         inputAmount + 1.75F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * firstAmount),
         super.animationSpeed - 1.0F,
         amount + 52.0F
      );
      this.renderListEntry(
         amount + 59.5F,
         inputAmount + 5.5F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.ICONS), ThemeColorRegistry.getAlpha(ThemePalette.ICONS) * firstAmount),
         firstAmount
      );
   }

   public float getExpandedHeight() {
      return this.getY() + this.getHeight() / 2.0F - 6.0F;
   }

   public void renderListEntry(float amount, float inputAmount, int color, float firstAmount) {
      float progress = this.easingTimer.getProgress();
      float computedWidth = 7.0F;
      float computedHeight = 1.4F;
      float computedAmount = 1.0F;
      float secondAmount = computedHeight + 1.0F;
      float thirdAmount = inputAmount - (3.0F * computedHeight + 2.0F * computedAmount) / 2.0F + computedHeight / 2.0F;
      float fourthAmount = amount - 3.0F * secondAmount / 2.0F + secondAmount / 2.0F;
      int index = GuiComponent.CLIENT.player != null && GuiComponent.CLIENT.player.age % 10 <= 5 ? 1 : 0;

      for (int computedIndex = 0; computedIndex < 3; computedIndex++) {
         float posY2 = amount + progress * (fourthAmount + computedIndex * secondAmount - amount);
         float posY3 = thirdAmount + computedIndex * (computedHeight + computedAmount) + progress * (inputAmount - (thirdAmount + computedIndex * (computedHeight + computedAmount)));
         float outlineFeather = progress * 90.0F * (computedIndex == 1 ? -1.0F : 1.0F);
         if (index != 0) {
            outlineFeather = -outlineFeather;
         }

         GlowOutlineBatchRenderer.setFeatherOrigin(posY2, posY3, outlineFeather);
         GlowOutlineBatchRenderer.drawRoundedRect(
            posY2 - computedWidth / 2.0F, posY3 - computedHeight / 2.0F, computedWidth, computedHeight, 0.5F, GlowGradientTable.multiplyAlpha(color, GlowGradientTable.toRgbaFloats(color)[3] * firstAmount)
         );
         GlowOutlineBatchRenderer.resetFeather();
      }
   }

   @Override
   public boolean isVisible() {
      return this.modeSetting.isVisible();
   }
}
