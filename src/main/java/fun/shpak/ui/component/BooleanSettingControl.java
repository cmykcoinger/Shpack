package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class BooleanSettingControl extends fun.shpak.ui.component.SettingControl {

   public final EasingTimer yAnim = new EasingTimer();
   public final EasingTimer yAnim2 = new EasingTimer();
   public final BooleanSetting rainbowSetting;

   public BooleanSettingControl(BooleanSetting booleanSetting) {
      this.rainbowSetting = booleanSetting;
      this.setHeight(ClickGuiModule.clickGuiModule.usesLegacySettingsStyle() ? 18.0F : 16.0F);
      this.yAnim.setExpanded(booleanSetting.get());
      this.yAnim.setFactor(booleanSetting.get() ? 1.0F : 0.0F);
      this.yAnim.setProgress(booleanSetting.get() ? 1.0F : 0.0F);
   }

   public void drawCapsule(float amount, float speed, float dist, float inputHeight, int count) {
      GlowOutlineBatchRenderer.drawRoundedRect(amount, speed, dist, inputHeight, Math.min(dist, inputHeight) / 2.0F - 1.0F, count);
   }

   public void drawCheckbox(float inputX, float amount) {
      int color = GlowGradientTable.interpolateColor(
         ThemeColorRegistry.getColor(ThemePalette.INDICATOR_INACTIVE), ThemeColorRegistry.getColor(ThemePalette.INDICATOR), this.yAnim.getProgress()
      );
      float computedY = this.getY() + this.getHeight() / 2.0F - 5.5F;
      GlowOutlineBatchRenderer.drawRoundedRect(inputX, computedY, 10.0F, 10.0F, 2.0F, GlowGradientTable.multiplyAlpha(color, 0.050980393F * amount));
      GlowOutlineBatchRenderer.drawRoundedOutline(inputX, computedY, 10.0F, 10.0F, 2.0F, 0.2F, GlowGradientTable.multiplyAlpha(color, 0.101960786F * amount), amount);
      float progress = this.yAnim.getProgress();
      if (progress < 1.0F) {
         this.renderTextClipped(
            "\ue5cd",
            inputX + (10.0F - this.getAlpha("\ue5cd", super.animationSpeed)) / 2.0F,
            computedY + 1.0F,
            GlowGradientTable.multiplyAlpha(color, (1.0F - progress) * amount),
            super.animationSpeed
         );
      }

      if (progress > 0.0F) {
         this.renderTextClipped(
            "\ue5ca",
            inputX + (10.0F - this.getAlpha("\ue5ca", super.animationSpeed)) / 2.0F,
            computedY + 1.0F,
            GlowGradientTable.multiplyAlpha(color, progress * amount),
            super.animationSpeed
         );
      }
   }

   public BooleanSetting getRainbowSetting() {
      return this.rainbowSetting;
   }

   public void renderToggleSwitch(float inputX, float alpha) {
      float value = this.yAnim.getProgress();
      float progress = this.yAnim2.getProgress();
      float amount = (float)Math.sin(Math.PI * MathPrecisionHelper.clamp(value, 0.0F, 1.0F));
      float computedY = this.getY() + this.getHeight() / 2.0F - 0.5F;
      int color = GlowGradientTable.interpolateColor(GlowGradientTable.interpolateColor(-13092808, -11645362, 0.45F * progress * (1.0F - value)), -1, value);
      this.drawCapsule(inputX, computedY - 4.5F, 16.0F, 9.0F, GlowGradientTable.multiplyAlpha(color, alpha));
      float computedWidth = 6.0F + 1.6F * amount;
      float computedX = inputX + 1.5F + (13.0F - computedWidth) * value;
      int computedColor = GlowGradientTable.interpolateColor(GlowGradientTable.interpolateColor(-8750470, -1, 0.3F * progress), -15592942, value);
      this.drawCapsule(computedX, computedY - 3.0F, computedWidth, 6.0F, GlowGradientTable.multiplyAlpha(computedColor, alpha));
   }

   public float getToggleX() {
      return this.getX() + this.getWidth() - (ClickGuiModule.clickGuiModule.usesLegacySettingsStyle() ? 15.0F : 21.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float alpha) {
      super.render(amount, inputAmount, alpha);
      this.yAnim.setExpanded(this.rainbowSetting.get());
      this.yAnim.setSpeed(0.25F);
      this.yAnim2.setExpanded(this.isMouseOver(amount, inputAmount));
      this.yAnim2.setSpeed(0.3F);
      float computedX = this.getToggleX();
      this.renderText(this.rainbowSetting.getLocalizedName(), super.modeDropdown != null ? computedX - 19.0F : computedX - 4.0F, alpha);
      this.layoutDropdown(computedX - 15.0F);
      this.setBounds(computedX - 15.0F, amount, inputAmount, alpha);
      if (ClickGuiModule.clickGuiModule.usesLegacySettingsStyle()) {
         this.drawCheckbox(computedX, alpha);
      } else {
         this.renderToggleSwitch(computedX, alpha);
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

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      float value = this.getToggleX();
      if (!this.handleMouseClick(value - 15.0F, amount, inputAmount, index)) {
         if (index == 0
            && (
               super.modeDropdown == null
                  || !MathPrecisionHelper.isHovered(amount, inputAmount, value - 17.0F, this.getY() + this.getHeight() / 2.0F - 6.5F, 15.0F, 13.0F)
            )
            && MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), this.getY(), this.getWidth(), this.getHeight())) {
            this.rainbowSetting.set(!this.rainbowSetting.get());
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
      return this.rainbowSetting.isVisible();
   }
}
