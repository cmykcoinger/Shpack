package fun.shpak.util.render;

import fun.shpak.util.system.TextFormatParser;
import fun.shpak.render.ShaderRegistry;
import fun.shpak.util.render.GlyphMetrics;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;

public class MSDFFontRenderer {

   public static final int[] LEGACY_COLORS = new int[32];
   public static final String text;

   public static final Map<String, String> stringMap;
   public ByteBuffer glyphBuffer;

   public int glyphCount = 0;
   public FontLoader fontLoader = null;
   public float fontScale = 0.0F;
   public int bufferPosition = 0;
   public static final int LIGHTNING_CODE_POINT;

   static {
      for (int index = 0; index < 16; index++) {
         int computedIndex = (index >> 3 & 1) * 85;
         int firstIndex = (index >> 2 & 1) * 170 + computedIndex;
         int secondIndex = (index >> 1 & 1) * 170 + computedIndex;
         int thirdIndex = (index & 1) * 170 + computedIndex;
         if (index == 6) {
            firstIndex += 85;
         }

         LEGACY_COLORS[index] = 0xFF000000 | firstIndex << 16 | secondIndex << 8 | thirdIndex;
         LEGACY_COLORS[index + 16] = (firstIndex & 16579836) >> 2 << 24 | firstIndex << 16 | secondIndex << 8 | thirdIndex;
      }

      text = new String(new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f', 'k', 'l', 'm', 'n', 'o', 'r'});
      stringMap = new LinkedHashMap<String, String>(2049, 0.75F, true) {
         @Override
         public boolean removeEldestEntry(Entry<String, String> entry) {
            return this.size() > 2048;
         }
      };
      LIGHTNING_CODE_POINT = "⚡".codePointAt(0);
   }

   public void renderTransformedGlyphs(
      FontLoader inputFontLoader, String inputText, float amount, float inputAmount, float firstAmount, int index, float inputFontScale, int inputBufferPosition, float secondAmount, float thirdAmount, float fourthAmount
   ) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         if (inputText != null && !inputText.isEmpty()) {
            inputText = this.normalizeText(inputText);
            inputFontLoader.loadIfNeeded();
            if (inputFontLoader.getGlyphCount() != 0) {
               this.initGlyphBuffer();
               if (this.fontLoader != null && (this.fontLoader != inputFontLoader || this.fontScale != inputFontScale || this.bufferPosition != inputBufferPosition)) {
                  this.flush();
               }

               this.fontLoader = inputFontLoader;
               this.fontScale = inputFontScale;
               this.bufferPosition = inputBufferPosition;
               float fontSize = firstAmount / inputFontLoader.getFontSize();
               float computedAmount = amount;
               float fifthAmount = inputAmount;
               float angleRadians = (float)Math.toRadians(secondAmount);
               int color = index;
               int characterIndex = 0;

               while (characterIndex < inputText.length()) {
                  long value2 = this.readFormattingToken(inputText, characterIndex, index, color);
                  int computedIndex = (int)value2;
                  if (computedIndex != 0) {
                     color = (int)(value2 >> 32);
                     characterIndex += computedIndex;
                  } else {
                     int computedColor = inputText.codePointAt(characterIndex);
                     int firstIndex = Character.charCount(computedColor);
                     if (computedColor == 10) {
                        computedAmount = amount;
                        fifthAmount += inputFontLoader.getLineHeight() * fontSize;
                        characterIndex += firstIndex;
                     } else {
                        fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(computedColor);
                        if (glyph == null) {
                           fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                           if (computedGlyph != null) {
                              computedAmount += computedGlyph.advance * fontSize;
                           } else {
                              computedAmount += firstAmount * 0.5F;
                           }

                           characterIndex += firstIndex;
                        } else {
                           float x = computedAmount + glyph.offsetX * fontSize;
                           float y = fifthAmount + glyph.offsetY * fontSize;
                           float size = glyph.atlasWidth * fontSize;
                           float sixthAmount = glyph.atlasHeight * fontSize;
                           if (glyph.atlasWidth > 0.0F && glyph.atlasHeight > 0.0F) {
                              this.appendGlyph(x, y, size, sixthAmount, glyph.minU, glyph.minV, glyph.maxU, glyph.maxV, color, angleRadians, thirdAmount, fourthAmount, fontSize);
                           }

                           computedAmount += glyph.advance * fontSize;
                           if (this.glyphCount >= 256) {
                              this.flush();
                              this.fontLoader = inputFontLoader;
                           }

                           characterIndex += firstIndex;
                        }
                     }
                  }
               }

               this.flushIfNoContext();
            }
         }
      }
   }

   public void flushIfNoContext() {
      if (!Render2D.hasDrawContext()) {
         this.flush();
      }
   }

   public float computeCachedStringWidth(FontLoader inputFontLoader, String inputText, float amount) {
      if (inputText != null && !inputText.isEmpty()) {
         inputFontLoader.loadIfNeeded();
         inputText = this.normalizeText(inputText);
         Float floatValue = inputFontLoader.stringMap2.get(inputText);
         if (floatValue != null) {
            return floatValue * amount / inputFontLoader.getFontSize();
         }

         float computedAmount = this.computeRawStringWidth(inputFontLoader, inputText);
         inputFontLoader.stringMap2.put(inputText, computedAmount);
         return computedAmount * amount / inputFontLoader.getFontSize();
      } else {
         return 0.0F;
      }
   }

   public int getHalfFramebufferHeight() {
      MinecraftClient instance = MinecraftClient.getInstance();
      return instance != null && instance.getWindow() != null ? (int)Math.ceil(instance.getWindow().getFramebufferHeight() / 2.0) : 540;
   }

   public void renderText(FontLoader loader, String inputText, float x, float y, float size, int color) {
      this.renderGlyphs(loader, inputText, x, y, size, color, 0.0F, 0, 0.0F);
   }

   public int getHalfFramebufferWidth() {
      MinecraftClient instance = MinecraftClient.getInstance();
      return instance != null && instance.getWindow() != null ? (int)Math.ceil(instance.getWindow().getFramebufferWidth() / 2.0) : 960;
   }

   public void flush() {
      if (this.glyphCount != 0 && this.fontLoader != null) {
         int index = this.glyphBuffer.position();
         this.glyphBuffer.position(0);
         this.glyphBuffer.putFloat(this.getHalfFramebufferWidth()).putFloat(this.getHalfFramebufferHeight()).putFloat(2.0F).putFloat(Math.max(0.0F, this.fontScale));
         ShaderRegistry.render(this.glyphBuffer, this.bufferPosition);
         this.glyphBuffer
            .putFloat(this.fontLoader.getAtlasWidth())
            .putFloat(this.fontLoader.getAtlasHeight())
            .putFloat(this.fontLoader.getDistanceRange())
            .putFloat(this.fontLoader.getFontSize());
         this.glyphBuffer.putInt(this.glyphCount).putInt(0).putInt(0).putInt(0);
         this.glyphBuffer.position(0).limit(index);
         ByteBuffer value = Render2D.acquireByteBuffer(index);
         value.put(this.glyphBuffer).flip();
         int instance = MinecraftClient.getInstance().getTextureManager().getTexture(this.fontLoader.getTextureId()).getGlId();
         int computedGlyphCount = this.glyphCount;
         int computedIndex = this.fontScale < 0.0F ? 1 : 0;
         this.glyphBuffer.clear();
         this.glyphCount = 0;
         this.fontLoader = null;
         if (computedIndex != 0) {
            Render2D.enqueueFontRenderEntry(value, instance, computedGlyphCount);
         } else {
            Render2D.addRenderTask(4, () -> ShaderRegistry.uploadBufferData("msdf", "FontData", value, instance, true, computedGlyphCount * 6));
         }
      }
   }

   public void initGlyphBuffer() {
      if (this.glyphBuffer == null) {
         this.glyphBuffer = ShaderRegistry.allocateByteBuffer(16448);
      }
   }

   public void setGlyphBuffer() {
      this.glyphBuffer = null;
      this.glyphCount = 0;
      this.fontLoader = null;
   }

   public void appendGlyph(
      float x,
      float y,
      float size,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      int color,
      float fourthAmount,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount
   ) {
      if (this.glyphCount == 0) {
         this.glyphBuffer.clear();
         this.glyphBuffer.position(64);
      }

      this.glyphBuffer.putFloat(x);
      this.glyphBuffer.putFloat(y);
      this.glyphBuffer.putFloat(size);
      this.glyphBuffer.putFloat(amount);
      this.glyphBuffer.putFloat(inputAmount);
      this.glyphBuffer.putFloat(firstAmount);
      this.glyphBuffer.putFloat(secondAmount);
      this.glyphBuffer.putFloat(thirdAmount);
      float alpha = (color >> 24 & 0xFF) / 255.0F;
      float computedAmount = (color >> 16 & 0xFF) / 255.0F;
      float eighthAmount = (color >> 8 & 0xFF) / 255.0F;
      float ninthAmount = (color & 0xFF) / 255.0F;
      this.glyphBuffer.putFloat(computedAmount);
      this.glyphBuffer.putFloat(eighthAmount);
      this.glyphBuffer.putFloat(ninthAmount);
      this.glyphBuffer.putFloat(alpha);
      this.glyphBuffer.putFloat(fourthAmount);
      this.glyphBuffer.putFloat(fifthAmount);
      this.glyphBuffer.putFloat(sixthAmount);
      this.glyphBuffer.putFloat(seventhAmount);
      this.glyphCount++;
   }

   public String normalizeText(String inputText) {
      String result = stringMap.get(inputText);
      if (result != null) {
         return result;
      }

      StringBuilder builder = null;
      int characterIndex = 0;

      while (characterIndex < inputText.length()) {
         int index = inputText.codePointAt(characterIndex);
         int computedIndex = Character.charCount(index);
         if (index == LIGHTNING_CODE_POINT) {
            if (builder == null) {
               builder = new StringBuilder(inputText.length()).append(inputText, 0, characterIndex);
            }
         } else {
            int firstIndex = normalizeUnicodeChar(index);
            if (firstIndex >= 0) {
               if (builder == null) {
                  builder = new StringBuilder(inputText.length()).append(inputText, 0, characterIndex);
               }

               builder.appendCodePoint(firstIndex);
            } else if (builder != null) {
               builder.appendCodePoint(index);
            }
         }

         characterIndex += computedIndex;
      }

      String computedResult = stripMarkup(builder != null ? builder.toString() : inputText);
      stringMap.put(inputText, computedResult);
      return computedResult;
   }

   public void drawString(FontLoader loader, String inputText, float x, float y, float size, float amount, int color) {
      this.renderScaledGlyphs(loader, inputText, x, y, size, amount, color, 0.0F, 1.0F);
   }

   public long readFormattingToken(String inputText, int characterIndex, int index, int inputIndex) {
      char character = inputText.charAt(characterIndex);
      if (character == '$' && characterIndex + 1 < inputText.length() && inputText.charAt(characterIndex + 1) == '{') {
         if (inputText.regionMatches(true, characterIndex + 2, "reset}", 0, 6)) {
            return (long)index << 32 | 8L;
         }

         boolean color = inputText.regionMatches(true, characterIndex + 2, "rgba(", 0, 5);
         int computedIndex = !color && inputText.regionMatches(true, characterIndex + 2, "rgb(", 0, 4) ? 1 : 0;
         if (computedIndex != 0 || color) {
            int computedCharacterIndex = characterIndex + (color ? 7 : 6);
            long timestamp = parseColorComponent(inputText, computedCharacterIndex);
            if (timestamp >= 0L) {
               int firstIndex = (int)timestamp;
               computedCharacterIndex = (int)(timestamp >>> 32);
               if (computedCharacterIndex < inputText.length() && inputText.charAt(computedCharacterIndex++) == ',') {
                  timestamp = parseColorComponent(inputText, computedCharacterIndex);
                  if (timestamp >= 0L) {
                     int secondIndex = (int)timestamp;
                     computedCharacterIndex = (int)(timestamp >>> 32);
                     if (computedCharacterIndex < inputText.length() && inputText.charAt(computedCharacterIndex++) == ',') {
                        timestamp = parseColorComponent(inputText, computedCharacterIndex);
                        if (timestamp >= 0L) {
                           int thirdIndex = (int)timestamp;
                           computedCharacterIndex = (int)(timestamp >>> 32);
                           int alpha = index >>> 24;
                           if (color && computedCharacterIndex < inputText.length() && inputText.charAt(computedCharacterIndex++) == ',') {
                              timestamp = parseColorComponent(inputText, computedCharacterIndex);
                              if (timestamp < 0L) {
                                 return 0L;
                              }

                              alpha = (int)timestamp;
                              computedCharacterIndex = (int)(timestamp >>> 32);
                           }

                           if (computedCharacterIndex + 1 < inputText.length() && inputText.charAt(computedCharacterIndex) == ')' && inputText.charAt(computedCharacterIndex + 1) == '}') {
                              int fourthIndex = Math.min(alpha, 255) << 24 | Math.min(firstIndex, 255) << 16 | Math.min(secondIndex, 255) << 8 | Math.min(thirdIndex, 255);
                              return (long)fourthIndex << 32 | computedCharacterIndex + 2L - characterIndex;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if ((character == 167 || character == '&') && characterIndex + 1 < inputText.length()) {
         char computedCharacter = inputText.charAt(characterIndex + 1);
         if (computedCharacter == '#' && characterIndex + 7 < inputText.length()) {
            int fifthIndex = parseHexColorCode(inputText, characterIndex + 2);
            if (fifthIndex >= 0) {
               int sixthIndex = 0xFF000000 | fifthIndex;
               return (long)sixthIndex << 32 | 8L;
            }
         }

         int seventhIndex = text.indexOf(Character.toLowerCase(computedCharacter));
         if (seventhIndex >= 0) {
            int eighthIndex = seventhIndex < 16 ? LEGACY_COLORS[seventhIndex] : (seventhIndex == 21 ? index : inputIndex);
            return (long)eighthIndex << 32 | 2L;
         }
      }

      return 0L;
   }

   public float computeRawStringWidth(FontLoader inputFontLoader, String inputText) {
      float amount = Float.POSITIVE_INFINITY;
      float computedAmount = Float.NEGATIVE_INFINITY;
      float firstAmount = 0.0F;
      int characterIndex = 0;

      while (characterIndex < inputText.length()) {
         int value2 = (int)this.readFormattingToken(inputText, characterIndex, 0, 0);
         if (value2 != 0) {
            characterIndex += value2;
         } else {
            int color = inputText.codePointAt(characterIndex);
            characterIndex += Character.charCount(color);
            if (color == 10) {
               firstAmount += inputFontLoader.getLineHeight();
            } else {
               fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(color);
               if (glyph != null && !(glyph.atlasWidth <= 0.0F) && !(glyph.atlasHeight <= 0.0F)) {
                  amount = Math.min(amount, firstAmount + glyph.offsetY);
                  computedAmount = Math.max(computedAmount, firstAmount + glyph.offsetY + glyph.atlasHeight);
               }
            }
         }
      }

      return Float.isFinite(amount) ? (amount + computedAmount) * 0.5F : 0.0F;
   }

   public static String stripMarkup(String result) {
      for (int index = result.indexOf("${"); index >= 0; index = result.indexOf("${", index + 2)) {
         int color = !result.regionMatches(true, index, "${rgb(", 0, 6)
               && !result.regionMatches(true, index, "${rgba(", 0, 7)
               && !result.regionMatches(true, index, "${reset}", 0, 8)
            ? 0
            : 1;
         if (color == 0) {
            return TextFormatParser.replaceNamedFormats(result);
         }
      }

      return result;
   }

   public static int normalizeUnicodeChar(int index) {
      return switch (index) {
         case 491 -> 113;
         case 610 -> 103;
         case 618 -> 105;
         case 628 -> 110;
         case 640 -> 114;
         case 655 -> 121;
         case 665 -> 98;
         case 668 -> 104;
         case 671 -> 108;
         case 1171 -> 102;
         case 7424 -> 97;
         case 7428 -> 99;
         case 7429 -> 100;
         case 7431 -> 101;
         case 7434 -> 106;
         case 7435 -> 107;
         case 7437 -> 109;
         case 7439 -> 111;
         case 7448 -> 112;
         case 7451 -> 116;
         case 7452 -> 117;
         case 7456 -> 118;
         case 7457 -> 119;
         case 7458 -> 122;
         default -> -1;
      };
   }

   public float measureRawGlyphWidth(FontLoader inputFontLoader, String inputText) {
      float amount = 0.0F;
      float computedAmount = 0.0F;
      int characterIndex = 0;

      while (characterIndex < inputText.length()) {
         int value2 = (int)this.readFormattingToken(inputText, characterIndex, 0, 0);
         if (value2 != 0) {
            characterIndex += value2;
         } else {
            int color = inputText.codePointAt(characterIndex);
            int index = Character.charCount(color);
            if (color == 10) {
               computedAmount = Math.max(computedAmount, amount);
               amount = 0.0F;
               characterIndex += index;
            } else {
               fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(color);
               if (glyph != null) {
                  amount += glyph.advance;
               } else {
                  fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                  if (computedGlyph != null) {
                     amount += computedGlyph.advance;
                  } else {
                     amount += inputFontLoader.getFontSize() * 0.5F;
                  }
               }

               characterIndex += index;
            }
         }
      }

      return Math.max(computedAmount, amount);
   }

   public static long parseColorComponent(String inputText, int index) {
      int computedIndex = 0;
      int firstIndex = 0;

      int characterIndex;
      for (characterIndex = index; characterIndex < inputText.length() && firstIndex < 3; firstIndex++) {
         char character = inputText.charAt(characterIndex);
         if (character < '0' || character > '9') {
            break;
         }

         computedIndex = computedIndex * 10 + character - 48;
         characterIndex++;
      }

      return firstIndex != 0 && (characterIndex >= inputText.length() || inputText.charAt(characterIndex) < '0' || inputText.charAt(characterIndex) > '9') ? (long)characterIndex << 32 | computedIndex & 4294967295L : -1L;
   }

   public static int parseHexColorCode(String inputText, int color) {
      int color2 = 0;

      for (int index = 0; index < 6; index++) {
         int color3 = Character.digit(inputText.charAt(color + index), 16);
         if (color3 < 0) {
            return -1;
         }

         color2 = color2 << 4 | color3;
      }

      return color2;
   }

   public void renderGlyphs(FontLoader inputFontLoader, String inputText, float amount, float inputAmount, float x, int index, float inputFontScale, int inputBufferPosition, float firstAmount) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         if (inputText != null && !inputText.isEmpty()) {
            inputText = this.normalizeText(inputText);
            inputFontLoader.loadIfNeeded();
            if (inputFontLoader.getGlyphCount() != 0) {
               this.initGlyphBuffer();
               if (this.fontLoader != null && (this.fontLoader != inputFontLoader || this.fontScale != inputFontScale || this.bufferPosition != inputBufferPosition)) {
                  this.flush();
               }

               this.fontLoader = inputFontLoader;
               this.fontScale = inputFontScale;
               this.bufferPosition = inputBufferPosition;
               float fontSize = x / inputFontLoader.getFontSize();
               float computedAmount = amount;
               float secondAmount = inputAmount;
               float angleRadians = (float)Math.toRadians(firstAmount);
               float thirdAmount = 0.0F;
               float fourthAmount = 0.0F;
               if (firstAmount != 0.0F) {
                  thirdAmount = amount + this.getStringWidth(inputFontLoader, inputText, x) / 2.0F;
                  fourthAmount = inputAmount + this.getSpeed(inputFontLoader, inputText, x) / 2.0F;
               }

               int color = index;
               int characterIndex = 0;

               while (characterIndex < inputText.length()) {
                  long value2 = this.readFormattingToken(inputText, characterIndex, index, color);
                  int computedIndex = (int)value2;
                  if (computedIndex != 0) {
                     color = (int)(value2 >> 32);
                     characterIndex += computedIndex;
                  } else {
                     int computedColor = inputText.codePointAt(characterIndex);
                     int firstIndex = Character.charCount(computedColor);
                     if (computedColor == 10) {
                        computedAmount = amount;
                        secondAmount += inputFontLoader.getLineHeight() * fontSize;
                        characterIndex += firstIndex;
                     } else {
                        fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(computedColor);
                        if (glyph == null) {
                           fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                           if (computedGlyph != null) {
                              computedAmount += computedGlyph.advance * fontSize;
                           } else {
                              computedAmount += x * 0.5F;
                           }

                           characterIndex += firstIndex;
                        } else {
                           float computedX = computedAmount + glyph.offsetX * fontSize;
                           float y = secondAmount + glyph.offsetY * fontSize;
                           float size = glyph.atlasWidth * fontSize;
                           float fifthAmount = glyph.atlasHeight * fontSize;
                           if (glyph.atlasWidth > 0.0F && glyph.atlasHeight > 0.0F) {
                              this.appendGlyph(computedX, y, size, fifthAmount, glyph.minU, glyph.minV, glyph.maxU, glyph.maxV, color, angleRadians, thirdAmount, fourthAmount, fontSize);
                           }

                           computedAmount += glyph.advance * fontSize;
                           if (this.glyphCount >= 256) {
                              this.flush();
                              this.fontLoader = inputFontLoader;
                           }

                           characterIndex += firstIndex;
                        }
                     }
                  }
               }

               this.flushIfNoContext();
            }
         }
      }
   }

   public void renderShadowGlyphs(FontLoader loader, String inputText, float x, float y, float size, int color) {
      this.renderGlyphs(loader, inputText, x, y, size, color, -1.0F, 0, 0.0F);
   }

   public void renderScaledGlyphs(FontLoader inputFontLoader, String inputText, float amount, float inputAmount, float x, float firstAmount, int index, float secondAmount, float thirdAmount) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         if (inputText != null && !inputText.isEmpty()) {
            if (this.getStringWidth(inputFontLoader, inputText, x) <= firstAmount + 0.5F && secondAmount <= 0.001F) {
               this.renderGlyphs(inputFontLoader, inputText, amount, inputAmount, x, index, 0.0F, 0, 0.0F);
            } else {
               int alpha = index >> 24 & 0xFF;
               if (alpha != 0) {
                  int computedIndex = index & 16777215;
                  float computedAmount = Math.min(40.0F, firstAmount * 0.5F);
                  float fourthAmount = firstAmount - computedAmount;
                  inputText = this.normalizeText(inputText);
                  inputFontLoader.loadIfNeeded();
                  if (inputFontLoader.getGlyphCount() != 0) {
                     this.initGlyphBuffer();
                     if (this.fontLoader != null && (this.fontLoader != inputFontLoader || this.fontScale != 0.0F || this.bufferPosition != 0)) {
                        this.flush();
                     }

                     this.fontLoader = inputFontLoader;
                     this.fontScale = 0.0F;
                     this.bufferPosition = 0;
                     float fontSize = x / inputFontLoader.getFontSize();
                     float fifthAmount = 0.0F;
                     int characterIndex = 0;

                     while (characterIndex < inputText.length()) {
                        int value2 = (int)this.readFormattingToken(inputText, characterIndex, 0, 0);
                        if (value2 != 0) {
                           characterIndex += value2;
                        } else {
                           int color = inputText.codePointAt(characterIndex);
                           int firstIndex = Character.charCount(color);
                           fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(color);
                           float sixthAmount;
                           if (glyph != null) {
                              sixthAmount = glyph.advance * fontSize;
                           } else {
                              fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                              sixthAmount = computedGlyph != null ? computedGlyph.advance * fontSize : x * 0.5F;
                           }

                           float seventhAmount = fifthAmount - secondAmount;
                           if (seventhAmount >= firstAmount) {
                              break;
                           }

                           if (seventhAmount + sixthAmount + 10.0F * fontSize > 0.0F) {
                              int secondIndex = alpha;
                              if (thirdAmount > 0.001F && seventhAmount > fourthAmount) {
                                 float eighthAmount = Math.clamp((seventhAmount - fourthAmount) / computedAmount, 0.0F, 1.0F);
                                 secondIndex = (int)(alpha * (1.0F - eighthAmount * thirdAmount));
                              }

                              if (secondIndex > 0 && glyph != null && glyph.atlasWidth > 0.0F && glyph.atlasHeight > 0.0F) {
                                 this.appendGlyph(
                                    amount + seventhAmount + glyph.offsetX * fontSize,
                                    inputAmount + glyph.offsetY * fontSize,
                                    glyph.atlasWidth * fontSize,
                                    glyph.atlasHeight * fontSize,
                                    glyph.minU,
                                    glyph.minV,
                                    glyph.maxU,
                                    glyph.maxV,
                                    secondIndex << 24 | computedIndex,
                                    0.0F,
                                    0.0F,
                                    0.0F,
                                    fontSize
                                 );
                                 if (this.glyphCount >= 256) {
                                    this.flush();
                                    this.fontLoader = inputFontLoader;
                                 }
                              }
                           }

                           fifthAmount += sixthAmount;
                           characterIndex += firstIndex;
                        }
                     }

                     this.flushIfNoContext();
                  }
               }
            }
         }
      }
   }

   public float getStringWidth(FontLoader loader, String inputText, float x) {
      loader.loadIfNeeded();
      float y = x / loader.getFontSize();
      inputText = this.normalizeText(inputText);
      Float cachedWidth = loader.stringMap.get(inputText);
      if (cachedWidth != null) {
         return cachedWidth * y;
      }

      float amount = this.measureRawGlyphWidth(loader, inputText);
      loader.stringMap.put(inputText, amount);
      return amount * y;
   }

   public void renderScrollingText(FontLoader inputFontLoader, String inputText, float amount, float inputAmount, float x, float firstAmount, int index) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         if (inputText != null && !inputText.isEmpty()) {
            if (this.getStringWidth(inputFontLoader, inputText, x) <= firstAmount + 0.5F) {
               this.renderGlyphs(inputFontLoader, inputText, amount, inputAmount, x, index, 0.0F, 0, 0.0F);
            } else {
               int alpha = index >> 24 & 0xFF;
               if (alpha != 0) {
                  int computedIndex = index & 16777215;
                  float computedAmount = 40.0F;
                  inputText = this.normalizeText(inputText);
                  inputFontLoader.loadIfNeeded();
                  if (inputFontLoader.getGlyphCount() != 0) {
                     this.initGlyphBuffer();
                     if (this.fontLoader != null && (this.fontLoader != inputFontLoader || this.fontScale != 0.0F || this.bufferPosition != 0)) {
                        this.flush();
                     }

                     this.fontLoader = inputFontLoader;
                     this.fontScale = 0.0F;
                     this.bufferPosition = 0;
                     float fontSize = x / inputFontLoader.getFontSize();
                     float value = this.getStringWidth(inputFontLoader, inputText, x);
                     float secondAmount = value - firstAmount;
                     float thirdAmount = 0.0F;
                     float fourthAmount = 0.0F;
                     int characterIndex = 0;

                     while (characterIndex < inputText.length()) {
                        int value2 = (int)this.readFormattingToken(inputText, characterIndex, 0, 0);
                        if (value2 != 0) {
                           characterIndex += value2;
                        } else {
                           int color = inputText.codePointAt(characterIndex);
                           int firstIndex = Character.charCount(color);
                           fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(color);
                           float fifthAmount;
                           if (glyph != null) {
                              fifthAmount = glyph.advance * fontSize;
                           } else {
                              fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                              fifthAmount = computedGlyph != null ? computedGlyph.advance * fontSize : x * 0.5F;
                           }

                           if (thirdAmount < secondAmount) {
                              thirdAmount += fifthAmount;
                              characterIndex += firstIndex;
                           } else {
                              if (fourthAmount + fifthAmount > firstAmount) {
                                 break;
                              }

                              int secondIndex = alpha;
                              if (fourthAmount < computedAmount) {
                                 secondIndex = (int)(alpha * (fourthAmount / computedAmount));
                              }

                              if (secondIndex > 0 && glyph != null && glyph.atlasWidth > 0.0F && glyph.atlasHeight > 0.0F) {
                                 this.appendGlyph(
                                    amount + fourthAmount + glyph.offsetX * fontSize,
                                    inputAmount + glyph.offsetY * fontSize,
                                    glyph.atlasWidth * fontSize,
                                    glyph.atlasHeight * fontSize,
                                    glyph.minU,
                                    glyph.minV,
                                    glyph.maxU,
                                    glyph.maxV,
                                    secondIndex << 24 | computedIndex,
                                    0.0F,
                                    0.0F,
                                    0.0F,
                                    fontSize
                                 );
                                 if (this.glyphCount >= 256) {
                                    this.flush();
                                    this.fontLoader = inputFontLoader;
                                 }
                              }

                              fourthAmount += fifthAmount;
                              characterIndex += firstIndex;
                           }
                        }
                     }

                     this.flushIfNoContext();
                  }
               }
            }
         }
      }
   }

   public float getSpeed(FontLoader inputFontLoader, String inputText, float amount) {
      inputFontLoader.loadIfNeeded();
      float fontSize = amount / inputFontLoader.getFontSize();
      int index = 1;

      for (int characterIndex = 0; characterIndex < inputText.length(); characterIndex++) {
         if (inputText.charAt(characterIndex) == '\n') {
            index++;
         }
      }

      return index * inputFontLoader.getLineHeight() * fontSize;
   }

   public void renderRightAlignedFadedText(FontLoader inputFontLoader, String inputText, float amount, float inputAmount, float x, float firstAmount, int index) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         if (inputText != null && !inputText.isEmpty()) {
            float value = this.getStringWidth(inputFontLoader, inputText, x);
            float computedAmount = amount - value;
            if (computedAmount >= firstAmount) {
               this.renderGlyphs(inputFontLoader, inputText, computedAmount, inputAmount, x, index, 0.0F, 0, 0.0F);
            } else {
               int alpha = index >> 24 & 0xFF;
               if (alpha != 0) {
                  int computedIndex = index & 16777215;
                  float secondAmount = Math.min(32.0F, value * 0.45F);
                  if (secondAmount < 1.0F) {
                     secondAmount = 1.0F;
                  }

                  inputText = this.normalizeText(inputText);
                  inputFontLoader.loadIfNeeded();
                  if (inputFontLoader.getGlyphCount() != 0) {
                     this.initGlyphBuffer();
                     if (this.fontLoader != null && (this.fontLoader != inputFontLoader || this.fontScale != 0.0F || this.bufferPosition != 0)) {
                        this.flush();
                     }

                     this.fontLoader = inputFontLoader;
                     this.fontScale = 0.0F;
                     this.bufferPosition = 0;
                     float fontSize = x / inputFontLoader.getFontSize();
                     float thirdAmount = 0.0F;
                     int characterIndex = 0;

                     while (characterIndex < inputText.length()) {
                        int value2 = (int)this.readFormattingToken(inputText, characterIndex, 0, 0);
                        if (value2 != 0) {
                           characterIndex += value2;
                        } else {
                           int color = inputText.codePointAt(characterIndex);
                           int firstIndex = Character.charCount(color);
                           fun.shpak.util.render.GlyphMetrics glyph = inputFontLoader.getGlyph(color);
                           float fourthAmount;
                           if (glyph != null) {
                              fourthAmount = glyph.advance * fontSize;
                           } else {
                              fun.shpak.util.render.GlyphMetrics computedGlyph = inputFontLoader.getGlyph(63);
                              fourthAmount = computedGlyph != null ? computedGlyph.advance * fontSize : x * 0.5F;
                           }

                           float fifthAmount = computedAmount + thirdAmount;
                           float sixthAmount = fifthAmount + fourthAmount;
                           int secondIndex = alpha;
                           if (sixthAmount <= firstAmount) {
                              secondIndex = 0;
                           } else if (fifthAmount < firstAmount + secondAmount) {
                              float seventhAmount = (sixthAmount - firstAmount) / secondAmount;
                              if (seventhAmount < 0.0F) {
                                 seventhAmount = 0.0F;
                              }

                              if (seventhAmount > 1.0F) {
                                 seventhAmount = 1.0F;
                              }

                              secondIndex = (int)(alpha * seventhAmount);
                           }

                           if (secondIndex > 0 && glyph != null && glyph.atlasWidth > 0.0F && glyph.atlasHeight > 0.0F) {
                              this.appendGlyph(
                                 fifthAmount + glyph.offsetX * fontSize,
                                 inputAmount + glyph.offsetY * fontSize,
                                 glyph.atlasWidth * fontSize,
                                 glyph.atlasHeight * fontSize,
                                 glyph.minU,
                                 glyph.minV,
                                 glyph.maxU,
                                 glyph.maxV,
                                 secondIndex << 24 | computedIndex,
                                 0.0F,
                                 0.0F,
                                 0.0F,
                                 fontSize
                              );
                              if (this.glyphCount >= 256) {
                                 this.flush();
                                 this.fontLoader = inputFontLoader;
                              }
                           }

                           thirdAmount += fourthAmount;
                           characterIndex += firstIndex;
                        }
                     }

                     this.flushIfNoContext();
                  }
               }
            }
         }
      }
   }
}
