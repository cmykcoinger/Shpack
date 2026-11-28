package fun.shpak.util.render;
import fun.shpak.util.system.*;

import fun.shpak.util.render.ArgbColor;
import fun.shpak.util.render.RgbTextMarkup.TextChunk;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RgbTextMarkup {
   public static final Pattern MARKUP_PATTERN = Pattern.compile("\\$\\{(rgba|rgb)\\((\\d{1,3}),(\\d{1,3}),(\\d{1,3})(?:,(\\d{1,3}))?\\)}|\\$\\{reset}", 2);

   public static String rgbTag(int index, int inputIndex, int firstIndex) {
      return String.format("${rgb(%s,%s,%s)}", index, inputIndex, firstIndex);
   }

   public static String rgbaTag(int index, int inputIndex, int firstIndex, int secondIndex) {
      return String.format("${rgba(%s,%s,%s,%s)}", index, inputIndex, firstIndex, secondIndex);
   }

   public static String colorTag(int color) {
      return rgbaTag(fun.shpak.util.render.ArgbColor.getRed(color), fun.shpak.util.render.ArgbColor.getGreen(color), fun.shpak.util.render.ArgbColor.getBlue(color), fun.shpak.util.render.ArgbColor.getAlpha(color));
   }

   public static String resetTag() {
      return "${reset}";
   }

   public static String stripFormatting(String text) {
      return text == null ? "" : MARKUP_PATTERN.matcher(text).replaceAll("");
   }

   public static List<fun.shpak.util.render.RgbTextMarkup.TextChunk> parseColorRuns(String text, int index) {
      ArrayList result = new ArrayList();
      if (text != null && !text.isEmpty()) {
         Matcher matcher = MARKUP_PATTERN.matcher(text);
         int startIndex = 0;
         int color = index;

         while (matcher.find()) {
            if (matcher.start() > startIndex) {
               result.add(new fun.shpak.util.render.RgbTextMarkup.TextChunk(text.substring(startIndex, matcher.start()), color));
            }

            if (matcher.group(1) == null) {
               color = index;
            } else {
               int red = Integer.parseInt(matcher.group(2));
               int green = Integer.parseInt(matcher.group(3));
               int blue = Integer.parseInt(matcher.group(4));
               int alpha = matcher.group(5) == null ? 255 : Integer.parseInt(matcher.group(5));
               color = fun.shpak.util.render.ArgbColor.rgba(red, green, blue, alpha);
            }

            startIndex = matcher.end();
         }

         if (startIndex < text.length()) {
            result.add(new fun.shpak.util.render.RgbTextMarkup.TextChunk(text.substring(startIndex), color));
         }

         return result;
      } else {
         return result;
      }
   }

public record TextChunk(String text, int color) {
}
}
