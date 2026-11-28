package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.util.render.GlowOutlineBatchRenderer;

public enum TextInputStyle {
   GUI("Search", 7.5F, 5) {
      @Override
      public void drawBackground(fun.shpak.ui.component.EditableTextInput timer, float alpha) {
         GlowOutlineBatchRenderer.drawRoundedRect(
            timer.posX, timer.posY, timer.inputWidth, timer.inputHeight, 6.0F, GlowGradientTable.multiplyAlpha(ModuleComponent.getAlpha(), alpha)
         );
         int iconColor = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT) * alpha);
         fun.shpak.ui.UiFonts.ICONS
            .drawCenteredString(
               "\ue8b6",
               timer.posX + timer.inputWidth - 16.0F - 2.0F,
               timer.posY + timer.inputHeight / 2.0F - fun.shpak.ui.UiFonts.ICONS.getFontHeight(8.0F) / 2.0F - 2.0F,
               iconColor,
               10.0F
            );
      }
   },
   COLOR_PICKER("RRGGBBAA", 6.0F, 2) {
      @Override
      public void drawBackground(fun.shpak.ui.component.EditableTextInput editableTextInput, float amount) {
         GlowOutlineBatchRenderer.drawRoundedRect(
            editableTextInput.posX, editableTextInput.posY, editableTextInput.inputWidth, editableTextInput.inputHeight, super.cornerRadius, GlowGradientTable.rgba(255, 255, 255, (int)(25.0F * amount))
         );
         GlowOutlineBatchRenderer.drawRoundedOutline(
            editableTextInput.posX, editableTextInput.posY, editableTextInput.inputWidth, editableTextInput.inputHeight, super.cornerRadius, 0.05F, GlowGradientTable.rgba(255, 255, 255, (int)(10.0F * amount)), amount
         );
      }
   };

   public final String placeholderText;
   public final float fontSize;
   public final int cornerRadius;

   private TextInputStyle(String name, float inputFontSize, int count2) {
      this.placeholderText = name;
      this.fontSize = inputFontSize;
      this.cornerRadius = count2;
   }

   public void drawBackground(fun.shpak.ui.component.EditableTextInput editableTextInput, float amount) {
   }
}
