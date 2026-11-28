package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.Locale;

public abstract class SettingControl implements GuiComponent {
   public final EasingTimer yAnim = new EasingTimer();
   public boolean animationPlaying = false;
   public long lastHoverMillis = 0L;
   public float x;
   public float y;
   public float width;
   public float height;
   public ModuleComponent moduleComponent;
   public boolean animationFinished = false;
   public fun.shpak.ui.component.ThemeColorSwatch modeDropdown;
   public float labelFontSize = 14.0F;
   public float animationSpeed = 13.0F;

   @Override
   public void render(float amount, float inputAmount, float dist) {
      if (!this.animationFinished && ClickGuiModule.clickGuiModule.usesLegacySettingsStyle()) {
         this.updateVisuals(dist);
      }
   }

   public fun.shpak.ui.component.ThemeColorSwatch getModeDropdown() {
      return this.modeDropdown;
   }

   public float getX() {
      return this.x;
   }

   public float getHeight() {
      return this.height;
   }

   public float getY() {
      return this.y;
   }

   public float getWidth() {
      return this.width;
   }

   public void setHeight(float inputHeight) {
      this.height = inputHeight;
   }

   public float getTextHeight(float amount) {
      return fun.shpak.ui.UiFonts.REGULAR.getFontHeight(amount / 2.0F);
   }

   public void handleCharTyped(char character, int count) {
      if (this.modeDropdown != null) {
         this.modeDropdown.charTyped(character, count);
      }
   }

   public boolean isAnimationFinished() {
      return this.animationFinished;
   }

   public void setModuleComponent(ModuleComponent inputModuleComponent) {
      this.moduleComponent = inputModuleComponent;
   }

   public ModuleComponent getModuleComponent() {
      return this.moduleComponent;
   }

   public void handleKeyPressed(int count, int count2, int count3) {
      if (this.modeDropdown != null) {
         this.modeDropdown.keyPressed(count, count2, count3);
      }
   }

   public EasingTimer getEasingTimer() {
      return this.yAnim;
   }

   public float getBoxHeight() {
      this.getEasingTimer().setExpanded(this.isVisible());
      this.getEasingTimer().setSpeed(0.25F);
      return this.getEasingTimer().getProgress();
   }

   public void setAnimationFinished(boolean enabled) {
      this.animationFinished = enabled;
   }

   public boolean isVisible() {
      return true;
   }

   public boolean isMouseOverHeight(float amount, float speed, float dist) {
      return amount >= this.x && amount <= this.x + this.width && speed >= this.y && speed <= this.y + dist;
   }

