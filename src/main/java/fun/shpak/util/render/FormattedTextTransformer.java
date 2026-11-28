package fun.shpak.util.render;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextContent;
import net.minecraft.text.PlainTextContent.Literal;
import net.minecraft.util.Formatting;

public class FormattedTextTransformer {
   public static final Map<String, String> glyphReplacements = new LinkedHashMap<>();

   static {
      glyphReplacements.put("ꔗ", Formatting.BLUE + "MODER");
      glyphReplacements.put("ꔥ", Formatting.BLUE + "ST.MODER");
      glyphReplacements.put("ꔡ", Formatting.LIGHT_PURPLE + "MODER+");
      glyphReplacements.put("ꔀ", Formatting.GRAY + "PLAYER");
      glyphReplacements.put("ꔉ", Formatting.YELLOW + "HELPER");
      glyphReplacements.put("◆", "@");
      glyphReplacements.put("┃", "|");
      glyphReplacements.put("ꕆ", Formatting.YELLOW + "PEGAS");
      glyphReplacements.put("ꔸ", Formatting.YELLOW + "GOD");
      glyphReplacements.put("ꔳ", Formatting.AQUA + "Ml.admin");
      glyphReplacements.put("ꔅ", Formatting.RED + "Y" + Formatting.WHITE + "T");
      glyphReplacements.put("ꔂ", Formatting.BLUE + "D.MODER");
      glyphReplacements.put("ꕠ", Formatting.YELLOW + "D.HELPER");
      glyphReplacements.put("ꕄ", Formatting.RED + "VAMPIRE");
      glyphReplacements.put("ꔖ", Formatting.AQUA + "OVERLORD");
      glyphReplacements.put("ꕈ", Formatting.GREEN + "COBRA");
      glyphReplacements.put("ꔨ", Formatting.LIGHT_PURPLE + "DRAGON");
      glyphReplacements.put("ꔤ", Formatting.RED + "IMPERATOR");
      glyphReplacements.put("ꔠ", Formatting.GOLD + "MAGISTER");
      glyphReplacements.put("ꔄ", Formatting.BLUE + "HERO");
      glyphReplacements.put("ꔒ", Formatting.GREEN + "AVENGER");
      glyphReplacements.put("ꕒ", Formatting.WHITE + "RABBIT");
      glyphReplacements.put("ꔈ", Formatting.YELLOW + "TITAN");
      glyphReplacements.put("ꕀ", Formatting.DARK_GREEN + "HYDRA");
      glyphReplacements.put("ꔶ", Formatting.GOLD + "TIGER");
      glyphReplacements.put("ꔲ", Formatting.DARK_PURPLE + "BULL");
      glyphReplacements.put("ꕖ", Formatting.BLACK + "BUNNY");
      glyphReplacements.put("ꕗꕘ", Formatting.YELLOW + "SPONSOR");
      glyphReplacements.put("\ud83d\udd25", "@");
      glyphReplacements.put("ᴀ", "A");
      glyphReplacements.put("ʙ", "B");
      glyphReplacements.put("ᴄ", "C");
      glyphReplacements.put("ᴅ", "D");
      glyphReplacements.put("ᴇ", "E");
      glyphReplacements.put("ғ", "F");
      glyphReplacements.put("ɢ", "G");
      glyphReplacements.put("ʜ", "H");
      glyphReplacements.put("ɪ", "I");
      glyphReplacements.put("ᴊ", "J");
      glyphReplacements.put("ᴋ", "K");
      glyphReplacements.put("ʟ", "L");
      glyphReplacements.put("ᴍ", "M");
      glyphReplacements.put("ɴ", "N");
      glyphReplacements.put("ꜱ", "S");
      glyphReplacements.put("ᴏ", "O");
      glyphReplacements.put("ᴘ", "P");
      glyphReplacements.put("ǫ", "Q");
      glyphReplacements.put("ʀ", "R");
      glyphReplacements.put("ᴛ", "T");
      glyphReplacements.put("ᴜ", "U");
      glyphReplacements.put("ᴠ", "V");
      glyphReplacements.put("ᴡ", "W");
      glyphReplacements.put("ꜰ", "F");
      glyphReplacements.put("ʏ", "Y");
      glyphReplacements.put("ᴢ", "Z");
   }

   public static String replaceGlyphs(String result) {
      for (Entry entry : glyphReplacements.entrySet()) {
         result = result.replace((CharSequence)entry.getKey(), (CharSequence)entry.getValue());
      }

      return result;
   }

   public static Text replaceText(Text result, String text, String inputText) {
      if (result != null && text != null && inputText != null) {
         MutableText style = Text.empty().setStyle(result.getStyle());
         appendReplacedText(style, result, text, inputText);
         return style;
      } else {
         return result;
      }
   }

   public static void appendReplacedText(MutableText text, Text inputText, String firstText, String secondText) {
      TextContent content = inputText.getContent();
      Style style = inputText.getStyle();
      if (content instanceof Literal literal) {
         Pattern pattern = Pattern.compile(Pattern.quote(firstText), 2);
         text.append(Text.literal(pattern.matcher(literal.string()).replaceAll(secondText)).setStyle(style));
      }

      for (Text thirdText : inputText.getSiblings()) {
         appendReplacedText(text, thirdText, firstText, secondText);
      }
   }

   public static Text normalizeText(Text result) {
      for (Entry entry : glyphReplacements.entrySet()) {
         if (result.getString().contains((CharSequence)entry.getKey())) {
            result = replaceText(result, (String)entry.getKey(), (String)entry.getValue());
         }
      }

      return result;
   }
}
