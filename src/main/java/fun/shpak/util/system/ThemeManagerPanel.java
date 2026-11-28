package fun.shpak.util.system;

import fun.shpak.util.render.GlowOutlineBatchRenderer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ThemeManagerPanel {

   public float panelX;
   public float panelY;
   public float panelWidth = 125.0F;
   public float panelHeight = 350.0F;
   public int selectedThemeIndex = findSelectedThemeIndex();
   public boolean panelOpened;
   public boolean isDragging;
   public float categoryOffset;
   public float scrollAnimation;
   public final ColorPalettePicker colorPalettePicker = new ColorPalettePicker(new ThemeManagerPanel$1(this), false);

   public void setThemeScroll(float inputThemeScroll, float inputScrollOffset, float inputPanelWidth, float inputPanelHeight) {
      this.panelX = inputThemeScroll;
      this.panelY = inputScrollOffset;
      this.panelWidth = inputPanelWidth;
      this.panelHeight = inputPanelHeight;
   }

   public boolean onKeyPressed(int index) {
      if (this.panelOpened && this.colorPalettePicker.isPickerOpen()) {
         if (index == 256) {
            this.colorPalettePicker.pasteHexFromClipboard();
         } else {
            this.colorPalettePicker.onKeyPressed(index, 0, 0);
         }

         return true;
      } else {
         return false;
      }
   }

   public void handleCharInput(char character) {
      if (this.panelOpened) {
         this.colorPalettePicker.onCharTyped(character);
      }
   }

   public void render(float amount, float inputAmount) {
      this.categoryOffset = Math.min(this.categoryOffset, this.getMaxScroll());
      if (!this.isDragging) {
         this.scrollAnimation = MathPrecisionHelper.getAngle(this.scrollAnimation, this.categoryOffset, 11.5F);
      }

      GlowOutlineBatchRenderer.drawRoundedRect(this.panelX, this.panelY, this.panelWidth, this.panelHeight, 8.0F, ModuleComponent.getAlpha());
      int color = GlowGradientTable.multiplyAlpha(
         ThemeColorRegistry.getColor(ThemePalette.WINDOW_TEXT), ThemeColorRegistry.getAlpha(ThemePalette.WINDOW_TEXT)
      );
      fun.shpak.ui.UiFonts.SEMIBOLD
         .drawClippedText(
            "Theme Manager",
            this.panelX + 10.0F,
            this.panelY + 11.0F - fun.shpak.ui.UiFonts.SEMIBOLD.getFontHeight(8.0F) / 2.0F,
            color,
            8.0F,
            this.panelX + this.panelWidth - 8.0F,
            8.0F
         );
      ComponentLayoutHelper.pushLayoutScissor(
         this.panelX, this.panelY + 24.0F, this.panelWidth, this.getContentBottom() - (this.panelY + 24.0F)
      );
      this.drawThemeRows();
      ComponentLayoutHelper.popLayoutScissor();
      GlowOutlineBatchRenderer.prepareRender();
      this.drawColorPicker(amount, inputAmount);
   }

   public void scrollPanel(float amount) {
      if (this.isDragging) {
         this.dragScrollbar(amount);
      }
   }

   public boolean handleScroll(float amount, float speed, double inputAmount) {
      if (!MathPrecisionHelper.isHovered(amount, speed, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
         return false;
      }

      this.categoryOffset = MathPrecisionHelper.clamp(this.categoryOffset - (float)(inputAmount * 12.0), 0.0F, this.getMaxScroll());
      return true;
   }

   public void applyCurrentTheme() {
      this.isDragging = false;
      this.colorPalettePicker.setPicking();
   }

   public boolean onMouseClick(float amount, float inputAmount, int index) {
      if (this.panelOpened && this.isMouseOverPanel(amount, inputAmount)) {
         this.colorPalettePicker.onMouseClick(amount, inputAmount);
         return true;
      }

      this.colorPalettePicker.pasteHexFromClipboard();
      if (!MathPrecisionHelper.isHovered(amount, inputAmount, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
         this.panelOpened = false;
         return false;
      }

      int computedHandle2 = this.getThemeIndexAt(amount, inputAmount);
      if (index == 1 && computedHandle2 == 0) {
         this.panelOpened = ((((!this.panelOpened ? 1 : 0)) & 1) != 0);
         return true;
      }

      this.panelOpened = false;
      if (index == 0 && computedHandle2 >= 0) {
         this.selectTheme(computedHandle2);
      }

      return true;
   }

   public float getContentWidth() {
      return this.panelWidth - 12.0F;
   }

   public int getThemeIndexAt(float amount, float inputAmount) {
      float computedAmount = this.panelY + 24.0F;
      float height2 = this.getContentBottom();
      int size = this.getThemeNames().size();

      for (int index = 0; index < size; index++) {
         float color2 = this.getThemeRowY(index);
         float firstAmount = Math.max(color2, computedAmount);
         float secondAmount = Math.min(color2 + 20.0F, height2);
         if (secondAmount > firstAmount && MathPrecisionHelper.isHovered(amount, inputAmount, this.panelX + 6.0F, firstAmount, this.getContentWidth(), secondAmount - firstAmount)) {
            return index;
         }
      }

      return -1;
   }

   public int getPaletteColorByIndex(int count) {
      int[] themeColors = this.getThemeColors(count);
      return themeColors != null ? themeColors[ThemePalette.MAIN_CLIENT.ordinal()] : ThemeColorRegistry.getColor(ThemePalette.MAIN_CLIENT);
   }

   public boolean isMouseOverCloseButton(float amount, float inputAmount) {
      float computedAmount = this.panelY + 28.0F;
      float firstAmount = this.getContentBottom() - computedAmount;
      if (!(this.getMaxScroll() <= 0.0F) && MathPrecisionHelper.isHovered(amount, inputAmount, this.panelX + this.panelWidth - 5.5F, computedAmount, 3.0F, firstAmount)) {
         this.isDragging = true;
         this.dragScrollbar(inputAmount);
         return true;
      } else {
         return false;
      }
   }

   public List<String> getThemeNames() {
      ArrayList size = new ArrayList();
      size.add("Своя");

      for (ThemeStyle themeStyle : ThemeStyle.values()) {
         size.add(themeStyle.getName());
      }

      for (ThemeConfigEntry themeConfigEntry : ThemeConfigManager.getCustomThemes()) {
         size.add(themeConfigEntry.getDisplayName());
      }

      return size;
   }

   public void dragScrollbar(float amount) {
      float computedAmount = this.panelY + 28.0F;
      float firstAmount = this.getContentBottom() - computedAmount;
      float height = this.getMaxScroll();
      if (!(height <= 0.0F)) {
         float speed = firstAmount * Math.min(1.0F, firstAmount / this.getContentHeight());
         this.categoryOffset = this.scrollAnimation = MathPrecisionHelper.clamp((amount - computedAmount - speed / 2.0F) / (firstAmount - speed), 0.0F, 1.0F) * height;
      }
   }

   public void selectTheme(int count) {
      this.selectedThemeIndex = count;
      int[] paletteColors = this.getThemeColors(count);
      if (paletteColors != null) {
         ThemeColorRegistry.applyTheme(new ThemeConfigEntry("Selected", paletteColors, null, -1, false));
      }
   }

   public int[] getThemeColors(int index) {
      if (index == 0) {
         return ThemeStyle.getColor(ThemeConfigManager.getColor());
      }

      int computedIndex = ThemeStyle.values().length;
      if (index <= computedIndex) {
         return ThemeStyle.values()[index - 1].getColors();
      }

      List value = ThemeConfigManager.getCustomThemes();
      int firstIndex = index - computedIndex - 1;
      return firstIndex < value.size() ? ((ThemeConfigEntry)value.get(firstIndex)).getPaletteColors() : null;
   }

   public float getThemeRowY(int index) {
      return this.panelY + 28.0F + index * 24.0F - this.scrollAnimation;
   }

   public float getContentBottom() {
      return this.panelY + this.panelHeight - 6.0F;
   }

   public void resetTheme() {
      float y = this.panelY + 28.0F;
      float height = this.getContentBottom() - y;
      float computedHeight = this.getMaxScroll();
      if (!(computedHeight <= 0.0F)) {
         float x = this.panelX + this.panelWidth - 5.5F;
         int color = ThemeColorRegistry.getColor(ThemePalette.MAIN_CLIENT);
         GlowOutlineBatchRenderer.drawRoundedRect(x, y, 3.0F, height, 1.0F, GlowGradientTable.multiplyAlpha(color, 0.04F));
         float firstHeight = height * Math.min(1.0F, height / this.getContentHeight());
         float computedY = y + (height - firstHeight) * Math.min(1.0F, this.scrollAnimation / computedHeight);
         GlowOutlineBatchRenderer.drawRoundedRect(x, computedY, 3.0F, firstHeight, 1.0F, GlowGradientTable.multiplyAlpha(color, 0.48F));
      }
   }

   public float getContentHeight() {
      return this.getThemeNames().size() * 24.0F;
   }

   public void drawThemeRows() {
      List size = this.getThemeNames();
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT));
      int computedColor = ThemeColorRegistry.getRawColor(ThemePalette.FIELD_INACTIVE);
      float width = this.getContentWidth();

      for (int index = 0; index < size.size(); index++) {
         float x = this.panelX + 6.0F;
         float y = this.getThemeRowY(index);
         float computedX = x + 19.5F;
         int computedIndex = index == this.selectedThemeIndex ? 1 : 0;
         GlowOutlineBatchRenderer.drawRoundedRect(x, y, width, 20.0F, 5.0F, computedColor);
         int alpha = computedIndex != 0 ? this.getPaletteColorByIndex(index) : ThemeColorRegistry.getRawColor(ThemePalette.OUTLINE);
         GlowOutlineBatchRenderer.drawRoundedOutline(x, y, width, 20.0F, 5.0F, computedIndex != 0 ? 0.15F : 0.025F, alpha, 1.0F);
         GlowOutlineBatchRenderer.drawRoundedRect(computedX, y, 0.75F, 20.0F, 0.0F, ThemeColorRegistry.getRawColor(ThemePalette.SEPARATOR));
         fun.shpak.ui.UiFonts.ICONS
            .drawCenteredString("\ue997", x + 5.5F, y + 7.5F - fun.shpak.ui.UiFonts.ICONS.getFontHeight(7.0F) / 2.0F, this.getPaletteColorByIndex(index), 10.0F);
         fun.shpak.ui.UiFonts.REGULAR
            .drawClippedText((String)size.get(index), computedX + 5.0F, y + 8.5F - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(6.0F) / 2.0F, color, 7.0F, x + width - 4.0F, 6.0F);
      }
   }

   public boolean isMouseOverPanel(float amount, float inputAmount) {
      return MathPrecisionHelper.isHovered(
         amount,
         inputAmount,
         this.colorPalettePicker.getPickerX() + 7.0F,
         this.colorPalettePicker.getPickerY(),
         this.colorPalettePicker.getColor(),
         this.colorPalettePicker.getPickerHeight()
      );
   }

   public void drawColorPicker(float amount, float inputAmount) {
      this.colorPalettePicker.getProgressAnim().setExpanded(this.panelOpened);
      this.colorPalettePicker.getProgressAnim().setSpeed(0.3F);
      if (!(this.colorPalettePicker.getProgressAnim().getProgress() <= 0.0F)) {
         float color = this.panelX + 6.0F + (this.getContentWidth() - this.colorPalettePicker.getColor()) / 2.0F;
         this.colorPalettePicker.renderAt(color - 3.0F, this.getThemeRowY(0) + 20.0F + 4.5F);
         this.colorPalettePicker.beginAnimatedTransform(amount, inputAmount);
      }
   }

   public float getMaxScroll() {
      float contentBottom = this.getContentBottom() - (this.panelY + 28.0F);
      return Math.max(0.0F, this.getContentHeight() - contentBottom);
   }

   public static int findSelectedThemeIndex() {
      ThemeColorRegistry.reloadThemePresets();
      int index = ThemeColorRegistry.getSelectedPresetIndex();
      if (index >= 0) {
         return index + 1;
      } else {
         return Arrays.equals(ThemeColorRegistry.getAllThemeColors(), ThemeStyle.getColor(ThemeConfigManager.getColor())) ? 0 : -1;
      }
   }
}