   public void renderText(String text, float amount, float inputAmount) {
      float computedX = this.x + 5.0F;
      float computedAmount = this.y + this.height / 2.0F;
      float computedY = computedAmount - this.getTextHeight(this.animationSpeed) / 2.0F - 1.5F;
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * inputAmount);
      fun.shpak.ui.UiFonts.REGULAR.drawStringSimple(text, computedX, computedY, color, this.animationSpeed / 2.0F, amount - computedX);
   }

   public float getTextWidth(String text, float amount) {
      return fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, amount / 2.0F);
   }

   public void renderTextScaledDetailed(String text, float amount, float inputY, int color, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      float fontSize = inputAmount / 2.0F;
      float textWidth = fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, fontSize);
      float fontHeight = fun.shpak.ui.UiFonts.REGULAR.getFontHeight(fontSize);
      int index = textWidth > fourthAmount ? 1 : 0;
      float computedAmount = 0.0F;
      if (index != 0) {
         long computedTimer = System.currentTimeMillis();
         float fifthAmount = 40.0F;
         float sixthAmount = textWidth + 10.0F;
         long timestamp = (long)(sixthAmount / fifthAmount * 1000.0F);
         long computedTimestamp = 600L;
         long firstTimestamp = timestamp + computedTimestamp;
         long secondTimestamp = computedTimer - this.lastHoverMillis;
         if (this.isMouseOver(secondAmount, thirdAmount) && !this.animationPlaying) {
            this.animationPlaying = true;
            this.lastHoverMillis = computedTimer;
         }

         if (this.animationPlaying) {
            if (secondTimestamp < firstTimestamp) {
               if (secondTimestamp < timestamp) {
                  computedAmount = (float)secondTimestamp / 1000.0F * fifthAmount;
               }
            } else {
               this.animationPlaying = false;
            }
         }

         ComponentLayoutHelper.pushLayoutScissor(amount, inputY - 1.0F, fourthAmount, fontHeight + 3.0F);
      }

      fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, amount - computedAmount, inputY, color, fontSize);
      if (index != 0 && computedAmount > 0.0F) {
         fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, amount - computedAmount + textWidth + 10.0F, inputY, color, fontSize);
      }

      if (index != 0) {
         ComponentLayoutHelper.popLayoutScissor();
      }
   }

   public static String formatSliderValue(float amount, float inputAmount) {
      return String.format(Locale.ROOT, inputAmount < 0.1F ? "%.2f" : "%.1f", amount);
   }

   public float getAlpha(String text, float amount) {
      return fun.shpak.ui.UiFonts.ICONS.getStringWidth(text, amount / 2.0F);
   }

   public void renderTextClipped(String text, float inputX, float speed, int count, float dist) {
      fun.shpak.ui.UiFonts.ICONS.drawCenteredString(text, inputX, speed, count, dist / 2.0F);
   }

   public boolean isMouseOver(float amount, float speed) {
      return amount >= this.x && amount <= this.x + this.width && speed >= this.y && speed <= this.y + this.height;
   }

   public void renderTextWithOffset(String text, float amount, float inputY, int color, float inputAmount, float firstAmount, float secondAmount, float thirdAmount) {
      float computedAmount = amount - this.x;
      float fourthAmount = this.width - computedAmount;
      this.renderTextScaledDetailed(text, amount, inputY, color, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount);
   }

   public void renderTextSimple(String text, float inputX, float speed, int count, float dist, float amount) {
      fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, inputX, speed, count, dist / 2.0F);
   }

   public void updateVisuals(float amount) {
      GlowOutlineBatchRenderer.drawRoundedRect(
         this.x + 5.5F,
         this.y + this.height - 1.0F,
         this.width - 11.0F,
         1.0F,
         0.0F,
         GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * amount)
      );
   }

   public void drawClippedLabel(String text, float inputX, float speed, int count, float dist, float amount) {
      float fontSize = dist / 2.0F;
      float textWidth = fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, fontSize);
      float computedAmount = inputX + textWidth > amount ? 10.0F : 0.0F;
      fun.shpak.ui.UiFonts.REGULAR.drawClippedText(text, inputX, speed, count, fontSize, amount, computedAmount);
   }

   public void setY(float inputY) {
      this.y = inputY;
   }

   public void layoutDropdown(float inputX) {
      if (this.modeDropdown != null) {
         this.modeDropdown.setX(inputX);
         this.modeDropdown.setY(this.y);
         this.modeDropdown.setWidth(8.0F);
         this.modeDropdown.setHeight(this.height);
      }
   }

   public void setX(float inputX) {
      this.x = inputX;
   }

   public boolean handleMouseClick(float inputX, float amount, float inputAmount, int index) {
      if (this.modeDropdown != null) {
         this.layoutDropdown(inputX);
         this.modeDropdown.mouseClicked(amount, inputAmount, index);
         return this.modeDropdown.isColorPickerOpened();
      } else {
         return false;
      }
   }

   public void setBounds(float inputX, float amount, float inputAmount, float firstAmount) {
      if (this.modeDropdown != null) {
         this.layoutDropdown(inputX);
         this.modeDropdown.render(amount, inputAmount, firstAmount);
      }
   }

   public void applyTheme(ThemeDescriptor themeDescriptor) {
      if (themeDescriptor != null && this.modeDropdown == null) {
         this.modeDropdown = new fun.shpak.ui.component.ThemeColorSwatch(themeDescriptor);
      }
   }

   public void handleMouseRelease(float amount, float speed, int count) {
      if (this.modeDropdown != null) {
         this.modeDropdown.mouseReleased(amount, speed, count);
      }
   }

   public void setWidth(float inputWidth) {
      this.width = inputWidth;
   }

   public void renderTextStyled(String text, float amount, float inputAmount, int index, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      fun.shpak.ui.UiFonts.ICONS.drawStringShadowDetailed(text, amount, inputAmount, index, firstAmount / 2.0F, secondAmount, thirdAmount, fourthAmount);
   }
}
