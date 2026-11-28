package fun.shpak.util.render;
import fun.shpak.util.system.*;

import fun.shpak.util.system.TextFormatParser;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Render2D;

public class FontFace {
   public final String fontName;

   public FontFace(String inputFontName) {
      this.fontName = inputFontName;
   }

   public void drawString(String text, float x, float y, float fontSize, int color) {
      Render2D.getFontManager().drawString(this.fontName, text, x, y, fontSize, color);
   }

   public float getLineHeight(float amount) {
      return Render2D.getFontManager().getLineHeight(this.fontName, amount);
   }

   public float getRightAlignedX(String text, float rightX, float fontSize) {
      return rightX - Render2D.getFontManager().getCachedStringWidth(this.fontName, text, fontSize);
   }

   public float getStringWidth(String text, float fontSize) {
      return Render2D.getFontManager().getStringWidth(this.fontName, text, fontSize);
   }

   public void drawCenteredIcon(String text, float x, float y, float fontSize, int color) {
      Render2D.getFontManager().drawCenteredString(this.fontName, text, x, y, fontSize, color);
   }

   public void drawCenteredText(String name, float x, float y, float amount, int color, float size) {
      Render2D.getFontManager().drawStringCentered(this.fontName, name, x, y, size, amount, color);
   }

   public void drawShadowText(String text, float x, float y, float fontSize, int color) {
      Render2D.getFontManager().drawStringWithShadow(this.fontName, text, x, y, fontSize, color);
   }

   public void drawStringCentered(String text, float amount, float y, float fontSize, int color, int inputColor) {
      this.drawStringGradientStep(text, amount - this.getStringWidth(text, fontSize) / 2.0F, y, color, inputColor, fontSize);
   }

   public void drawStringGradientStep(String text, float x, float y, int color, int inputColor, float fontSize) {
      this.drawStringGradientDetailed(text, x, y, color, inputColor, fontSize, 8);
   }

   public void drawStringGradientDetailed(String text, float x, float speed, int count, int count2, float dist, int count3) {
      StringBuilder stringBuilder = new StringBuilder(text.length() * 12);

      for (int characterIndex = 0; characterIndex < text.length(); characterIndex++) {
         char character = text.charAt(characterIndex);
         stringBuilder.append(TextFormatParser.formatColor(NumberFormatUtil.argbToColorInt(count3, characterIndex * count3, count, count2))).append(character);
      }

      this.drawString(stringBuilder.toString(), x, speed, dist, -1);
   }

   public void drawGradientText(String text, float x, float y, int color, int index, float fontSize) {
      if (text != null && !text.isEmpty()) {
         int length = text.length();
         if (length == 1) {
            this.drawString(TextFormatParser.formatColor(color) + text, x, y, fontSize, -1);
         } else {
            int alpha = color >> 24 & 0xFF;
            int computedIndex = color >> 16 & 0xFF;
            int firstIndex = color >> 8 & 0xFF;
            int secondIndex = color & 0xFF;
            int computedAlpha = index >> 24 & 0xFF;
            int thirdIndex = index >> 16 & 0xFF;
            int fourthIndex = index >> 8 & 0xFF;
            int fifthIndex = index & 0xFF;
            float amount = 1.0F / (length - 1);
            StringBuilder builder = new StringBuilder(length * 12);

            for (int characterIndex = 0; characterIndex < length; characterIndex++) {
               float computedAmount = characterIndex * amount;
               computedAmount = 0.5F - 0.5F * (float)Math.cos(Math.PI * computedAmount);
               int sixthIndex = alpha + Math.round((computedAlpha - alpha) * computedAmount);
               int seventhIndex = computedIndex + Math.round((thirdIndex - computedIndex) * computedAmount);
               int eighthIndex = firstIndex + Math.round((fourthIndex - firstIndex) * computedAmount);
               int ninthIndex = secondIndex + Math.round((fifthIndex - secondIndex) * computedAmount);
               int computedColor = sixthIndex << 24 | seventhIndex << 16 | eighthIndex << 8 | ninthIndex;
               builder.append(TextFormatParser.formatColor(computedColor)).append(text.charAt(characterIndex));
            }

            this.drawString(builder.toString(), x, y, fontSize, -1);
         }
      }
   }

   public void drawOutlinedText(String text, float x, float y, float fontSize, int color, float outlineWidth) {
      Render2D.getFontManager().drawStringWithOutline(this.fontName, text, x, y, fontSize, color, outlineWidth, color);
   }

