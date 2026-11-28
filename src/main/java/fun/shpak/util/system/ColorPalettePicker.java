package fun.shpak.util.system;

import fun.shpak.ui.GuiScaleController;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.awt.Color;
import net.minecraft.util.Identifier;

public class ColorPalettePicker {
   public static final Identifier HUE_TEXTURE = Identifier.of("shpak", "textures/clickgui/color.png");
   public static final Identifier OPACITY_TEXTURE = Identifier.of("shpak", "textures/clickgui/opacity.png");
   public float pickerX;
   public float pickerY;
   public final ThemeDescriptor themeDescriptor;
   public boolean draggingSaturation;
   public boolean draggingAlpha;
   public boolean picking;
   public float hue;
   public float saturation;
   public float brightness;
   public float alpha;
   public final int PICKER_WIDTH = 96;
   public final int PICKER_HEIGHT = 94;
   public final EasingTimer progressAnim = new EasingTimer();
   public final fun.shpak.ui.component.EditableTextInput hexInputTimer;
   public final boolean hasAlpha;

   public ColorPalettePicker(ThemeDescriptor inputThemeDescriptor) {
      this(inputThemeDescriptor, true);
   }

   public ColorPalettePicker(ThemeDescriptor inputThemeDescriptor, boolean inputHasAlpha) {
      this.themeDescriptor = inputThemeDescriptor;
      this.hasAlpha = inputHasAlpha;
      this.hexInputTimer = new fun.shpak.ui.component.EditableTextInput(0.0F, 0.0F, this.getHue(), 12.0F, fun.shpak.ui.component.TextInputStyle.COLOR_PICKER);
      this.resetColor();
   }

   public void stopDragging() {
      this.draggingSaturation = this.draggingAlpha = this.picking = false;
   }

   public int getPickerHeight() {
      return 94;
   }

   public float getPickerY() {
      return this.pickerY;
   }

   public float getPickerX() {
      return this.pickerX;
   }

   public int getColor() {
      return this.getAlpha();
   }

   public void renderAt(float amount, float inputAmount) {
      this.pickerX = amount - 4.0F;
      this.pickerY = inputAmount - 1.5F;
      float computedAlpha = fun.shpak.ui.GuiScaleController.getAlpha();
      float refreshAlpha = fun.shpak.ui.GuiScaleController.getRefreshAlpha();
      if (this.pickerX + this.getAlpha() + 14.0F > computedAlpha) {
         this.pickerX = amount - this.getAlpha() - 14.0F;
      }

      if (this.pickerY + 94.0F > refreshAlpha) {
         this.pickerY = refreshAlpha - 94.0F - 5.0F;
      }

      if (this.pickerY < 0.0F) {
         this.pickerY = 5.0F;
      }

      this.hexInputTimer.setPosX(this.pickerX + 11.0F, this.pickerY + 94.0F - 16.5F, this.getHue(), 12.0F);
   }

   public void beginAnimatedTransform(float amount, float inputAmount) {
      float progress = this.progressAnim.getProgress();
      int index = progress != 0.0F && progress != 1.0F ? 1 : 0;
      if (index != 0) {
         GlowOutlineBatchRenderer.pushScale(this.pickerX + 48.0F, this.pickerY + 47.0F, progress);
      }

      this.drawPickerBackground();
      this.drawPalette();
      this.renderHueBar();
      if (this.hasAlpha) {
         this.renderAlphaBar();
         this.closePicker();
      }

      this.hexInputTimer.render();
      if (index != 0) {
         GlowOutlineBatchRenderer.popTransform();
      }

      if (this.picking) {
         this.onMouseDrag(amount, inputAmount);
      }

      if (this.draggingSaturation) {
         this.setHue(inputAmount);
      }

      if (this.draggingAlpha) {
         this.updateAlphaFromMouseY(inputAmount);
      }
   }

   public EasingTimer getProgressAnim() {
      return this.progressAnim;
   }

