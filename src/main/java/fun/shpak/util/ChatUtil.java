package fun.shpak.util;

import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.ClientLogger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

public final class ChatUtil {

   public ChatUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static void sendMessage(Text text) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.player == null) {
         ClientLogger.logWarn(text.getString());
      } else {
         instance.player.sendMessage(createClientPrefix().append(text), false);
      }
   }

   public static Style getDefaultMessageStyle() {
      return Style.EMPTY.withBold(false).withColor(TextColor.fromRgb(-3618616));
   }

   public static MutableText createClientPrefix() {
      MutableText mutableText = Text.literal("");

      for (int characterIndex = 0; characterIndex < "cracked by t.me/readysrs".length(); characterIndex++) {
         int count = TextRenderHelper.getColor(
            TextRenderHelper.getInterpolatedColor(0), TextRenderHelper.getInterpolatedColor(90), (float)characterIndex / "cracked by t.me/readysrs".length()
         );
         mutableText.append(Text.literal(String.valueOf("cracked by t.me/readysrs".charAt(characterIndex))).setStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(count))));
      }

      return mutableText.append(Text.literal(" » ").setStyle(getDefaultMessageStyle()));
   }

   public static void sendMessage(Object object) {
      sendMessage(Text.literal(String.valueOf(object)).setStyle(getDefaultMessageStyle()));
   }
}
