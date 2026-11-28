package fun.shpak.config;
import fun.shpak.util.system.*;

public final class ConfigFileNames {

   public static String resolvePath(String text) {
      if (text != null && !text.isBlank()) {
         String computedText = text.replaceAll("[^A-Za-z0-9_\\-]", "_");
         return computedText.isBlank() ? "default" : computedText;
      } else {
         return "default";
      }
   }

   public static String stripExtension(String text) {
      int count = text.lastIndexOf(46);
      return count <= 0 ? text : text.substring(0, count);
   }
}
