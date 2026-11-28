package fun.shpak.ui;
import fun.shpak.util.system.*;

import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import fun.shpak.util.render.Render2D;

public enum UiFonts {
   MEDIUM(Fonts.fontBold15),
   REGULAR(Fonts.fontBold14),
   SEMIBOLD(Fonts.fontBold16),
   ICONS(Fonts.fontBold17);

   public final fun.shpak.util.render.FontFace font;

   private UiFonts(fun.shpak.util.render.FontFace inputFont) {
      this.font = inputFont;
   }

   public float getStringWidth(String text, float amount) {
      return text == null ? 0.0F : this.font.getStringWidth(stripTrailingWhitespace(text), amount);
   }

   public void drawCenteredString(String text, float x, float y, int index, float fontSize) {
      String computedText = stripTrailingWhitespace(text);
      if (computedText != null && !computedText.isEmpty()) {
         this.font.drawString(computedText, x, y, fontSize, GlowOutlineBatchRenderer.swapColorChannels(index));
      }
   }

   public void drawClippedText(String text, float x, float y, int color, float fontSize, float amount, float inputAmount) {
      color = GlowOutlineBatchRenderer.swapColorChannels(color);
      String computedText = stripTrailingWhitespace(text);
      if (computedText != null && !computedText.isEmpty()) {
         if (x + this.getStringWidth(computedText, fontSize) <= amount - Math.max(inputAmount, 0.0F)) {
            this.font.drawString(computedText, x, y, fontSize, color);
         } else {
            float computedAmount = amount - Math.max(inputAmount, 0.0F);
            int alpha = color >>> 24;
            int index = color & 16777215;
            float computedX = x;
            int characterIndex = 0;

            while (characterIndex < computedText.length()) {
               int computedIndex = computedText.codePointAt(characterIndex);
               int firstIndex = Character.charCount(computedIndex);
               String firstText = computedText.substring(characterIndex, characterIndex + firstIndex);
               float textWidth = this.font.getStringWidth(firstText, fontSize);
               if (Character.isWhitespace(computedIndex)) {
                  computedX += textWidth;
                  characterIndex += firstIndex;
               } else {
                  float firstAmount = computedX + textWidth / 2.0F;
                  if (firstAmount >= amount) {
                     break;
                  }

                  float secondAmount = 1.0F;
                  if (inputAmount > 0.0F && firstAmount > computedAmount) {
                     secondAmount = 1.0F - MathPrecisionHelper.clamp((firstAmount - computedAmount) / inputAmount, 0.0F, 1.0F);
                  }

                  int secondIndex = Math.round(alpha * secondAmount);
                  if (secondIndex > 0) {
                     this.font.drawString(firstText, computedX, y, fontSize, secondIndex << 24 | index);
                  }

                  computedX += textWidth;
                  characterIndex += firstIndex;
               }
            }
         }
      }
   }

   public float getFontHeight(float fontHeight) {
      return fontHeight;
   }

   public void drawStringSimple(String text, float x, float y, int color, float fontSize, float amount) {
      String computedText = stripTrailingWhitespace(text);
      if (computedText != null) {
         if (computedText.length() >= 2 && !(this.getStringWidth(computedText, fontSize) <= amount)) {
            int characterIndex = this.fitPrefixToWidth(computedText, fontSize, amount);
            int index = !Character.isWhitespace(computedText.charAt(characterIndex - 1)) && !Character.isWhitespace(computedText.charAt(characterIndex)) ? 0 : 1;
            String firstText = computedText.substring(0, characterIndex).stripTrailing() + (index != 0 ? "" : "-");
            String secondText = computedText.substring(characterIndex).stripLeading();
            float fontHeight = this.getFontHeight(fontSize);
            this.drawCenteredString(firstText, x, y - fontHeight / 2.0F, color, fontSize);
            if (!secondText.isEmpty()) {
               this.drawCenteredString(secondText, x, y + fontHeight / 2.0F, color, fontSize);
            }
         } else {
            this.drawCenteredString(text, x, y, color, fontSize);
         }
      }
   }

   public void drawStringShadowDetailed(String text, float amount, float inputAmount, int index, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount) {
      String computedText = stripTrailingWhitespace(text);
      if (computedText != null && !computedText.isEmpty()) {
         Render2D.getFontManager()
            .drawStringRotated(this.font.getFontName(), computedText, amount, inputAmount, firstAmount, GlowOutlineBatchRenderer.swapColorChannels(index), secondAmount, thirdAmount, fourthAmount);
      }
   }

   public int fitPrefixToWidth(String text, float amount, float inputAmount) {
      int characterIndex = Character.charCount(text.codePointAt(0));

      while (characterIndex < text.length()) {
         int endIndex = characterIndex + Character.charCount(text.codePointAt(characterIndex));
         if (endIndex >= text.length() || this.getStringWidth(text.substring(0, endIndex) + "-", amount) > inputAmount) {
            break;
         }

         characterIndex = endIndex;
      }

      return Math.min(characterIndex, text.length() - 1);
   }

   public static String stripTrailingWhitespace(String result) {
      if (result != null && !result.isEmpty()) {
         int endIndex = result.length();

         while (endIndex > 0) {
            int index = result.codePointBefore(endIndex);
            if (!Character.isWhitespace(index)) {
               break;
            }

            endIndex -= Character.charCount(index);
         }

         return endIndex == result.length() ? result : result.substring(0, endIndex);
      } else {
         return result;
      }
   }
}
