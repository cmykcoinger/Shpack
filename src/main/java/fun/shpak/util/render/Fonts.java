package fun.shpak.util.render;

import fun.shpak.util.render.FontFace;
import java.util.LinkedHashMap;
import java.util.Map;

public class Fonts {
   public static final Map<String, String> stringMap = new LinkedHashMap<>();
   public static final fun.shpak.util.render.FontFace SF_BOLD = loadFont("sf_bold", "sf_bold");
   public static final fun.shpak.util.render.FontFace fontBold = loadFont("sf_medium", "sf_medium");
   public static final fun.shpak.util.render.FontFace fontBold3 = loadFont("rain_medium", "rain_medium");
   public static final fun.shpak.util.render.FontFace fontBold4 = loadFont("rain_icon", "rain_icon");
   public static final fun.shpak.util.render.FontFace fontBold5 = loadFont("rain_icon_2", "rain_icon2");
   public static final fun.shpak.util.render.FontFace fontBold6 = loadFont("shpak_text", "shpaktext");
   public static final fun.shpak.util.render.FontFace fontBold7 = loadFont("shpak_icon", "shpakicon");
   public static final fun.shpak.util.render.FontFace fontBold8 = loadFont("lunaris_icons", "lunaris_icons");
   public static final fun.shpak.util.render.FontFace fontBold9 = loadFont("category", "category");
   public static final fun.shpak.util.render.FontFace fontBold10 = loadFont("icongui", "icongui");
   public static final fun.shpak.util.render.FontFace fontBold11 = loadFont("lunaris_icons_2", "lunaris_icons_2");
   public static final fun.shpak.util.render.FontFace fontBold12 = loadFont("event_icons", "event_icons");
   public static final fun.shpak.util.render.FontFace HUD_ICONS = loadFont("hud_icons", "hud_icons");
   public static final fun.shpak.util.render.FontFace fontBold2 = loadFont("sadnes_icons", "sadnes_icons");
   public static final fun.shpak.util.render.FontFace SADNES_LOGO = loadFont("sadnes_logo", "sadnes_logo");
   public static final fun.shpak.util.render.FontFace fontBold13 = loadFont("logo", "logo");
   public static final fun.shpak.util.render.FontFace fontBold14 = loadFont("shpak_regular", "shpak_sfpro_regular");
   public static final fun.shpak.util.render.FontFace fontBold15 = loadFont("shpak_medium", "shpak_inter_medium");
   public static final fun.shpak.util.render.FontFace fontBold16 = loadFont("shpak_semibold", "shpak_inter_semibold");
   public static final fun.shpak.util.render.FontFace fontBold17 = loadFont("shpak_icons", "shpak_icons");

   public static Map<String, String> getFontFaces() {
      return stringMap;
   }

   public static fun.shpak.util.render.FontFace loadFont(String fontName, String name) {
      stringMap.put(fontName, name);
      return new fun.shpak.util.render.FontFace(fontName);
   }
}
