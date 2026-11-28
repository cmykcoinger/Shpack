package fun.shpak.util.system;

import fun.shpak.module.api.Module;
import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.ui.component.ActionButtonControl;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.ActionSetting;
import fun.shpak.setting.Setting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.setting.RangeSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.ArrayList;
import java.util.List;

public class SettingComponent extends fun.shpak.ui.component.SettingControl {
   public final Module module;
   public final EasingTimer yAnim = new EasingTimer();
   public final EasingTimer yAnim2 = new EasingTimer();
   public final EasingTimer yAnim3 = new EasingTimer();
   public final EasingTimer[] easingTimers = new EasingTimer[]{new EasingTimer(), new EasingTimer()};
   public final List<fun.shpak.ui.component.SettingControl> animationTimers = new ArrayList<>();
   public boolean hovered;
   public boolean modernStyle;

   public SettingComponent(Module inputModule) {
      this.module = inputModule;
      this.updateLayout();
      float durationMs = inputModule.isEnabled() ? 1.0F : 0.0F;
      this.yAnim3.setFactor(durationMs);
      this.yAnim3.setDurationMs(durationMs);
      this.yAnim3.setProgress(durationMs);
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      if (this.modernStyle != ClickGuiModule.clickGuiModule.usesLegacySettingsStyle()) {
         this.updateLayout();
      }

      this.yAnim2.setExpanded(this.module.isExpanded());
      this.yAnim2.setSpeed(0.3F);
      this.yAnim.setExpanded(this.module.isExpanded());
      this.yAnim.setSpeed(0.36F);
      this.yAnim3.setExpanded(this.module.isEnabled());
      this.yAnim3.setSpeed(0.25F);
      this.drawBackground();
      this.updateAnimations();
      this.resetSetting();
      this.renderSettingComponent(amount, inputAmount, this.yAnim2.getProgress());
   }

   public List<fun.shpak.ui.component.SettingControl> getAnimationTimers() {
      return this.animationTimers;
   }

   public void setHovered(boolean enabled) {
      this.hovered = enabled;
   }

   public boolean isHovered() {
      return this.hovered;
   }

   public Module getModule() {
      return this.module;
   }

   @Override
   public void charTyped(char character, int index) {
      for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
         if (settingControl.isVisible()) {
            settingControl.charTyped(character, index);
         }
      }

