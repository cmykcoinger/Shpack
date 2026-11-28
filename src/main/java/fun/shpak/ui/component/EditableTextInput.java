package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.util.render.GlowOutlineBatchRenderer;
import fun.shpak.util.render.Render2D;
import org.lwjgl.glfw.GLFW;

public class EditableTextInput {
   public static fun.shpak.ui.component.EditableTextInput focusedInput = null;
   public final fun.shpak.ui.component.TextSelection selection = new fun.shpak.ui.component.TextSelection();
   public final fun.shpak.ui.component.TextInputStyle style;
   public float posX;
   public float posY;
   public float inputWidth;
   public float inputHeight;
   public String text = "";
   public boolean focused = false;
   public boolean isTyping = false;
   public boolean selectAllActive = false;
   public boolean flag = false;

   public EditableTextInput(float inputPosX, float inputPosY, float inputInputWidth, float inputInputHeight, fun.shpak.ui.component.TextInputStyle inputColorPicker) {
      this.posX = inputPosX;
      this.posY = inputPosY;
      this.inputWidth = inputInputWidth;
      this.inputHeight = inputInputHeight;
      this.style = inputColorPicker;
   }

   public float getInputWidth() {
      return this.inputWidth;
   }

   public void setX(float inputPosX) {
      this.posX = inputPosX;
   }

   public void setPosY(float inputPosY) {
      this.posY = inputPosY;
   }

   public boolean isFocused() {
      return this.focused;
   }

   public void onKeyPressed(int index) {
      if (this.focused && this.isTyping) {
         long timestamp = GLFW.glfwGetCurrentContext();
         int computedIndex = GLFW.glfwGetKey(timestamp, 341) != 1 && GLFW.glfwGetKey(timestamp, 345) != 1 ? 0 : 1;
         if (computedIndex != 0 && index == 65) {
            if (!this.text.isEmpty()) {
               this.selection.setSelectionStart(0);
               this.selection.setSelectionEnd(this.text.length());
               this.selection.setCursorPosition(this.selection.getSelectionEnd());
               this.selectAllActive = true;
            }
         } else if (computedIndex != 0 && index == 67) {
            if (this.selection.hasSelection()) {
               int startIndex = this.selection.getSelectionMin();
               int endIndex = this.selection.getSelectionMax();
               if (startIndex < endIndex) {
                  GLFW.glfwSetClipboardString(timestamp, this.text.substring(startIndex, endIndex));
               }
            }
         } else if (computedIndex != 0 && index == 86) {
            String computedText = GLFW.glfwGetClipboardString(timestamp);
            if (computedText != null && !computedText.isEmpty()) {
               this.insertText(computedText);
            }
         } else if (index == 259) {
            if (this.selection.hasSelection()) {
               int computedEndIndex = this.selection.getSelectionMin();
               int computedStartIndex = this.selection.getSelectionMax();
               this.text = this.text.substring(0, computedEndIndex) + this.text.substring(computedStartIndex);
               this.selection.setCursorPosition(computedEndIndex);
               this.selection.clearSelection();
               this.selectAllActive = false;
            } else if (this.selection.getCursorPosition() > 0 && !this.text.isEmpty()) {
               this.text = this.text.substring(0, this.selection.getCursorPosition() - 1) + this.text.substring(this.selection.getCursorPosition());
               this.selection.setCursorPosition(this.selection.getCursorPosition() - 1);
            }
         } else if (index == 257 || index == 256) {
            this.setIsTyping();
         }
      }
   }

   public void setText(String inputText) {
      this.text = inputText;
   }

   public void onCharacterTyped(char character) {
      if (this.focused && this.isTyping && !Character.isISOControl(character)) {
         this.insertText(String.valueOf(character));
      }
   }

   public void render() {
      this.render(1.0F);
   }

