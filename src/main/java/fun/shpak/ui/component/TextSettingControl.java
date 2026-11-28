package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.util.render.GlowOutlineBatchRenderer;
import org.lwjgl.glfw.GLFW;

public class TextSettingControl extends fun.shpak.ui.component.SettingControl {
   public final fun.shpak.setting.TextSetting textInput;
   public String currentText;
   public boolean focused = false;
   public boolean hovered = false;
   public final EasingTimer yAnim = new EasingTimer();

   public TextSettingControl(fun.shpak.setting.TextSetting inputTextInput) {
      this.textInput = inputTextInput;
      this.currentText = inputTextInput.getValue();
      this.setHeight(19.0F);
   }

   public int getMaxVisibleLength() {
      return Math.min(99, this.textInput.getMaxLength());
   }

   @Override
   public void render(float amount, float inputAmount, float alpha) {
      super.render(amount, inputAmount, alpha);
      this.yAnim.setExpanded(this.focused);
      this.yAnim.setSpeed(0.22F);
      float progress = this.yAnim.getProgress();
      float computedX = this.getX() + this.getWidth() - 76.5F;
      float computedY = this.getY() + (this.getHeight() - 15.0F) / 2.0F;
      this.renderText(this.textInput.getLocalizedName(), super.modeDropdown != null ? computedX - 19.0F : computedX - 4.0F, alpha);
      this.layoutDropdown(computedX - 15.0F);
      this.setBounds(computedX - 15.0F, amount, inputAmount, alpha);
      GlowOutlineBatchRenderer.drawRoundedRect(computedX, computedY, 70.0F, 14.0F, 2.0F, GlowGradientTable.multiplyAlpha(ModuleComponent.getAlpha(), alpha));
      GlowOutlineBatchRenderer.drawRoundedOutline(
         computedX,
         computedY,
         70.0F,
         14.0F,
         2.0F,
         0.05F,
         ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_OUTLINE),
         ThemeColorRegistry.getRawAlpha(ThemePalette.SETTINGS_OUTLINE) * alpha
      );
      float computedAmount = 1.0F - progress;
      if (computedAmount > 0.01F) {
         GlowOutlineBatchRenderer.drawRoundedRect(
            computedX + 57.0F,
            computedY,
            0.75F,
            14.0F,
            0.0F,
            GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.SEPARATOR), ThemeColorRegistry.getAlpha(ThemePalette.SEPARATOR) * computedAmount)
         );
         fun.shpak.ui.UiFonts.ICONS
            .drawCenteredString(
               "\ue3c9",
               computedX + 60.0F,
               computedY + 2.5F,
               GlowGradientTable.multiplyAlpha(
                  ThemeColorRegistry.getColor(ThemePalette.ICONS), ThemeColorRegistry.getAlpha(ThemePalette.ICONS) * alpha * computedAmount
               ),
               7.0F
            );
      }

      float fontSize = super.animationSpeed / 2.0F;
      float firstX = computedX + 3.0F;
      float firstY = computedY + 6.0F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(fontSize) / 2.0F;
      float firstAmount = 50.0F + progress * 13.0F;
      String computedCurrentText = this.currentText;

      while (fun.shpak.ui.UiFonts.REGULAR.getStringWidth(computedCurrentText, fontSize) > firstAmount && !computedCurrentText.isEmpty()) {
         computedCurrentText = computedCurrentText.substring(1);
      }

      if (this.currentText.isEmpty() && !this.focused) {
         fun.shpak.ui.UiFonts.REGULAR
            .drawCenteredString(
               "Введите текст...",
               firstX,
               firstY,
               GlowGradientTable.multiplyAlpha(
                  ThemeColorRegistry.getColor(ThemePalette.TEXT_INACTIVE), ThemeColorRegistry.getAlpha(ThemePalette.TEXT_INACTIVE) * alpha
               ),
               fontSize
            );
      } else if (!computedCurrentText.isEmpty()) {
         float textWidth = fun.shpak.ui.UiFonts.REGULAR.getStringWidth(computedCurrentText, fontSize);
         if (this.hovered) {
            GlowOutlineBatchRenderer.drawRoundedRect(firstX, computedY + 4.0F, Math.min(textWidth, firstAmount) + 2.0F, 6.0F, 0.0F, GlowGradientTable.rgba(26, 53, 255, 255));
         }

         if (this.focused && !this.hovered) {
            GlowOutlineBatchRenderer.drawRoundedRect(
               firstX + textWidth + 0.5F,
               computedY + 4.5F,
               0.8F,
               5.0F,
               0.0F,
               GlowGradientTable.multiplyAlpha(-1, (float)((Math.sin(System.currentTimeMillis() / 150.0) * 0.5 + 0.5) * alpha))
            );
         }

         fun.shpak.ui.UiFonts.REGULAR
            .drawCenteredString(
               computedCurrentText,
               firstX,
               firstY,
               GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * alpha),
               fontSize
            );
      }

      this.textInput.setText(this.currentText);
   }

   @Override
   public void charTyped(char character, int index) {
      this.handleCharTyped(character, index);
      if (this.focused) {
         if (this.hovered) {
            this.currentText = String.valueOf(character);
            this.hovered = false;
         } else if (this.currentText.length() < this.getMaxVisibleLength()) {
            this.currentText = this.currentText + character;
         }
      }

      super.charTyped(character, index);
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.handleKeyPressed(keyCode, inputKeyCode, firstKeyCode);
      if (this.focused) {
         if (keyCode == 257 || keyCode == 256) {
            this.setFocused();
            return;
         }

         if (keyCode == 65 && (firstKeyCode & 2) != 0) {
            this.hovered = true;
            return;
         }

         if (keyCode == 67 && (firstKeyCode & 2) != 0) {
            if (this.hovered && !this.currentText.isEmpty()) {
               GLFW.glfwSetClipboardString(GLFW.glfwGetCurrentContext(), this.currentText);
            }

            return;
         }

         if (keyCode == 86 && (firstKeyCode & 2) != 0) {
            String text = GLFW.glfwGetClipboardString(GLFW.glfwGetCurrentContext());
            if (text != null && !text.isEmpty()) {
               if (this.hovered) {
                  this.currentText = "";
                  this.hovered = false;
               }

               int value = this.getMaxVisibleLength() - this.currentText.length();
               if (value > 0) {
                  this.currentText = this.currentText + text.substring(0, Math.min(value, text.length()));
               }
            }

            return;
         }

         if (keyCode == 259) {
            if (this.hovered) {
               this.currentText = "";
               this.hovered = false;
            } else if (!this.currentText.isEmpty()) {
               this.currentText = this.currentText.substring(0, this.currentText.length() - 1);
            }

            return;
         }
      }

      super.keyPressed(keyCode, inputKeyCode, firstKeyCode);
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (!this.handleMouseClick(this.getX() + this.getWidth() - 91.5F, amount, inputAmount, index)) {
         boolean enabled = this.isEnabled(amount, inputAmount);
         if (enabled) {
            this.focused = true;
            this.hovered = false;
         } else if (this.focused) {
            this.setFocused();
         }

         super.mouseClicked(amount, inputAmount, index);
      }
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      if (this.focused && !this.isEnabled(amount, inputAmount)) {
         this.setFocused();
      }

      super.mouseReleased(amount, inputAmount, index);
   }

   public boolean isEnabled(float amount, float speed) {
      return MathPrecisionHelper.isHovered(amount, speed, this.getX() + this.getWidth() - 76.5F, this.getY() + (this.getHeight() - 15.0F) / 2.0F, 70.0F, 14.0F);
   }

   public fun.shpak.setting.TextSetting getTextInput() {
      return this.textInput;
   }

   public void setFocused() {
      this.focused = false;
      this.hovered = false;
      this.textInput.setText(this.currentText);
   }

   @Override
   public boolean isVisible() {
      return this.textInput.isVisible();
   }
}