      super.charTyped(character, index);
   }

   @Override
   public void keyPressed(int bindKey, int keyCode, int inputKeyCode) {
      if (!this.hovered) {
         for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
            if (settingControl.isVisible()) {
               settingControl.keyPressed(bindKey, keyCode, inputKeyCode);
            }
         }

         super.keyPressed(bindKey, keyCode, inputKeyCode);
      } else {
         if (bindKey != 330 && bindKey != 261 && bindKey != 256) {
            this.module.setKey(bindKey);
         } else {
            this.module.setKey(-1);
         }

         this.hovered = false;
      }
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (this.isMouseOverHeight(amount, inputAmount, 20.0F)) {
         if (index == 0) {
            this.module.toggle();
         }

         if (index == 2) {
            this.hovered = true;
         }

         if (this.hovered && index != 2) {
            this.module.setKey(KeyNameUtil.normalizeKeyCode(index));
            this.hovered = false;
            return;
         }

         if (index == 1 && this.animationTimers.stream().anyMatch(fun.shpak.ui.component.SettingControl::isVisible)) {
            boolean expanded = this.module.isExpanded();
            this.module.setExpanded(!this.module.isExpanded());
            if (!expanded && this.module.isExpanded() && super.moduleComponent != null) {
               this.expandAndScrollIntoView();
            }
         }
      }

      if (this.isMouseOver(amount, inputAmount) && this.module.isExpanded()) {
         for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
            if (settingControl.isVisible() && this.yAnim.getProgress() > 0.0F) {
               settingControl.mouseClicked(amount, inputAmount, index);
            }
         }
      }

      super.mouseClicked(amount, inputAmount, index);
   }

   @Override
   public void mouseReleased(float amount, float speed, int count) {
      for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
         settingControl.mouseReleased(amount, speed, count);
      }

      super.mouseReleased(amount, speed, count);
   }

   public void drawBackground() {
      float progress = this.yAnim3.getProgress();
      String currentMode = ClickGuiModule.clickGuiModule.getModuleBackgroundMode().getCurrentMode();
      int color = ThemeColorRegistry.getRawColor(ThemePalette.FIELD_INACTIVE);
      int computedColor = ThemeColorRegistry.getRawColor(ThemePalette.OUTLINE);
      int firstColor = ThemeColorRegistry.getColor(ThemePalette.MAIN_CLIENT);
      GlowOutlineBatchRenderer.drawRoundedRect(this.getX(), this.getY(), this.getWidth(), this.getHeight(), 4.0F, color);
      int index;
      int alpha;
      switch (currentMode) {
         case "Сплошной":
            index = 0;
            alpha = computedColor;
            break;
         case "Оттенок":
            index = GlowGradientTable.multiplyAlpha(firstColor, 0.06F + 0.16F * progress);
            alpha = GlowGradientTable.interpolateColor(computedColor, GlowGradientTable.multiplyAlpha(firstColor, 0.35F), progress);
            break;
         default:
            index = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.FIELD), ThemeColorRegistry.getAlpha(ThemePalette.FIELD) * progress);
            alpha = GlowGradientTable.interpolateColor(computedColor, ThemeColorRegistry.getColor(ThemePalette.FIELD), progress);
      }

      if (index >>> 24 != 0) {
         float factor = this.yAnim.getFactor();
         float amount = MathPrecisionHelper.clamp(4.0F - factor * 12.0F, 0.0F, 4.0F);
         GlowOutlineBatchRenderer.drawRoundedRectWithRadii(
            this.getX(),
            this.getY(),
            this.getWidth(),
            Math.min(20.0F, this.getHeight()),
            new float[]{4.0F, 4.0F, this.getHeight() > 20.5F ? amount : 4.0F, this.getHeight() > 20.5F ? amount : 4.0F},
            index
         );
      }

      GlowOutlineBatchRenderer.drawRoundedOutline(
         this.getX(), this.getY(), this.getWidth(), this.getHeight(), 4.5F, 0.3F, alpha, GlowGradientTable.getAlpha(computedColor) / 255.0F
      );
   }

   public void updateLayout() {
      this.modernStyle = ClickGuiModule.clickGuiModule.usesLegacySettingsStyle();

      for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
         if (settingControl instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl) {
            singleModeSettingControl.setExpanded();
         }

         if (settingControl instanceof ListComponent listComponent) {
            listComponent.setExpanded();
         }
      }

      this.animationTimers.clear();

      for (Setting setting : this.module.getSettings()) {
         if (setting instanceof SliderSetting sliderSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.SliderSettingControl(sliderSetting));
         }

         if (setting instanceof fun.shpak.setting.RangeSetting rangeSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.RangeSettingControl(rangeSetting));
         }

         if (setting instanceof fun.shpak.setting.TextSetting textInput) {
            this.animationTimers.add(new fun.shpak.ui.component.TextSettingControl(textInput));
         }

         if (setting instanceof BooleanSetting rainbowSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.BooleanSettingControl(rainbowSetting));
         }

         if (setting instanceof fun.shpak.setting.ActionSetting actionSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.ActionButtonControl(actionSetting));
         }

         if (setting instanceof fun.shpak.setting.KeybindSetting keybindSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.KeybindSettingControl(keybindSetting));
         }

         if (setting instanceof fun.shpak.setting.SingleModeSetting singleModeSetting) {
            this.animationTimers.add(this.modernStyle ? new fun.shpak.ui.component.SingleModeSettingControl(singleModeSetting) : new fun.shpak.ui.component.ModeChipSettingControl(singleModeSetting));
         }

         if (setting instanceof fun.shpak.setting.MultiToggleSetting multiToggleSetting) {
            this.animationTimers.add(this.modernStyle ? new ListComponent(multiToggleSetting) : new fun.shpak.ui.component.ModeChipSettingControl(multiToggleSetting));
         }

         if (setting instanceof fun.shpak.setting.ColorSetting firstColorSetting) {
            this.animationTimers.add(new fun.shpak.ui.component.ColorSettingControl(firstColorSetting));
         }

         if (setting instanceof ModeSettingHolder modeSettingHolder) {
            this.animationTimers.add(new ActionButtonComponent(modeSettingHolder));
         }
      }
   }

   public void updateAnimations() {
      int key = this.module.getKey();
      this.easingTimers[0].setExpanded(this.hovered);
      this.easingTimers[0].setSpeed(0.25F);
      this.easingTimers[1].setExpanded(this.hovered);
      this.easingTimers[1].setSpeed(0.25F);
      float progress = this.easingTimers[0].getProgress();
      if (progress != 0.0F) {
         float alpha = this.easingTimers[1].getProgress();
         String text = key != -1 ? KeyNameUtil.getKeyName(key) : "N/A";
         float textWidth = fun.shpak.ui.UiFonts.ICONS.getStringWidth("\uf028", 6.0F);
         float computedWidth = 3.5F + textWidth + 2.5F + fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, 6.0F) + 3.5F;
         boolean enabled = this.animationTimers.stream().anyMatch(fun.shpak.ui.component.SettingControl::isVisible);
         float computedX = this.getX() + this.getWidth() - computedWidth - (enabled ? 18 : 4);
         float computedY = this.getY() + 4.0F;
         int color = GlowGradientTable.interpolateColor(
            ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD_ACTIV), alpha
         );
         int computedColor = GlowGradientTable.interpolateColor(
            ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE),
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE), alpha),
            alpha
         );
         int firstColor = ThemeColorRegistry.getRawColor(ThemePalette.TEXT);
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX, computedY, computedWidth, 12.0F, 2.0F, GlowGradientTable.multiplyAlpha(color, GlowGradientTable.getAlpha(color) / 255.0F * progress)
         );
         GlowOutlineBatchRenderer.drawRoundedOutline(
            computedX,
            computedY,
            computedWidth,
            12.0F,
            2.0F,
            0.05F,
            GlowGradientTable.multiplyAlpha(computedColor, GlowGradientTable.getAlpha(computedColor) / 255.0F * progress),
            ThemeColorRegistry.getRawAlpha(ThemePalette.SETTINGS_OUTLINE) * progress
         );
         float firstY = this.getY() + fun.shpak.ui.UiFonts.REGULAR.getFontHeight(6.0F) / 2.0F + 3.5F;
         fun.shpak.ui.UiFonts.ICONS
            .drawCenteredString(
               "\uf028",
               computedX + 3.5F,
               firstY,
               GlowGradientTable.multiplyAlpha(
                  ThemeColorRegistry.getRawColor(ThemePalette.ICONS),
                  GlowGradientTable.getAlpha(ThemeColorRegistry.getRawColor(ThemePalette.ICONS)) / 255.0F * progress
               ),
               6.0F
            );
         fun.shpak.ui.UiFonts.REGULAR
            .drawCenteredString(
               text, computedX + 3.5F + textWidth + 2.5F, firstY, GlowGradientTable.multiplyAlpha(firstColor, GlowGradientTable.getAlpha(firstColor) / 255.0F * progress), 6.0F
            );
      }
   }

   public void renderSettingComponent(float amount, float inputAmount, float firstAmount) {
      ComponentLayoutHelper.pushLayoutScissor(this.getX() + 0.5F, this.getY() + 20.0F, this.getWidth() - 1.0F, this.getHeight() - 20.0F);
      float computedY = this.getY() + 20.0F;
      float computedAmount = 0.0F;
      fun.shpak.ui.component.SettingControl settingControl = null;

      for (int index = this.animationTimers.size() - 1; index >= 0; index--) {
         if (this.animationTimers.get(index).isVisible()) {
            settingControl = this.animationTimers.get(index);
            break;
         }
      }

      for (fun.shpak.ui.component.SettingControl inputSettingControl : this.animationTimers) {
         float boxHeight = inputSettingControl.getBoxHeight();
         if (boxHeight > 0.0F) {
            float firstY = computedY + computedAmount;
            if (firstAmount > 0.0F) {
               inputSettingControl.setX(this.getX());
               inputSettingControl.setY(firstY);
               inputSettingControl.setWidth(this.getWidth());
               inputSettingControl.animationFinished = ((((inputSettingControl == settingControl ? 1 : 0)) & 1) != 0);
               inputSettingControl.render(amount, inputAmount, firstAmount * boxHeight * this.yAnim.getFactor());
            }

            computedAmount += inputSettingControl.getHeight() * boxHeight;
         }
      }

      ComponentLayoutHelper.popLayoutScissor();
   }

   public float getExpandedContentHeight() {
      float result = 20.0F;

      for (fun.shpak.ui.component.SettingControl settingControl : this.animationTimers) {
         if (settingControl.isVisible()) {
            result += settingControl.getHeight();
         }
      }

      return result;
   }

   public void expandAndScrollIntoView() {
      super.moduleComponent.setActiveSettingComponent(this);
      super.moduleComponent.updateContentHeight();
      float amount = this.getExpandedContentHeight();
      float computedAmount = super.moduleComponent.getHeight() - 28.0F;
      float componentAlpha = super.moduleComponent.getComponentAlpha();
      float computedY = this.getY() - (super.moduleComponent.getY() + 28.0F) - componentAlpha;
      float firstAmount = computedY + amount;
      if (firstAmount > computedAmount - componentAlpha) {
         float computedComponentAlpha = -(firstAmount - computedAmount) - 10.0F;
         super.moduleComponent.setComponentAlpha(computedComponentAlpha);
      }
   }

   public void resetSetting() {
      float computedX = this.getX() + 6.0F;
      float fontSize = 8.0F;
      float computedY = this.getY() + (18.0F - fun.shpak.ui.UiFonts.MEDIUM.getFontHeight(fontSize)) / 2.0F;
      int color = ThemeColorRegistry.getColor(ThemePalette.TEXT);
      if (!ClickGuiModule.clickGuiModule.getModuleBackgroundMode().is("Тема")) {
         color = GlowGradientTable.interpolateColor(ThemeColorRegistry.getColor(ThemePalette.TEXT_INACTIVE), color, this.yAnim3.getProgress());
      }

      fun.shpak.ui.UiFonts.MEDIUM.drawCenteredString(this.module.getLocalizedName(), computedX, computedY, color, fontSize);
      float fontHeight = 10.0F;
      float textWidth = fun.shpak.ui.UiFonts.ICONS.getStringWidth("\ue313", fontHeight);
      float computedFontHeight = fun.shpak.ui.UiFonts.ICONS.getFontHeight(fontHeight);
      float firstX = this.getX() + this.getWidth() - 6.0F - textWidth;
      float firstY = this.getY() + (20.0F - computedFontHeight) / 2.0F - 0.5F;
      float amount = firstX + textWidth / 2.0F;
      float computedAmount = firstY + computedFontHeight / 2.0F;
      float factor = 180.0F * this.yAnim.getFactor();
      boolean enabled = this.animationTimers.stream().anyMatch(fun.shpak.ui.component.SettingControl::isVisible);
      if (enabled) {
         fun.shpak.ui.UiFonts.ICONS.drawStringShadowDetailed("\ue313", firstX, firstY, ThemeColorRegistry.getColor(ThemePalette.ICONS), fontHeight, factor, amount, computedAmount);
      }
   }

   @Override
   public EasingTimer getEasingTimer() {
      return this.yAnim;
   }
}
