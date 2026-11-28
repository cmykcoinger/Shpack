package fun.shpak.util.player;

import fun.shpak.util.system.PhrasesManager;
import java.util.Locale;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class AuctionLoreParser {
   public static long getItemPrice(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         LoreComponent loreComponent = (LoreComponent)itemStack.get(DataComponentTypes.LORE);
         if (loreComponent == null) {
            return -1L;
         }

         String text = PhrasesManager.PRICE_LABEL.toLowerCase(Locale.ROOT);

         for (Text firstText : loreComponent.lines()) {
            String string = firstText.getString();
            int index = string.toLowerCase(Locale.ROOT).indexOf(text);
            if (index >= 0) {
               long value = getLength(string, index + text.length());
               if (value > 0L) {
                  return value;
               }
            }
         }

         return -1L;
      } else {
         return -1L;
      }
   }

   public static long parsePriceLine(String text) {
      if (text == null) {
         return -1L;
      }

      String computedText = PhrasesManager.PRICE_LABEL.toLowerCase(Locale.ROOT);
      int index = text.toLowerCase(Locale.ROOT).indexOf(computedText);
      return index < 0 ? -1L : getLength(text, index + computedText.length());
   }

   public static long getLength(String text, int count) {
      int count2 = count;

      while (count2 < text.length() && !isDigit(text.charAt(count2))) {
         count2++;
      }

      if (count2 >= text.length()) {
         return -1L;
      }

      StringBuilder stringBuilder = new StringBuilder();
      int count3 = 0;

      while (count2 < text.length()) {
         char character = text.charAt(count2);
         if (isDigit(character)) {
            stringBuilder.append(character);
            count3 = 0;
         } else if (!isSeparator(character) || ++count3 > 1) {
            break;
         }

         count2++;
      }

      if (stringBuilder.isEmpty()) {
         return -1L;
      }

      try {
         return Long.parseLong(stringBuilder.toString());
      } catch (NumberFormatException exception) {
         return -1L;
      }
   }

   public static boolean isDigit(char character) {
      return character >= '0' && character <= '9';
   }

   public static boolean isSeparator(char character) {
      return character == ' ' || character == 160 || character == 8239 || character == ',';
   }
}
