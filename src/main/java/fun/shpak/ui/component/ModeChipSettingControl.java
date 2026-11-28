package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.Setting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.ArrayList;
import java.util.List;

public class ModeChipSettingControl extends fun.shpak.ui.component.SettingControl {

   public final Setting setting;
   public final List<fun.shpak.ui.component.ModeChipSettingControl.ModeEntry> modeEntries = new ArrayList<>();
   public float targetHeight = 29.5F;
   public long lastFrameNanos = System.nanoTime();

   public ModeChipSettingControl(fun.shpak.setting.SingleModeSetting singleModeSetting) {
      this.setting = singleModeSetting;

      for (String inputModeName : singleModeSetting.getModesList()) {
         this.modeEntries.add(new fun.shpak.ui.component.ModeChipSettingControl.ModeEntry(inputModeName, null, singleModeSetting.is(inputModeName)));
      }

      this.setHeight(this.targetHeight);
   }

   public ModeChipSettingControl(fun.shpak.setting.MultiToggleSetting multiToggleSetting) {
      this.setting = multiToggleSetting;

      for (BooleanSetting booleanSetting : multiToggleSetting.getModes()) {
         this.modeEntries.add(new fun.shpak.ui.component.ModeChipSettingControl.ModeEntry(null, booleanSetting, booleanSetting.get()));
      }

      this.setHeight(this.targetHeight);
   }