   public boolean focusAtMousePosition(float amount, float inputAmount) {
      boolean computedFocused = this.focused;
      this.focused = ((((amount >= this.posX
            && amount <= this.posX + this.inputWidth - 1.0F
            && inputAmount >= this.posY
            && inputAmount <= this.posY + this.inputHeight - 1.0F
         ? 1
         : 0)) & 1) != 0);
      if (this.focused && !computedFocused) {
         if (focusedInput != null && focusedInput != this) {
            focusedInput.setIsTyping();
         }

         this.isTyping = true;
         focusedInput = this;
      } else if (!this.focused) {
         this.setIsTyping();
      }

      if (this.focused) {
         this.selection.setCursorPosition(this.getCharacterIndexAtX(amount));
         this.selection.setSelectionStart(this.selection.getCursorPosition());
         this.selection.setSelectionEnd(this.selection.getCursorPosition());
         this.selectAllActive = false;
      }

      return this.focused;
   }

   public String getText() {
      return this.text;
   }

   public boolean handleMouseClick(double amount, int index) {
      if (!this.focused || !this.isTyping) {
         return false;
      }

      if (index != 0) {
         return false;
      }

      int color = this.getCharacterIndexAtX((float)amount);
      this.selection.setSelectionEnd(Math.max(0, Math.min(color, this.text.length())));
      this.selectAllActive = this.selection.hasSelection();
      this.selection.setCursorPosition(this.selection.getSelectionEnd());
      return true;
   }

   public void setFocused(boolean enabled) {
      this.focused = enabled;
   }

   public void setPosX(float inputPosX, float speed, float dist, float inputInputHeight) {
      this.posX = inputPosX;
      this.posY = speed;
      this.inputWidth = dist;
      this.inputHeight = inputInputHeight;
   }

   public void drawTextAndSelection(float amount) {
      String computedText = this.style.placeholderText;
      float fontSize = this.style.fontSize;
      float x = this.posX + 5.0F;
      if (this.style == fun.shpak.ui.component.TextInputStyle.COLOR_PICKER) {
         x--;
      }

      float computedAmount = Math.max(0.0F, this.inputWidth - 10.0F);
      int index = this.text.isEmpty() && !this.focused ? 1 : 0;
      int startIndex = 0;
      int endIndex = 0;
      String firstText;
      if (index != 0) {
         firstText = computedText;

         for (int computedIndex = computedText.length(); computedIndex > 1 && fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(firstText, fontSize) > computedAmount; computedIndex--) {
            firstText = firstText.substring(0, computedIndex - 1);
         }
      } else {
         int cursorPosition = Math.max(0, Math.min(this.selection.getCursorPosition(), this.text.length()));
         this.selection.setCursorPosition(cursorPosition);
         startIndex = Math.max(0, Math.min(this.selection.getScrollStartIndex(), this.text.length()));
         if (this.selection.getCursorPosition() < startIndex) {
            startIndex = this.selection.getCursorPosition();
         }

         while (
            startIndex < this.selection.getCursorPosition()
               && fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, this.selection.getCursorPosition()), fontSize) > computedAmount
         ) {
            startIndex++;
         }

         endIndex = startIndex;

