package fun.shpak.util.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.shpak.util.render.GlyphMetrics;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FontLoader {
   public static final Logger LOGGER = LoggerFactory.getLogger("Lunaris/Font");
   public final Identifier fontIdentifier;
   public final Identifier id;
   public final Int2ObjectMap<fun.shpak.util.render.GlyphMetrics> cacheMap;
   public float atlasWidth = 512.0F;
   public float atlasHeight = 512.0F;
   public float fontSize = 32.0F;
   public float lineHeight = 40.0F;
   public float distanceRange = 4.0F;
   public boolean yOriginBottom = false;
   public final AtomicBoolean loaded = new AtomicBoolean(false);
   public final Map<String, Float> stringMap = new LinkedHashMap<String, Float>(512, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, Float> entry) {
         return this.size() > 2048;
      }
   };
   public final Map<String, Float> stringMap2 = new LinkedHashMap<String, Float>(512, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, Float> entry) {
         return this.size() > 2048;
      }
   };

   public FontLoader(Identifier identifier, Identifier identifier3) {
      this.fontIdentifier = identifier;
      this.id = identifier3;
      this.cacheMap = new Int2ObjectOpenHashMap();
   }

   public float getLineHeight() {
      return this.lineHeight;
   }

   public float getFontSize() {
      return this.fontSize;
   }

   public int getGlyphCount() {
      return this.cacheMap.size();
   }

   public fun.shpak.util.render.GlyphMetrics getGlyph(int color) {
      return (fun.shpak.util.render.GlyphMetrics)this.cacheMap.get(color);
   }

   public void loadIfNeeded() {
      if (!this.loaded.get()) {
         synchronized (this) {
            if (!this.loaded.get()) {
               this.load();
            }
         }
      }
   }

   public float getDistanceRange() {
      return this.distanceRange;
   }

   public Identifier getTextureId() {
      return this.id;
   }

   public float getAtlasWidth() {
      return this.atlasWidth;
   }

   public float getAtlasHeight() {
      return this.atlasHeight;
   }

   public float getFloat(JsonObject jsonObject, String text, float x) {
      return jsonObject.has(text) ? jsonObject.get(text).getAsFloat() : x;
   }

   public void load() {
      try {
         Optional instance = MinecraftClient.getInstance().getResourceManager().getResource(this.fontIdentifier);
         if (instance.isEmpty()) {
            LOGGER.warn("Font JSON not found: {}", this.fontIdentifier);
            this.loaded.set(true);
            return;
         }

         try (
            InputStream inputStream = ((Resource)instance.get()).getInputStream();
            InputStreamReader inputStreamReader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
         ) {
            JsonObject jsonObject = JsonParser.parseReader(inputStreamReader).getAsJsonObject();
            this.loadFontJson(jsonObject);
            this.loaded.set(true);
            LOGGER.info("Loaded font: {} with {} glyphs", this.fontIdentifier, this.cacheMap.size());
         }
      } catch (Exception exception) {
         LOGGER.error("Failed to load font: {}", this.fontIdentifier, exception);
         this.loaded.set(true);
      }
   }

   public boolean isFontLoaded() {
      return this.loaded.get();
   }

   public void loadGlyph(JsonObject glyphJson, float emSize, float ascender) {
      int count = -1;
      if (glyphJson.has("unicode")) {
         count = glyphJson.get("unicode").getAsInt();
      } else if (glyphJson.has("char")) {
         String asString = glyphJson.get("char").getAsString();
         if (!asString.isEmpty()) {
            count = asString.codePointAt(0);
         }
      } else if (glyphJson.has("id")) {
         count = glyphJson.get("id").getAsInt();
      }

      if (count >= 0) {
         float ascent = this.getFloat(glyphJson, "advance", 0.0F) * this.fontSize;
         if (ascent == 0.0F) {
            ascent = this.getFloat(glyphJson, "xadvance", 0.0F);
         }

         float atlasX = 0.0F;
         float atlasY = 0.0F;
         float height = 0.0F;
         float descent = 0.0F;
         float charAdvance = 0.0F;
         float lineHeight = 0.0F;
         if (glyphJson.has("atlasBounds")) {
            JsonObject asJsonObject = glyphJson.getAsJsonObject("atlasBounds");
            float floatValue = this.getFloat(asJsonObject, "left", 0.0F);
            float computedFloatValue = this.getFloat(asJsonObject, "bottom", 0.0F);
            float firstFloatValue = this.getFloat(asJsonObject, "right", 0.0F);
            float secondFloatValue = this.getFloat(asJsonObject, "top", 0.0F);
            atlasX = floatValue;
            height = firstFloatValue - floatValue;
            descent = secondFloatValue - computedFloatValue;
            if (this.yOriginBottom) {
               atlasY = this.atlasHeight - secondFloatValue;
            } else {
               atlasY = computedFloatValue;
            }
         } else if (glyphJson.has("x") && glyphJson.has("y") && glyphJson.has("width") && glyphJson.has("height")) {
            atlasX = this.getFloat(glyphJson, "x", 0.0F);
            atlasY = this.getFloat(glyphJson, "y", 0.0F);
            height = this.getFloat(glyphJson, "width", 0.0F);
            descent = this.getFloat(glyphJson, "height", 0.0F);
         }

         if (glyphJson.has("planeBounds")) {
            JsonObject computedAsJsonObject = glyphJson.getAsJsonObject("planeBounds");
            float thirdFloatValue = this.getFloat(computedAsJsonObject, "left", 0.0F);
            float fourthFloatValue = this.getFloat(computedAsJsonObject, "bottom", 0.0F);
            float fifthFloatValue = this.getFloat(computedAsJsonObject, "right", 0.0F);
            float sixthFloatValue = this.getFloat(computedAsJsonObject, "top", 0.0F);
            charAdvance = thirdFloatValue * this.fontSize;
            lineHeight = (ascender - sixthFloatValue) * this.fontSize;
         } else if (glyphJson.has("xoffset") && glyphJson.has("yoffset")) {
            charAdvance = this.getFloat(glyphJson, "xoffset", 0.0F);
            lineHeight = this.getFloat(glyphJson, "yoffset", 0.0F);
         }

         this.cacheMap.put(count, new fun.shpak.util.render.GlyphMetrics(count, atlasX, atlasY, height, descent, charAdvance, lineHeight, ascent, this.atlasWidth, this.atlasHeight));
      }
   }

   public void loadFontJson(JsonObject json) {
      float amount = 1.0F;
      float computedAmount = 0.95F;
      if (json.has("atlas")) {
         JsonObject asJsonObject = json.getAsJsonObject("atlas");
         this.atlasWidth = this.getFloat(asJsonObject, "width", 512.0F);
         this.atlasHeight = this.getFloat(asJsonObject, "height", 512.0F);
         this.fontSize = this.getFloat(asJsonObject, "size", 32.0F);
         this.distanceRange = this.getFloat(asJsonObject, "distanceRange", 4.0F);
         if (asJsonObject.has("yOrigin")) {
            String asString = asJsonObject.get("yOrigin").getAsString();
            this.yOriginBottom = asString.equalsIgnoreCase("bottom");
         }

         LOGGER.info(
            "Atlas: {}x{}, size={}, distanceRange={}, yOrigin={}",
            new Object[]{this.atlasWidth, this.atlasHeight, this.fontSize, this.distanceRange, this.yOriginBottom ? "bottom" : "top"}
         );
      }

      if (json.has("metrics")) {
         JsonObject computedAsJsonObject = json.getAsJsonObject("metrics");
         amount = this.getFloat(computedAsJsonObject, "emSize", 1.0F);
         float floatValue = this.getFloat(computedAsJsonObject, "lineHeight", 1.2F);
         this.lineHeight = floatValue * this.fontSize;
         computedAmount = this.getFloat(computedAsJsonObject, "ascender", 0.95F);
      }

      if (json.has("glyphs")) {
         for (JsonElement element : json.getAsJsonArray("glyphs")) {
            JsonObject firstAsJsonObject = element.getAsJsonObject();
            this.loadGlyph(firstAsJsonObject, amount, computedAmount);
         }
      }
   }

   public boolean hasGlyph(int color) {
      return this.cacheMap.containsKey(color);
   }

   public void ensureLoaded() {
      if (!this.loaded.get()) {
         synchronized (this) {
            if (!this.loaded.get()) {
               this.load();
            }
         }
      }
   }
}
