package fun.shpak.util.render;
import fun.shpak.util.system.*;

public class GlyphMetrics {
   public final int codePoint;
   public final float atlasX;
   public final float atlasY;
   public final float atlasWidth;
   public final float atlasHeight;
   public final float offsetX;
   public final float offsetY;
   public final float advance;
   public final float minU;
   public final float minV;
   public final float maxU;
   public final float maxV;

   public GlyphMetrics(int codePoint, float atlasX, float atlasY, float atlasWidth, float atlasHeight, float offsetX, float offsetY, float advance, float textureWidth, float textureHeight) {
      this.codePoint = codePoint;
      this.atlasX = atlasX;
      this.atlasY = atlasY;
      this.atlasWidth = atlasWidth;
      this.atlasHeight = atlasHeight;
      this.offsetX = offsetX;
      this.offsetY = offsetY;
      this.advance = advance;
      this.minU = atlasX / textureWidth;
      this.minV = atlasY / textureHeight;
      this.maxU = (atlasX + atlasWidth) / textureWidth;
      this.maxV = (atlasY + atlasHeight) / textureHeight;
   }
}