         while (endIndex < this.text.length() && !(fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, endIndex + 1), fontSize) > computedAmount)) {
            endIndex++;
         }

         if (endIndex <= startIndex) {
            endIndex = Math.min(this.text.length(), startIndex + 1);
         }

         firstText = this.text.substring(startIndex, endIndex);
         this.selection.setScrollStartIndex(startIndex);
      }

      boolean enabled = this.selection.hasSelection();
      if (index == 0 && enabled) {
         int color = this.selection.getSelectionMin();
         int selectionMax = this.selection.getSelectionMax();
         int computedStartIndex = Math.max(color, startIndex);
         int computedEndIndex = Math.min(selectionMax, endIndex);
         if (computedStartIndex < computedEndIndex) {
            float textWidth = fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, computedStartIndex), fontSize);
            float width = fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(computedStartIndex, computedEndIndex), fontSize);
            float height = fun.shpak.ui.UiFonts.MEDIUM.getFontHeight(fontSize);
            Render2D.drawQuad(
               x + textWidth,
               this.posY + (this.inputHeight / 2.0F - 4.5F),
               width,
               height,
               GlowOutlineBatchRenderer.swapColorChannels(GlowGradientTable.rgba(26, 53, 255, 255))
            );
         }
      }

      if (index == 0 && this.isTyping && !enabled) {
         float computedTextWidth = fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, Math.min(this.selection.getCursorPosition(), this.text.length())), fontSize);
         float computedX = Math.min(x + computedTextWidth, this.posX + this.inputWidth - 5.0F);
         float currentTimeMillis = (float)(Math.sin(System.currentTimeMillis() / 150.0) * 0.5 + 0.5);
         float y = this.posY + (this.inputHeight / 2.0F - 3.5F);
         Render2D.drawQuad(
            computedX, y, 0.5F, this.style.fontSize, GlowOutlineBatchRenderer.swapColorChannels(GlowGradientTable.multiplyAlpha(-1, currentTimeMillis * amount))
         );
      }

      ThemePalette computedColor = this.text.isEmpty() ? ThemePalette.TEXT_INACTIVE : ThemePalette.TEXT;
      int firstColor = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(computedColor), ThemeColorRegistry.getAlpha(computedColor) * amount);
      float computedY = this.posY + (this.inputHeight / 2.0F - 3.5F);
      if (this.style == fun.shpak.ui.component.TextInputStyle.GUI) {
         computedY--;
      }

      fun.shpak.ui.UiFonts.MEDIUM.drawCenteredString(firstText, x, computedY, firstColor, fontSize);
   }

   public void render(float amount) {
      this.style.drawBackground(this, amount);
      this.drawTextAndSelection(amount);
   }

   public void replaceSelection(String inputText) {
      if (this.selection.hasSelection()) {
         int endIndex = this.selection.getSelectionMin();
         int startIndex = this.selection.getSelectionMax();
         this.text = this.text.substring(0, endIndex) + inputText + this.text.substring(startIndex);
         this.selection.setCursorPosition(endIndex + inputText.length());
         this.selection.clearSelection();
         this.selectAllActive = false;
      } else {
         this.text = this.text.substring(0, this.selection.getCursorPosition()) + inputText + this.text.substring(this.selection.getCursorPosition());
         this.selection.setCursorPosition(this.selection.getCursorPosition() + inputText.length());
      }
   }

   public void insertText(String inputText) {
      if (inputText != null && !inputText.isEmpty()) {
         String computedText = inputText;
         if (this.flag) {
            StringBuilder builder = new StringBuilder(inputText.length());

            for (int characterIndex = 0; characterIndex < inputText.length(); characterIndex++) {
               char character = inputText.charAt(characterIndex);
               if (character >= '0' && character <= '9') {
                  builder.append(character);
               }
            }

            computedText = builder.toString();
            if (computedText.isEmpty()) {
               return;
            }
         }

         this.replaceSelection(computedText);
      }
   }

   public float getInputHeight() {
      return this.inputHeight;
   }

   public float getPosX() {
      return this.posX;
   }

   public int getCharacterIndexAtX(float amount) {
      float computedAmount = this.style.fontSize;
      float firstAmount = this.posX + 5.0F;
      float secondAmount = amount - firstAmount;
      int startIndex = this.selection.getScrollStartIndex();
      int endIndex = this.text.length();
      if (secondAmount <= 0.0F) {
         return startIndex;
      }

      float textWidth = fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, endIndex), computedAmount);
      if (secondAmount >= textWidth) {
         return endIndex;
      }

      int index = startIndex;
      int computedIndex = endIndex;

      while (index < computedIndex) {
         int computedEndIndex = index + computedIndex >>> 1;
         float computedTextWidth = fun.shpak.ui.UiFonts.MEDIUM.getStringWidth(this.text.substring(startIndex, computedEndIndex), computedAmount);
         if (computedTextWidth < secondAmount) {
            index = computedEndIndex + 1;
         } else {
            computedIndex = computedEndIndex;
         }
      }

      return Math.max(startIndex, Math.min(index, endIndex));
   }

   public void setTyping(boolean enabled) {
      this.isTyping = enabled;
   }

   public void setIsTyping() {
      this.isTyping = false;
      this.focused = false;
      this.selectAllActive = false;
      this.selection.clearSelection();
      if (focusedInput == this) {
         focusedInput = null;
      }
   }

   public float getPosY() {
      return this.posY;
   }
}