   @Override
   public void render(float amount, float inputAmount, float alpha) {
      super.render(amount, inputAmount, alpha);
      float computedAmount = this.getFrameDeltaSeconds();
      this.updateVisuals(1.0F - (float)Math.exp(-computedAmount * 25.0F));
      float firstAmount = 1.0F - (float)Math.exp(-computedAmount * 14.0F);
      this.setHeight(this.getHeight() + (this.targetHeight - this.getHeight()) * firstAmount);
      float computedX = super.x + 5.0F;
      float secondAmount = super.width - 10.0F;
      float fontHeight = fun.shpak.ui.UiFonts.REGULAR.getFontHeight(6.5F);
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * alpha);
      String text = this.getSelectionSummary();
      float textWidth = fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, 6.5F);
      float computedY = super.y + 7.0F - fontHeight / 2.0F - 1.0F;
      this.drawClippedLabel(this.setting.getLocalizedName(), computedX, computedY, color, 13.0F, computedX + secondAmount - textWidth - 4.0F);
      fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, computedX + secondAmount - textWidth, computedY, color, 6.5F);

      for (fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry : this.modeEntries) {
         if (this.isEntryVisible(modeEntry)) {
            modeEntry.hoverAnimation.setExpanded(this.isEntryHovered(modeEntry, amount, inputAmount));
            modeEntry.hoverAnimation.setSpeed(0.4F);
            modeEntry.hoverProgress = Math.max(0.0F, modeEntry.hoverProgress - computedAmount * 4.0F);
            float progress = modeEntry.hoverAnimation.getProgress();
            float computedProgress = MathPrecisionHelper.clamp(modeEntry.easingTimer.getProgress(), 0.0F, 1.0F);
            float thirdAmount = smoothstep(computedProgress);
            float fourthAmount = (float)Math.sin(Math.PI * computedProgress) * (this.isEntrySelected(modeEntry) ? 0.08F : -0.04F);
            float fifthAmount = getWidth(thirdAmount) + fourthAmount;
            String computedText = this.getEntryLabel(modeEntry);
            float computedWidth = this.getEntryWidth(computedText, fifthAmount, secondAmount);
            float computedHeight = 12.5F * fifthAmount;
            float firstX = computedX + modeEntry.tabX + (modeEntry.tabWidth - computedWidth) / 2.0F;
            float firstY = super.y + modeEntry.tabY + (12.5F - computedHeight) / 2.0F;
            float radius = 2.5F * fifthAmount;
            int computedColor = GlowGradientTable.interpolateColor(-13092808, ThemeColorRegistry.getRawColor(ThemePalette.FIELD_INACTIVE), thirdAmount);
            computedColor = GlowGradientTable.interpolateColor(computedColor, -1, 0.35F * modeEntry.hoverProgress);
            GlowOutlineBatchRenderer.drawRoundedRect(firstX, firstY, computedWidth, computedHeight, radius, GlowGradientTable.multiplyAlpha(computedColor, alpha));
            int firstColor = calculateColorAlpha(thirdAmount);
            GlowOutlineBatchRenderer.drawRoundedRect(
               firstX, firstY, computedWidth, computedHeight, radius, GlowGradientTable.multiplyAlpha(firstColor, GlowGradientTable.getAlpha(firstColor) / 255.0F * alpha)
            );
            int secondColor = GlowGradientTable.interpolateColor(GlowGradientTable.interpolateColor(-6381922, -2829100, progress), -1, thirdAmount);
            float fontSize = 7.0F * fifthAmount;
            float sixthAmount = 5.0F * fifthAmount;
            float secondY = firstY + computedHeight / 2.0F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(fontSize) / 2.0F - 0.5F * fifthAmount;
            float seventhAmount = firstX + computedWidth - sixthAmount;
            float computedTextWidth = fun.shpak.ui.UiFonts.REGULAR.getStringWidth(computedText, fontSize);
            if (fun.shpak.ui.UiFonts.REGULAR.getStringWidth(computedText, 7.0F) + 10.0F > secondAmount) {
               fun.shpak.ui.UiFonts.REGULAR.drawClippedText(computedText, firstX + sixthAmount, secondY, GlowGradientTable.multiplyAlpha(secondColor, alpha), fontSize, seventhAmount, 6.0F);
            } else {
               fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(computedText, firstX + (computedWidth - computedTextWidth) / 2.0F, secondY, GlowGradientTable.multiplyAlpha(secondColor, alpha), fontSize);
            }
         }
      }
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (index == 0) {
         for (fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry : this.modeEntries) {
            if (this.isEntryVisible(modeEntry) && this.isEntryHovered(modeEntry, amount, inputAmount)) {
               if (modeEntry.booleanSetting != null) {
                  modeEntry.booleanSetting.set(!modeEntry.booleanSetting.get());
               } else {
                  ((fun.shpak.setting.SingleModeSetting)this.setting).setMode(modeEntry.modeName);
               }

               modeEntry.hoverProgress = 1.0F;
               return;
            }
         }
      }

      super.mouseClicked(amount, inputAmount, index);
   }

   @Override
   public void updateVisuals(float amount) {
      float computedAmount = super.width - 10.0F;
      float firstAmount = 0.0F;
      int tabIndex = 0;

      for (fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry : this.modeEntries) {
         if (!this.isEntryVisible(modeEntry)) {
            modeEntry.layoutInitialized = false;
         } else {
            modeEntry.easingTimer.setExpanded(this.isEntrySelected(modeEntry));
            modeEntry.easingTimer.setSpeed(0.4F);
            float entryWidth = this.getEntryWidth(this.getEntryLabel(modeEntry), 1.0F, computedAmount);
            if (firstAmount > 0.0F && firstAmount + entryWidth > computedAmount) {
               firstAmount = 0.0F;
               tabIndex++;
            }

            modeEntry.tabIndex = tabIndex;
            firstAmount += entryWidth + 3.0F;
         }
      }

      float tabX = 0.0F;
      int index = 0;

      for (fun.shpak.ui.component.ModeChipSettingControl.ModeEntry firstModeEntry : this.modeEntries) {
         if (this.isEntryVisible(firstModeEntry)) {
            if (firstModeEntry.tabIndex != index) {
               index = firstModeEntry.tabIndex;
               tabX = 0.0F;
            }

            float progress = smoothstep(MathPrecisionHelper.clamp(firstModeEntry.easingTimer.getProgress(), 0.0F, 1.0F));
            firstModeEntry.tabWidth = this.getEntryWidth(this.getEntryLabel(firstModeEntry), getWidth(progress), computedAmount);
            float tabY = 14.0F + firstModeEntry.tabIndex * 15.5F;
            if (!firstModeEntry.layoutInitialized) {
               firstModeEntry.tabX = tabX;
               firstModeEntry.tabY = tabY;
               firstModeEntry.layoutInitialized = true;
            }

            firstModeEntry.tabX = firstModeEntry.tabX + (tabX - firstModeEntry.tabX) * amount;
            firstModeEntry.tabY = firstModeEntry.tabY + (tabY - firstModeEntry.tabY) * amount;
            tabX += firstModeEntry.tabWidth + 3.0F;
         }
      }

      this.targetHeight = 14.0F + tabIndex * 15.5F + 12.5F + 3.0F;
   }

   public float getFrameDeltaSeconds() {
      long computedLastFrameNanos = System.nanoTime();
      float frameDeltaSeconds = Math.min((float)(computedLastFrameNanos - this.lastFrameNanos) / 1.0E9F, 0.1F);
      this.lastFrameNanos = computedLastFrameNanos;
      return frameDeltaSeconds;
   }

   public String getSelectionSummary() {
      if (this.setting instanceof fun.shpak.setting.SingleModeSetting singleModeSetting) {
         return singleModeSetting.getCurrentLocalizedMode();
      } else {
         long timestamp = this.modeEntries.stream().filter(this::isEntryVisible).count();
         long computedTimestamp = this.modeEntries.stream().filter(modeEntry -> this.isEntryVisible(modeEntry) && modeEntry.booleanSetting.get()).count();
         return computedTimestamp + "/" + timestamp;
      }
   }

   public boolean isEntryHovered(fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry, float amount, float inputAmount) {
      return MathPrecisionHelper.isHovered(amount, inputAmount, super.x + 5.0F + modeEntry.tabX, super.y + modeEntry.tabY, modeEntry.tabWidth, 12.5F);
   }

   public static float smoothstep(float amount) {
      return amount * amount * (3.0F - 2.0F * amount);
   }

   public static int calculateColorAlpha(float amount) {
      return ClickGuiModule.clickGuiModule.getModuleBackgroundMode().is("Оттенок")
         ? GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.MAIN_CLIENT), 0.22F * amount)
         : GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.FIELD), ThemeColorRegistry.getAlpha(ThemePalette.FIELD) * amount);
   }

   public static float getWidth(float amount) {
      return 0.93F + 0.06999999F * amount;
   }

   public String getEntryLabel(fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry) {
      return modeEntry.booleanSetting != null ? modeEntry.booleanSetting.getLocalizedName() : ((fun.shpak.setting.SingleModeSetting)this.setting).getLocalizedMode(modeEntry.modeName);
   }

   public boolean isEntryVisible(fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry) {
      return modeEntry.booleanSetting == null || modeEntry.booleanSetting.isVisible();
   }

   public boolean isEntrySelected(fun.shpak.ui.component.ModeChipSettingControl.ModeEntry modeEntry) {
      return modeEntry.booleanSetting != null ? modeEntry.booleanSetting.get() : ((fun.shpak.setting.SingleModeSetting)this.setting).is(modeEntry.modeName);
   }

   public float getEntryWidth(String text, float amount, float speed) {
      float dist = Math.max(17.0F, fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, 7.0F) + 10.0F) * amount;
      return Math.min(speed, dist);
   }

   @Override
   public boolean isVisible() {
      return this.setting.isVisible();
   }

   public static final class ModeEntry {
      public final String modeName;
      public final BooleanSetting booleanSetting;
      public final EasingTimer easingTimer = new EasingTimer();
      public final EasingTimer hoverAnimation = new EasingTimer();
      public int tabIndex;
      public float tabX;
      public float tabY;
      public float tabWidth;
      public float hoverProgress;
      public boolean layoutInitialized;

      public ModeEntry(String inputModeName, BooleanSetting inputBooleanSetting, boolean enabled) {
         this.modeName = inputModeName;
         this.booleanSetting = inputBooleanSetting;
         float durationMs = enabled ? 1.0F : 0.0F;
         this.easingTimer.setFactor(durationMs);
         this.easingTimer.setDurationMs(durationMs);
         this.easingTimer.setProgress(durationMs);
      }
   }
}
