package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class KeybindSettingControl extends fun.shpak.ui.component.SettingControl {
   public final fun.shpak.setting.KeybindSetting keybindSetting;
   public boolean listeningForKey;
   public final EasingTimer[] easingTimers = new EasingTimer[]{new EasingTimer()};

   public KeybindSettingControl(fun.shpak.setting.KeybindSetting inputKeybindSetting) {
      this.keybindSetting = inputKeybindSetting;
      this.setHeight(ClickGuiModule.clickGuiModule.usesLegacySettingsStyle() ? 18.0F : 16.0F);
   }

   public static String formatKeyName(int count) {
      return count != -1 ? KeyNameUtil.getKeyName(count) : "N/A";
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      this.easingTimers[0].setExpanded(this.listeningForKey);
      this.easingTimers[0].setSpeed(0.25F);
      float progress = this.easingTimers[0].getProgress();
      String text = formatKeyName(this.keybindSetting.getKeyCode());
      float textWidth = fun.shpak.ui.UiFonts.ICONS.getStringWidth("\uf028", 6.0F);
      float computedWidth = 3.5F + textWidth + 2.5F + fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, 6.0F) + 3.5F;
      float computedX = this.getX() + this.getWidth() - computedWidth - 5.0F;
      float computedY = this.getY() + this.getHeight() / 2.0F - 6.5F;
      int color = GlowGradientTable.interpolateColor(
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD), ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD_ACTIV), progress
      );
      int computedColor = GlowGradientTable.interpolateColor(
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE),
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE), 255.0F),
         progress
      );
      int firstColor = GlowGradientTable.interpolateColor(ThemeColorRegistry.getRawColor(ThemePalette.TEXT), GlowGradientTable.rgba(255, 255, 255, 255), progress);
      int secondColor = GlowGradientTable.interpolateColor(ThemeColorRegistry.getRawColor(ThemePalette.ICONS), GlowGradientTable.rgba(255, 255, 255, 255), progress);
      GlowOutlineBatchRenderer.drawRoundedRect(
         computedX, computedY, computedWidth, 12.0F, 2.0F, GlowGradientTable.multiplyAlpha(color, GlowGradientTable.getAlpha(color) / 255.0F * firstAmount)
      );
      GlowOutlineBatchRenderer.drawRoundedOutline(
         computedX, computedY, computedWidth, 12.0F, 2.0F, 0.05F, GlowGradientTable.multiplyAlpha(computedColor, GlowGradientTable.getAlpha(computedColor) / 255.0F * firstAmount), firstAmount
      );
      float firstY = computedY + fun.shpak.ui.UiFonts.REGULAR.getFontHeight(6.0F) / 2.0F - 0.5F;
      fun.shpak.ui.UiFonts.ICONS
         .drawCenteredString("\uf028", computedX + 3.5F, firstY, GlowGradientTable.multiplyAlpha(secondColor, GlowGradientTable.getAlpha(secondColor) / 255.0F * firstAmount), 6.0F);
      fun.shpak.ui.UiFonts.REGULAR
         .drawCenteredString(
            text, computedX + 3.5F + textWidth + 2.5F, firstY, GlowGradientTable.multiplyAlpha(firstColor, GlowGradientTable.getAlpha(firstColor) / 255.0F * firstAmount), 6.0F
         );
      float computedAmount = super.modeDropdown != null ? computedX - 25.0F : computedX - 10.0F;
      this.renderText(this.keybindSetting.getLocalizedName(), computedAmount, firstAmount);
      if (super.modeDropdown != null) {
         this.layoutDropdown(computedX - 15.0F);
         this.setBounds(computedX - 15.0F, amount, inputAmount, firstAmount);
      }
   }

   public void setListeningForKey(boolean enabled) {
      this.listeningForKey = enabled;
   }

   public fun.shpak.setting.KeybindSetting getKeybindHolder() {
      return this.keybindSetting;
   }

   @Override
   public void charTyped(char character, int index) {
      this.handleCharTyped(character, index);
      super.charTyped(character, index);
   }

   public boolean isListeningForKey() {
      return this.listeningForKey;
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.handleKeyPressed(keyCode, inputKeyCode, firstKeyCode);
      if (this.listeningForKey && keyCode != 261 && keyCode != 256) {
         this.keybindSetting.setKeyCode(keyCode);
         this.listeningForKey = false;
      }

      super.keyPressed(keyCode, inputKeyCode, firstKeyCode);
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      String keyCode = formatKeyName(this.keybindSetting.getKeyCode());
      float textWidth = fun.shpak.ui.UiFonts.ICONS.getStringWidth("\uf028", 6.0F);
      float computedTextWidth = 3.5F + textWidth + 2.5F + fun.shpak.ui.UiFonts.REGULAR.getStringWidth(keyCode, 6.0F) + 3.5F;
      float computedX = this.getX() + this.getWidth() - computedTextWidth - 6.5F;
      float computedY = this.getY() + this.getHeight() / 2.0F - 6.0F;
      if (!this.handleMouseClick(computedX - 15.0F, amount, inputAmount, index)) {
         if (amount >= computedX && amount <= computedX + computedTextWidth && inputAmount >= computedY && inputAmount <= computedY + 12.0F && index == 0) {
            this.listeningForKey = ((((!this.listeningForKey ? 1 : 0)) & 1) != 0);
         }

         if (this.listeningForKey && index >= 1) {
            this.keybindSetting.setKeyCode(KeyNameUtil.normalizeKeyCode(index));
            this.listeningForKey = false;
         }

         super.mouseClicked(amount, inputAmount, index);
      }
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      super.mouseReleased(amount, inputAmount, index);
   }

   @Override
   public boolean isVisible() {
      return this.keybindSetting.isVisible();
   }
}
