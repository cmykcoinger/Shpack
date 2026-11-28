package fun.shpak.util.render;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.ClientResourceIdentifier;
import lombok.Generated;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

public final class ShapeShaderKeys implements IMinecraft {
   public static final ShaderProgramKey ROUNDED_RECT_KEY = createKey("rect", "rounded_rect", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey ROUNDED_RECT_OUTLINE_KEY = createKey("rect", "rounded_rect_outline", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey ROUNDED_RECT_OUTLINE_WEDGE_KEY = createKey("rect", "rounded_rect_outline_wedge", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey RING_ARC_KEY = createKey("ring_arc", "ring_arc", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey TEXTURE_RECT_KEY = createKey("texture", "texture_rect", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey LIQUID_KEY = createKey("liquidglass", "liquid", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey KAWASE_DOWN_KEY = createKey("kawase_down", "kawase_down", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey KAWASE_UP_KEY = createKey("kawase_up", "kawase_up", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GRADIENT_RECT_KEY = createKey("gradient_rect", "gradient", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HUE_RECT_KEY = createKey("hue", "hue_rect", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey MATTE_RECT_KEY = createKey("matte", "matte_rect", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey SHADOW_RECT_KEY = createKey("shadow_rect", "shadow", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey SHADOW_KEY = createKey("shadow6", "shadow", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey STORM_SKY_KEY = createKey("sky", "storm_sky", VertexFormats.POSITION);
   public static final ShaderProgramKey FACE_KEY = createKey("face", "face", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey PLAYER_GLOW_KEY = createKey("player_glow", "player_glow", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GRADIENT_KEY = createKey("gradient6", "gradient", VertexFormats.POSITION_COLOR);
   public static final ShaderProgramKey CHAMS_FILL_KEY = createKey("chams", "chams_fill", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey TARGET_SCAN_SURFACE_KEY = createKey("target_scan", "target_scan_surface", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_MASK_DIFF_KEY = createKey("hands", "hands_mask_diff", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_OVERLAY_KEY = createKey("hands", "hands_overlay", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_GLOW_KEY = createKey("hands", "hands_glow", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_KAWASE_DOWN_KEY = createKey("hands", "hands_kawase_down", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_KAWASE_UP_KEY = createKey("hands", "hands_kawase_up", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HANDS_OUTLINE_KEY = createKey("hands", "hands_outline", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_MASK_DIFF_KEY = createKey("glasshands", "glass_mask_diff", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_KAWASE_DOWN_KEY = createKey("glasshands", "glass_kawase_down", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_KAWASE_UP_KEY = createKey("glasshands", "glass_kawase_up", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_COMPOSITE_KEY = createKey("glasshands", "glass_composite", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_TINT_KEY = createKey("glasshands", "glass_tint", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_OUTLINE_DOWN_KEY = createKey("glasshands", "glass_outline_down", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_OUTLINE_UP_KEY = createKey("glasshands", "glass_outline_up", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_OUTLINE_COMBINE_KEY = createKey("glasshands", "glass_outline_combine", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_BURN_GLOW_KEY = createKey("glasshands", "glass_burn_glow", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_BURN_TRAIL_KEY = createKey("glasshands", "glass_burn_trail", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey GLASS_BURN_COMPOSITE_KEY = createKey("glasshands", "glass_burn_composite", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey PLAYER_OUTLINE_BLUR_KEY = createKey("player_outline", "player_outline_blur", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey PLAYER_OUTLINE_KEY = createKey("player_outline", "player_outline", VertexFormats.POSITION_TEXTURE_COLOR);
   public static final ShaderProgramKey HITBOX_MASK_KEY = createKey("player_outline", "hitbox_mask", VertexFormats.POSITION);
   public static final ShaderProgramKey LIGHTNING_KEY = createKey("targetesp", "lightning", VertexFormats.LINES);
   public static final ShaderProgramKey VOLUMETRIC_FOG_KEY = createKey("fog", "volumetric_fog", VertexFormats.POSITION);

   public static ShaderProgramKey createKey(String text, String name, VertexFormat vertexFormat) {
      return new ShaderProgramKey(ClientResourceIdentifier.getIdentifier("core/" + text + "/" + name), vertexFormat, Defines.EMPTY);
   }

   @Generated
   public ShapeShaderKeys() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
