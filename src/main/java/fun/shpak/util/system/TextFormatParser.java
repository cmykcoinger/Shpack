package fun.shpak.util.system;

import fun.shpak.util.system.TextFormatParser.ParsedFormat;
import fun.shpak.util.math.NumberFormatUtil;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Generated;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TextFormatParser {
   public static final Pattern COLOR_TAG_PATTERN = Pattern.compile("\\$\\{(rgba|rgb)\\((\\d{1,3}),(\\d{1,3}),(\\d{1,3})(?:,(\\d{1,3}))?\\)}|\\$\\{reset}", 2);
   public static final HashMap<String, String> textFormatMap = new HashMap<>();

   public static String replaceNamedFormats(String result) {
      if (result == null || result.isEmpty()) {
         return result;
      }

      if (result.indexOf("${") < 0) {
         return result;
      }

      String computedResult = result;

      for (Entry entry : textFormatMap.entrySet()) {
         computedResult = computedResult.replace((CharSequence)entry.getKey(), (CharSequence)entry.getValue());
      }

      return computedResult;
   }

   public static String rgbTag(int index, int inputIndex, int firstIndex) {
      return "${rgb(" + index + "," + inputIndex + "," + firstIndex + ")}";
   }

   public static String rgbaTag(int count, int count2, int count3, int index) {
      return "${rgba(" + count + "," + count2 + "," + count3 + "," + index + ")}";
   }

   public static String formatColor(int color) {
      return rgbaTag(NumberFormatUtil.getRed(color), NumberFormatUtil.getGreen(color), NumberFormatUtil.getBlue(color), NumberFormatUtil.getAlpha(color));
   }

   public static Text rainbowText(String text) {
      MutableText result = Text.empty();

      for (int characterIndex = 0; characterIndex < text.length(); characterIndex++) {
         int index = NumberFormatUtil.formatHexColor(characterIndex);
         result.append(Text.literal(String.valueOf(text.charAt(characterIndex))).styled(style -> style.withColor(index)));
      }

      return result;
   }

   public static int blendArgb(int count, int count2, float progress) {
      return NumberFormatUtil.lerpArgb(count, count2, progress);
   }

   public static String resetColorTag() {
      return "${reset}";
   }

   public static String stripColorTags(String result) {
      if (result == null || result.isEmpty()) {
         return result;
      } else {
         return result.indexOf("${") < 0 ? result : COLOR_TAG_PATTERN.matcher(result).replaceAll("");
      }
   }

   public static String rgbTagName() {
      return "rgb";
   }

   public static String rgbaTagName() {
      return "rgba";
   }

   public static String formatWithRgb(String text, int count, int count2, int count3) {
      return COLOR_TAG_PATTERN.matcher(text).replaceAll(Matcher.quoteReplacement(rgbTag(count, count2, count3)));
   }

   public static String replaceColorTags(String text, int index, int inputIndex, int firstIndex, int secondIndex) {
      return COLOR_TAG_PATTERN.matcher(text).replaceAll(Matcher.quoteReplacement(rgbaTag(index, inputIndex, firstIndex, secondIndex)));
   }

   public static fun.shpak.util.system.TextFormatParser.ParsedFormat parseColorToken(String text, int characterIndex, int color) {
      if (text == null || characterIndex < 0 || characterIndex >= text.length() - 1) {
         return null;
      }

      if (text.charAt(characterIndex) == '$' && text.charAt(characterIndex + 1) == '{') {
         Matcher matcher = COLOR_TAG_PATTERN.matcher(text);
         if (!matcher.find(characterIndex) || matcher.start() != characterIndex) {
            return null;
         }

         if (matcher.group().equalsIgnoreCase(resetColorTag())) {
            return new fun.shpak.util.system.TextFormatParser.ParsedFormat(color, matcher.end() - characterIndex);
         }

         String computedText = matcher.group(1).toLowerCase();
         int value = getAlpha(Integer.parseInt(matcher.group(2)));
         int computedValue = getAlpha(Integer.parseInt(matcher.group(3)));
         int firstValue = getAlpha(Integer.parseInt(matcher.group(4)));
         int secondValue = computedText.equals(rgbaTagName()) && matcher.group(5) != null ? getAlpha(Integer.parseInt(matcher.group(5))) : NumberFormatUtil.getAlpha(color);
         return new fun.shpak.util.system.TextFormatParser.ParsedFormat(NumberFormatUtil.toRgba(value, computedValue, firstValue, secondValue), matcher.end() - characterIndex);
      } else {
         return null;
      }
   }

   public static String sanitizeText(String text) {
      return text != null && !text.isEmpty() ? stripColorTags(replaceNamedFormats(text)) : text;
   }

   public static int getAlpha(int count) {
      return Math.max(0, Math.min(255, count));
   }

   @Generated
   public TextFormatParser() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   static {
      textFormatMap.put("${black}", Formatting.BLACK.toString());
      textFormatMap.put("${dark_blue}", Formatting.DARK_BLUE.toString());
      textFormatMap.put("${dark_green}", Formatting.DARK_GREEN.toString());
      textFormatMap.put("${dark_aqua}", Formatting.DARK_AQUA.toString());
      textFormatMap.put("${dark_red}", Formatting.DARK_RED.toString());
      textFormatMap.put("${dark_purple}", Formatting.DARK_PURPLE.toString());
      textFormatMap.put("${orange}", Formatting.GOLD.toString());
      textFormatMap.put("${gray}", Formatting.GRAY.toString());
      textFormatMap.put("${dark_gray}", Formatting.DARK_GRAY.toString());
      textFormatMap.put("${blue}", Formatting.BLUE.toString());
      textFormatMap.put("${green}", Formatting.GREEN.toString());
      textFormatMap.put("${aqua}", Formatting.AQUA.toString());
      textFormatMap.put("${red}", Formatting.RED.toString());
      textFormatMap.put("${purple}", Formatting.LIGHT_PURPLE.toString());
      textFormatMap.put("${yellow}", Formatting.YELLOW.toString());
      textFormatMap.put("${white}", Formatting.WHITE.toString());
      textFormatMap.put("${bold}", Formatting.BOLD.toString());
      textFormatMap.put("${reset}", Formatting.RESET.toString());
   }

public record ParsedFormat(int color, int length) {
}
}