   public void setPicking() {
      this.draggingSaturation = this.draggingAlpha = this.picking = false;
   }

   public void pasteHexFromClipboard() {
      this.hexInputTimer.setFocused(false);
   }

   public void onMouseClick(float amount, float inputAmount) {
      if (fun.shpak.ui.component.ThemeColorSwatch.containsPoint(this.pickerX + 11.0F, this.pickerY + 4.0F, 70.0F, 70.0F, amount, inputAmount)) {
         this.hexInputTimer.setFocused(false);
         this.picking = true;
         this.onMouseDrag(amount, inputAmount);
      } else if (fun.shpak.ui.component.ThemeColorSwatch.containsPoint(this.pickerX + 84.0F, this.pickerY + 5.0F, 8.0F, 68.0F, amount, inputAmount)) {
         this.hexInputTimer.setFocused(false);
         this.draggingSaturation = true;
         this.setHue(inputAmount);
      } else if (this.hasAlpha && fun.shpak.ui.component.ThemeColorSwatch.containsPoint(this.pickerX + 92.0F, this.pickerY + 4.5F, 8.0F, 69.0F, amount, inputAmount)) {
         this.hexInputTimer.setFocused(false);
         this.draggingAlpha = true;
         this.updateAlphaFromMouseY(inputAmount);
      } else {
         this.hexInputTimer.focusAtMousePosition(amount, inputAmount);
      }
   }

   public void onMouseDrag(float amount, float inputAmount) {
      float computedAmount = Math.max(this.pickerX + 11.0F, Math.min(amount, this.pickerX + 81.0F));
      float firstAmount = Math.max(this.pickerY + 4.0F, Math.min(inputAmount, this.pickerY + 74.0F));
      this.saturation = Math.max(0.0F, Math.min(1.0F, (computedAmount - this.pickerX - 11.0F) / 70.0F));
      this.brightness = Math.max(0.0F, Math.min(1.0F, 1.0F - (firstAmount - this.pickerY - 4.0F) / 70.0F));
      this.onMouseRelease();
   }

   public void onCharTyped(char character) {
      if (this.hexInputTimer.isFocused() && (character == '#' || character >= '0' && character <= '9' || character >= 'A' && character <= 'F' || character >= 'a' && character <= 'f')) {
         this.hexInputTimer.onCharacterTyped(character);
         this.applyHexText();
      }
   }

   public void updateAlphaFromMouseY(float amount) {
      this.alpha = Math.max(
         0.003921569F, Math.min(1.0F, 1.0F - (Math.max(this.pickerY + 4.5F, Math.min(amount, this.pickerY + 73.5F)) - this.pickerY - 4.5F) / 69.0F)
      );
      this.onMouseRelease();
   }

   public void setHue(float amount) {
      this.hue = Math.max(0.0F, Math.min(1.0F, (Math.max(this.pickerY + 5.0F, Math.min(amount, this.pickerY + 73.0F)) - this.pickerY - 5.0F) / 68.0F));
      this.onMouseRelease();
   }

   public void resetColor() {
      Color color = new Color(this.themeDescriptor.getColor(), true);
      float[] red = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
      this.hue = red[0];
      this.saturation = red[1];
      this.brightness = red[2];
      this.alpha = color.getAlpha() / 255.0F;
      this.syncHexText();
   }

   public void syncHexText() {
      Color color = new Color(this.themeDescriptor.getColor(), true);
      this.hexInputTimer
         .setText(
            this.hasAlpha
               ? String.format("#%02X%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha())
               : String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue())
         );
   }

   public void drawPickerBackground() {
      GlowOutlineBatchRenderer.drawRoundedRect(this.pickerX + 7.0F, this.pickerY, this.getAlpha(), 94.0F, 4.0F, ModuleComponent.getAlpha());
      GlowOutlineBatchRenderer.drawRoundedOutline(
         this.pickerX + 7.0F, this.pickerY, this.getAlpha(), 94.0F, 4.0F, 0.1F, ThemeColorRegistry.getRawColor(ThemePalette.SETTINGS_FIELD), 1.0F
      );
   }

