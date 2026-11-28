package fun.shpak.util.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FontManager {
   public static final Logger LOGGER = LoggerFactory.getLogger("Lunaris/FontRenderer");
   public final MSDFFontRenderer msdfRenderer;
   public final Map<String, FontLoader> fontLoaders;
   public boolean fontsLoaded = false;

   public FontManager() {
      this.msdfRenderer = new MSDFFontRenderer();
      this.fontLoaders = new HashMap<>();
      this.registerFonts(Fonts.getFontFaces());
   }

   public void drawString(String fontName, String text, float x, float y, float fontSize, int color) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         this.msdfRenderer.renderGlyphs(fontLoader, text, x, y, fontSize, color, 0.0F, 0, 0.0F);
      }
   }

   public void drawCenteredString(String fontName, String text, float x, float y, float fontSize, int color) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         float value = this.msdfRenderer.getStringWidth(fontLoader, text, fontSize);
         this.msdfRenderer.renderGlyphs(fontLoader, text, x - value / 2.0F, y, fontSize, color, 0.0F, 0, 0.0F);
      }
   }

   public void drawStringWithOutline(String fontName, String text, float x, float y, float fontSize, int color, float outlineWidth, int outlineColor) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      outlineWidth = Render2D.scale(outlineWidth);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         this.msdfRenderer.renderGlyphs(fontLoader, text, x, y, fontSize, color, outlineWidth, outlineColor, 0.0F);
      }
   }

   public void drawStringWithShadow(String fontName, String text, float x, float y, float fontSize, int color) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         this.msdfRenderer.renderShadowGlyphs(fontLoader, text, x, y, fontSize, color);
      }
   }

   public void drawRightAlignedFadedText(String fontName, String text, float x, float y, float fontSize, float clipLimit, int color) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      clipLimit = Render2D.scaleX(clipLimit);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         this.msdfRenderer.renderRightAlignedFadedText(fontLoader, text, x, y, fontSize, clipLimit, color);
      }
   }

   public void drawTransformedText(String text, String inputText, float amount, float inputAmount, float firstAmount, float secondAmount, int index, float thirdAmount, float fourthAmount) {
      amount = Render2D.scaleX(amount);
      inputAmount = Render2D.scaleY(inputAmount);
      firstAmount = Render2D.scale(firstAmount);
      secondAmount = Render2D.scale(secondAmount);
      thirdAmount = Render2D.scale(thirdAmount);
      FontLoader fontLoader = this.fontLoaders.get(text);
      if (fontLoader != null) {
         this.msdfRenderer.renderScaledGlyphs(fontLoader, inputText, amount, inputAmount, firstAmount, secondAmount, index, thirdAmount, fourthAmount);
      }
   }

   public float getCachedStringWidth(String fontName, String text, float fontSize) {
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      return fontLoader == null ? 0.0F : this.msdfRenderer.computeCachedStringWidth(fontLoader, text, fontSize);
   }

   public float getLineHeight(String fontName, float fontSize) {
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      return fontLoader == null ? fontSize : fontLoader.getLineHeight() / fontLoader.getFontSize() * fontSize;
   }

   public void drawStringCentered(String text, String name, float x, float y, float size, float amount, int color) {
      this.drawTransformedText(text, name, x, y, size, amount, color, 0.0F, 1.0F);
   }

   public void drawScrollingText(String fontName, String text, float x, float y, float fontSize, float clipLimit, int color) {
      x = Render2D.scaleX(x);
      y = Render2D.scaleY(y);
      fontSize = Render2D.scale(fontSize);
      clipLimit = Render2D.scale(clipLimit);
      FontLoader fontLoader = this.fontLoaders.get(fontName);
      if (fontLoader != null) {
         this.msdfRenderer.renderScrollingText(fontLoader, text, x, y, fontSize, clipLimit, color);
      }
   }

   public float getStringWidth(String fontName, String text, float fontSize) {
      FontLoader loader = this.fontLoaders.get(fontName);
      return loader == null ? 0.0F : this.msdfRenderer.getStringWidth(loader, text, fontSize);
   }

   public void drawStringRotated(String text, String inputText, float amount, float inputAmount, float firstAmount, int index, float secondAmount, float thirdAmount, float fourthAmount) {
      amount = Render2D.scaleX(amount);
      inputAmount = Render2D.scaleY(inputAmount);
      firstAmount = Render2D.scale(firstAmount);
      thirdAmount = Render2D.scaleX(thirdAmount);
      fourthAmount = Render2D.scaleY(fourthAmount);
      FontLoader fontLoader = this.fontLoaders.get(text);
      if (fontLoader != null) {
         this.msdfRenderer.renderTransformedGlyphs(fontLoader, inputText, amount, inputAmount, firstAmount, index, 0.0F, 0, secondAmount, thirdAmount, fourthAmount);
      }
   }

   public void destroy() {
      this.msdfRenderer.setGlyphBuffer();
      this.fontLoaders.clear();
      this.fontsLoaded = false;
   }

   public void flush() {
      this.msdfRenderer.flush();
   }

   public void registerFonts(Map<String, String> entries) {
      for (Entry entry : entries.entrySet()) {
         this.registerFont((String)entry.getKey(), (String)entry.getValue());
      }
   }

   public void registerFont(String text, String name) {
      Identifier identifier = Identifier.of("shpak", "fonts/" + name + ".json");
      Identifier identifier3 = Identifier.of("shpak", "fonts/" + name + ".png");
      FontLoader fontLoader = new FontLoader(identifier, identifier3);
      this.fontLoaders.put(text, fontLoader);
      LOGGER.info("Registered font: {} -> {}", text, name);
   }

   public void initFonts() {
      if (!this.fontsLoaded) {
         LOGGER.info("Initializing {} fonts...", this.fontLoaders.size());
         long currentTimeMillis = System.currentTimeMillis();

         for (Entry entry : this.fontLoaders.entrySet()) {
            ((FontLoader)entry.getValue()).ensureLoaded();
         }

         this.fontsLoaded = true;
         LOGGER.info("All fonts initialized in {}ms", System.currentTimeMillis() - currentTimeMillis);
      }
   }

   public void drawStringWithBlur(String text, String inputText, float amount, float inputAmount, float firstAmount, int index, float secondAmount) {
      amount = Render2D.scaleX(amount);
      inputAmount = Render2D.scaleY(inputAmount);
      firstAmount = Render2D.scale(firstAmount);
      FontLoader fontLoader = this.fontLoaders.get(text);
      if (fontLoader != null) {
         this.msdfRenderer.renderGlyphs(fontLoader, inputText, amount, inputAmount, firstAmount, index, 0.0F, 0, secondAmount);
      }
   }

   public FontLoader getFontLoader(String text) {
      return this.fontLoaders.get(text);
   }

   public void drawStringWithOutlineAndBlur(String text, String inputText, float amount, float inputAmount, float firstAmount, int index, float fontScale, int bufferPosition, float secondAmount) {
      amount = Render2D.scaleX(amount);
      inputAmount = Render2D.scaleY(inputAmount);
      firstAmount = Render2D.scale(firstAmount);
      fontScale = Render2D.scale(fontScale);
      FontLoader fontLoader = this.fontLoaders.get(text);
      if (fontLoader != null) {
         this.msdfRenderer.renderGlyphs(fontLoader, inputText, amount, inputAmount, firstAmount, index, fontScale, bufferPosition, secondAmount);
      }
   }

   public boolean isFontsLoaded() {
      return this.fontsLoaded;
   }

   public void drawCenteredStringRotated(String text, String inputText, float amount, float inputAmount, float x, int index, float firstAmount) {
      amount = Render2D.scaleX(amount);
      inputAmount = Render2D.scaleY(inputAmount);
      x = Render2D.scale(x);
      FontLoader fontLoader = this.fontLoaders.get(text);
      if (fontLoader != null) {
         float value = this.msdfRenderer.getStringWidth(fontLoader, inputText, x);
         float speed = this.msdfRenderer.getSpeed(fontLoader, inputText, x);
         float computedAmount = amount;
         float secondAmount = inputAmount + speed / 2.0F;
         this.msdfRenderer.renderTransformedGlyphs(fontLoader, inputText, amount - value / 2.0F, inputAmount, x, index, 0.0F, 0, firstAmount, computedAmount, secondAmount);
      }
   }
}
