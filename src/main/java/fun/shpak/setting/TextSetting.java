package fun.shpak.setting;
import fun.shpak.util.system.*;

import fun.shpak.setting.Setting;
import java.util.function.Supplier;

public class TextSetting extends Setting {
   public String value;
   public final int maxLength;

   public TextSetting(String inputName, String name) {
      this(inputName, name, 32);
   }

   public TextSetting(String inputName, String name, int count) {
      super(inputName);
      this.maxLength = Math.max(1, count);
      this.setText(name);
   }

   public fun.shpak.setting.TextSetting setVisibility(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public String getText() {
      return this.value;
   }

   public int getMaxLength() {
      return this.maxLength;
   }

   public void setText(String inputText) {
      if (inputText == null) {
         this.value = "";
      } else {
         StringBuilder builder = new StringBuilder();

         for (int characterIndex = 0; characterIndex < inputText.length() && builder.length() < this.maxLength; characterIndex++) {
            char character = inputText.charAt(characterIndex);
            if (!Character.isISOControl(character)) {
               builder.append(character);
            }
         }

         this.value = builder.toString();
      }
   }

   public String getValue() {
      return this.value;
   }
}
