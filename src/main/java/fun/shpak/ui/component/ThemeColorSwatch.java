package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.util.render.GlowOutlineBatchRenderer;

public class ThemeColorSwatch extends fun.shpak.ui.component.SettingControl {
   public final ColorPalettePicker colorPalettePicker;
   public final ThemeDescriptor themeDescriptor;
   public boolean colorPickerOpened = false;
   public static fun.shpak.ui.component.ThemeColorSwatch activeSwatch;
   public static Runnable onColorChanged;
   public final boolean emptyModes;

   public ThemeColorSwatch(ThemeDescriptor inputThemeDescriptor) {
      this.themeDescriptor = inputThemeDescriptor;
      this.emptyModes = inputThemeDescriptor.getLabel().isEmpty();
      this.colorPalettePicker = new ColorPalettePicker(inputThemeDescriptor);
      this.setHeight(15.0F);
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      float computedAmount = 5.5F;
      float computedHeight = computedAmount * 2.0F;
      int color = GlowGradientTable.multiplyAlpha(this.themeDescriptor.getColor(), 0.14901961F * firstAmount);
      int alpha = GlowGradientTable.multiplyAlpha(this.themeDescriptor.getColor(), 0.29803923F * firstAmount);
      float computedY = this.getY() + this.getHeight() / 2.0F - 0.25F;
      GlowOutlineBatchRenderer.drawRoundedRect(this.getX(), computedY - computedAmount, computedHeight, computedHeight, 2.0F, color);
      GlowOutlineBatchRenderer.drawRoundedOutline(this.getX(), computedY - computedAmount, computedHeight, computedHeight, 2.0F, 0.15F, alpha, firstAmount);
      fun.shpak.ui.UiFonts.ICONS
         .drawCenteredString(
            "\ue3a5",
            this.getX() + 2.0F,
            computedY - computedAmount + 1.4F,
            GlowGradientTable.multiplyAlpha(this.themeDescriptor.getColor(), this.themeDescriptor.getAlpha() / 255.0F * firstAmount),
            7.0F
         );
   }

   public static void setOnColorChanged(Runnable inputRunnable) {
      onColorChanged = inputRunnable;
   }

   public void setColorPickerOpened(boolean enabled) {
      if (this.colorPickerOpened != enabled && enabled) {
         if (activeSwatch != null && activeSwatch != this) {
            activeSwatch.colorPickerOpened = false;
            activeSwatch.colorPalettePicker.stopDragging();
         }

         this.colorPickerOpened = true;
         activeSwatch = this;
         this.colorPalettePicker.resetColor();
         if (onColorChanged != null) {
            onColorChanged.run();
         }
      } else {
         this.colorPickerOpened = false;
         this.colorPalettePicker.stopDragging();
         if (activeSwatch == this) {
            activeSwatch = null;
         }
      }
   }

   public ColorPalettePicker getColorPalettePicker() {
      return this.colorPalettePicker;
   }

   @Override
   public void charTyped(char character, int index) {
      super.charTyped(character, index);
      if (this.colorPickerOpened) {
         this.colorPalettePicker.onCharTyped(character);
      }
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      super.keyPressed(keyCode, inputKeyCode, firstKeyCode);
      if (this.colorPickerOpened) {
         this.colorPalettePicker.onKeyPressed(keyCode, inputKeyCode, firstKeyCode);
      }
   }

   public boolean isColorPickerOpened() {
      return this.colorPickerOpened;
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      super.mouseClicked(amount, inputAmount, index);
      if (index == 0) {
         boolean enabled;
         if (this.emptyModes) {
            float computedAmount = 5.5F;
            float firstAmount = computedAmount * 2.0F;
            float computedY = this.getY() + this.getHeight() / 2.0F - 0.25F;
            enabled = MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), computedY - computedAmount, firstAmount, firstAmount);
         } else {
            float secondAmount = super.animationSpeed + 1.0F;
            float firstY = this.getY() + (this.getHeight() - this.getTextHeight(secondAmount)) / 2.0F;
            float thirdAmount = firstY - 4.0F;
            float fourthAmount = 8.0F;
            enabled = MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), thirdAmount, fourthAmount, fourthAmount);
         }

         if (enabled) {
            this.setColorPickerOpened(!this.colorPickerOpened);
            return;
         }

         if (this.colorPickerOpened) {
            this.colorPalettePicker.onMouseClick(amount, inputAmount);
         }
      } else if (index == 2 && MathPrecisionHelper.isHovered(amount, inputAmount, this.getX(), this.getY(), this.getWidth(), this.getHeight()) && !this.emptyModes) {
         this.themeDescriptor.bind(this.themeDescriptor.getDefaultColor());
         if (this.colorPickerOpened) {
            this.colorPalettePicker.resetColor();
         }
      }
   }

   @Override
   public void mouseReleased(float amount, float speed, int count) {
      super.mouseReleased(amount, speed, count);
      if (this.colorPickerOpened) {
         this.colorPalettePicker.setPicking();
      }
   }

   public static boolean containsPoint(float secondAmount, float speed, float dist, float amount, float inputAmount, float firstAmount) {
      return inputAmount >= secondAmount && firstAmount >= speed && inputAmount < secondAmount + dist && firstAmount < speed + amount;
   }

   public ThemeDescriptor getThemeDescriptor() {
      return this.themeDescriptor;
   }

   public void resetPicker() {
      this.colorPalettePicker.resetColor();
   }

   public boolean isEmptyModes() {
      return this.emptyModes;
   }

   @Override
   public boolean isVisible() {
      return this.themeDescriptor.isVisible();
   }
}