   public void drawCharacterSequence(CharSequence charSequence, double amount, double y, int index, int inputIndex, float fontSize) {
      if (charSequence != null) {
         int length = charSequence.length();
         if (length != 0) {
            float computedAmount = 0.0F;
            int computedIndex = length == 1 ? 1 : 0;
            float firstAmount = computedIndex != 0 ? 0.0F : 1.0F / (length - 1);
            int alpha = index >>> 24 & 0xFF;
            int firstIndex = index >>> 16 & 0xFF;
            int secondIndex = index >>> 8 & 0xFF;
            int thirdIndex = index & 0xFF;
            int computedAlpha = inputIndex >>> 24 & 0xFF;
            int fourthIndex = inputIndex >>> 16 & 0xFF;
            int fifthIndex = inputIndex >>> 8 & 0xFF;
            int sixthIndex = inputIndex & 0xFF;
            StringBuilder builder = new StringBuilder(1);
            builder.append('\u0000');

            for (int characterIndex = 0; characterIndex < length; characterIndex++) {
               char character = charSequence.charAt(characterIndex);
               float secondAmount = computedIndex != 0 ? 0.0F : characterIndex * firstAmount;
               int seventhIndex = alpha + Math.round((computedAlpha - alpha) * secondAmount);
               int eighthIndex = firstIndex + Math.round((fourthIndex - firstIndex) * secondAmount);
               int ninthIndex = secondIndex + Math.round((fifthIndex - secondIndex) * secondAmount);
               int tenthIndex = thirdIndex + Math.round((sixthIndex - thirdIndex) * secondAmount);
               int color = (seventhIndex & 0xFF) << 24 | (eighthIndex & 0xFF) << 16 | (ninthIndex & 0xFF) << 8 | tenthIndex & 0xFF;
               builder.setCharAt(0, character);
               String text = TextFormatParser.formatColor(color) + builder;
               this.drawString(text, (float)(amount + computedAmount), (float)y, fontSize, -1);
               computedAmount += this.getStringWidth(text, fontSize);
            }
         }
      }
   }

   public void drawTextWithFade(String text, float rightX, float y, float leftLimit, int color, float fontSize) {
      Render2D.getFontManager().drawRightAlignedFadedText(this.fontName, text, rightX, y, fontSize, leftLimit, color);
   }

   public void drawClippedText(String text, float x, float y, float clipWidth, int color, float fontSize) {
      Render2D.getFontManager().drawScrollingText(this.fontName, text, x, y, fontSize, clipWidth, color);
   }

   public float getWrappedTextHeight(String text, float amount, float inputAmount) {
      if (text != null && !text.isEmpty()) {
         String[] textArray = text.split(" ");
         StringBuilder builder = new StringBuilder();
         int index = 1;

         for (String firstText : textArray) {
            String length = builder.length() == 0 ? firstText : builder + " " + firstText;
            if (this.getStringWidth(length, inputAmount) > amount) {
               builder = new StringBuilder(firstText);
               index++;
            } else {
               builder = new StringBuilder(length);
            }
         }

         return index * this.getLineHeight(inputAmount);
      } else {
         return 0.0F;
      }
   }

   public String getFontName() {
      return this.fontName;
   }

   public void drawWrappedText(String text, float x, float inputY, float maxWidth, int color, float fontSize) {
      String[] textArray = text.split(" ");
      StringBuilder builder = new StringBuilder();
      float y = inputY;

      for (String firstText : textArray) {
         String length = builder.length() == 0 ? firstText : builder + " " + firstText;
         float textWidth = this.getStringWidth(length, fontSize);
         if (textWidth > maxWidth) {
            this.drawString(builder.toString(), x, y, fontSize, color);
            builder = new StringBuilder(firstText);
            y += this.getLineHeight(fontSize);
         } else {
            builder = new StringBuilder(length);
         }
      }

      if (builder.length() > 0) {
         this.drawString(builder.toString(), x, y, fontSize, color);
      }
   }

   public void drawStringScaledRotated(String inputText, float secondAmount, float speed, float dist, int count, float amount, float inputAmount, float firstAmount) {
      Render2D.getFontManager().drawTransformedText(this.fontName, inputText, secondAmount, speed, amount, dist, count, inputAmount, firstAmount);
   }
}
