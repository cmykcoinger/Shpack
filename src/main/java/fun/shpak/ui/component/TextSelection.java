package fun.shpak.ui.component;
import fun.shpak.util.system.*;

public final class TextSelection {
   public int cursorPosition = 0;
   public int selectionStart = 0;
   public int selectionEnd = 0;
   public int scrollStartIndex = 0;

   public int getCursorPosition() {
      return this.cursorPosition;
   }

   public int getSelectionMin() {
      return Math.min(this.selectionStart, this.selectionEnd);
   }

   public void setSelectionStart(int count) {
      this.selectionStart = count;
   }

   public int getScrollStartIndex() {
      return this.scrollStartIndex;
   }

   public int getSelectionMax() {
      return Math.max(this.selectionStart, this.selectionEnd);
   }

   public boolean hasSelection() {
      return this.selectionStart != this.selectionEnd;
   }

   public void setScrollStartIndex(int count) {
      this.scrollStartIndex = count;
   }

   public void clearSelection() {
      this.selectionStart = this.cursorPosition;
      this.selectionEnd = this.cursorPosition;
   }

   public void setCursorPosition(int count) {
      this.cursorPosition = count;
   }

   public int getSelectionEnd() {
      return this.selectionEnd;
   }

   public void setSelectionEnd(int count) {
      this.selectionEnd = count;
   }

   public int getSelectionStart() {
      return this.selectionStart;
   }
}