   public void applyHexText() {
      String text = this.hexInputTimer.getText().trim().toUpperCase();
      if (text.startsWith("#")) {
         text = text.substring(1);
      }

      if (!this.hasAlpha && text.matches("^[A-F0-9]{6}$")) {
         text = text + "FF";
      }

      if (text.length() == 8 && text.matches("^[A-F0-9]{8}$")) {
         try {
            int intValue = Integer.parseInt(text.substring(0, 2), 16);
            int computedIntValue = Integer.parseInt(text.substring(2, 4), 16);
            int firstIntValue = Integer.parseInt(text.substring(4, 6), 16);
            int secondIntValue = Integer.parseInt(text.substring(6, 8), 16);
            float[] floatValues = Color.RGBtoHSB(intValue, computedIntValue, firstIntValue, null);
            this.hue = floatValues[0];
            this.saturation = floatValues[1];
            this.brightness = floatValues[2];
            this.alpha = secondIntValue / 255.0F;
            this.themeDescriptor.bind(secondIntValue << 24 | new Color(intValue, computedIntValue, firstIntValue).getRGB() & 16777215);
         } catch (Exception exception) {
         }
      }
   }

   public void onKeyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.hexInputTimer.onKeyPressed(keyCode);
      if (this.hexInputTimer.isFocused()) {
         this.applyHexText();
      }
   }

   public float getHue() {
      return this.hasAlpha ? 56.0F : this.getAlpha() - 8.0F;
   }

   public void renderHueBar() {
      GlowOutlineBatchRenderer.renderTexturedRect(HUE_TEXTURE, this.pickerX + 86.0F, this.pickerY + 5.0F, 4.0F, 68.0F, 0.5F, 1.0F);
      GlowOutlineBatchRenderer.prepareRender();
      GlowOutlineBatchRenderer.drawRoundedRect(this.pickerX + 84.5F, this.pickerY + 5.0F + this.hue * 68.0F - 1.75F, 7.0F, 3.5F, 0.5F, -1);
   }

   public void renderAlphaBar() {
      GlowOutlineBatchRenderer.renderTexturedRect(OPACITY_TEXTURE, this.pickerX + 94.0F, this.pickerY + 4.5F, 4.0F, 69.0F, 0.5F, 0.1F);
      GlowOutlineBatchRenderer.prepareRender();
      GlowOutlineBatchRenderer.drawRoundedRect(this.pickerX + 93.5F, this.pickerY + 5.25F, 4.0F, 67.5F, 1.0F, GlowGradientTable.rgba(255, 255, 255, 155));
      int value = GlowGradientTable.rgba(this.themeDescriptor.getRed(), this.themeDescriptor.getGreen(), this.themeDescriptor.getBlue(), 255);
      int computedValue = GlowGradientTable.rgba(this.themeDescriptor.getRed(), this.themeDescriptor.getGreen(), this.themeDescriptor.getBlue(), 80);
      GlowOutlineBatchRenderer.drawGradientRoundedRect(this.pickerX + 93.5F, this.pickerY + 4.75F, 4.0F, 68.5F, 1.0F, value, value, computedValue, computedValue);
      GlowOutlineBatchRenderer.drawRoundedRect(this.pickerX + 92.5F, this.pickerY + 4.5F + (1.0F - this.alpha) * 69.0F - 1.75F, 7.0F, 3.5F, 0.5F, -1);
   }

   public int getAlpha() {
      return this.hasAlpha ? 96 : 88;
   }

   public boolean isPickerOpen() {
      return this.hexInputTimer.isFocused();
   }

   public void drawPalette() {
      GlowOutlineBatchRenderer.drawGradientRoundedRect(
         this.pickerX + 11.0F,
         this.pickerY + 4.0F,
         70.0F,
         70.0F,
         5.0F,
         GlowGradientTable.rgba(255, 255, 255, 255),
         new Color(Color.HSBtoRGB(this.hue, 1.0F, 1.0F)).getRGB(),
         Color.BLACK.getRGB(),
         Color.BLACK.getRGB()
      );
      float amount = this.pickerX + 11.0F + this.saturation * 70.0F;
      float computedAmount = this.pickerY + 4.0F + (1.0F - this.brightness) * 70.0F;
      float firstAmount = 2.5F;
      float secondAmount = 5.0F;
      float thirdAmount = this.pickerX + 11.0F;
      float fourthAmount = this.pickerY + 4.0F;
      float fifthAmount = this.pickerX + 81.0F;
      float sixthAmount = this.pickerY + 74.0F;
      float seventhAmount = Math.max(thirdAmount + firstAmount, Math.min(amount, fifthAmount - firstAmount));
      float eighthAmount = Math.max(fourthAmount + firstAmount, Math.min(computedAmount, sixthAmount - firstAmount));
      float ninthAmount = Math.abs(seventhAmount - (thirdAmount + 35.0F));
      float tenthAmount = Math.abs(eighthAmount - (fourthAmount + 35.0F));
      if (ninthAmount > 35.0F - secondAmount && tenthAmount > 35.0F - secondAmount) {
         float eleventhAmount = seventhAmount < thirdAmount + 35.0F ? thirdAmount + secondAmount : fifthAmount - secondAmount;
         float twelfthAmount = eighthAmount < fourthAmount + 35.0F ? fourthAmount + secondAmount : sixthAmount - secondAmount;
         float thirteenthAmount = seventhAmount - eleventhAmount;
         float fourteenthAmount = eighthAmount - twelfthAmount;
         float fifteenthAmount = (float)Math.sqrt(thirteenthAmount * thirteenthAmount + fourteenthAmount * fourteenthAmount);
         if (fifteenthAmount > secondAmount - firstAmount) {
            float sixteenthAmount = (secondAmount - firstAmount) / fifteenthAmount;
            seventhAmount = eleventhAmount + thirteenthAmount * sixteenthAmount;
            eighthAmount = twelfthAmount + fourteenthAmount * sixteenthAmount;
         }
      }

      GlowOutlineBatchRenderer.drawRoundedOutline(seventhAmount - firstAmount, eighthAmount - firstAmount, 5.0F, 5.0F, 1.5F, 0.6F, -1, 1.0F);
   }

   public void closePicker() {
      float amount = this.pickerX + 96.0F - 25.0F;
      float speed = this.pickerY + 94.0F - 16.5F;
      GlowOutlineBatchRenderer.drawRoundedRect(amount, speed, 27.5F, 12.0F, 2.0F, GlowGradientTable.rgba(255, 255, 255, 25));
      GlowOutlineBatchRenderer.drawRoundedOutline(amount, speed, 27.5F, 12.0F, 2.0F, 0.05F, GlowGradientTable.rgba(255, 255, 255, 10), 1.0F);
      fun.shpak.ui.UiFonts.ICONS.drawCenteredString("\ue91c", amount + 2.5F, speed + 2.5F, ThemeColorRegistry.getColor(ThemePalette.ICONS), 6.0F);
      String text = (int)(this.themeDescriptor.getAlpha() / 255.0F * 100.0F) + "%";
      fun.shpak.ui.UiFonts.REGULAR
         .drawCenteredString(
            text, amount + 25.5F - fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, 6.0F), speed + 2.25F, ThemeColorRegistry.getColor(ThemePalette.TEXT), 6.0F
         );
   }

   public void onMouseRelease() {
      int count = Math.max(1, (int)(this.alpha * 255.0F));
      this.themeDescriptor.bind(count << 24 | Color.HSBtoRGB(this.hue, this.saturation, this.brightness) & 16777215);
      this.syncHexText();
   }
}
