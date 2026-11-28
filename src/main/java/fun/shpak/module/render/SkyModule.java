package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.render.ShapeShaderKeys;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class SkyModule extends Module {
   public static final SkyModule INSTANCE = new SkyModule();
   public final BooleanSetting customColorSetting = new BooleanSetting("По погоде сервера", false);
   public final SliderSetting stormStrengthSetting = new SliderSetting("Сила грозы", 1.0F, 0.1F, 1.0F, 0.05F).visible(() -> !this.customColorSetting.get());

   public String lastFailureReason;

   public SkyModule() {
      super("Sky", "Заменяет ванильное небо грозовым", Category.RENDER);
      this.addSettings(this.customColorSetting, this.stormStrengthSetting);
   }

   public float getStormStrength() {
      if (!this.customColorSetting.get()) {
         return this.stormStrengthSetting.getNumberValue().floatValue();
      }

      if (IMinecraft.mc.world == null) {
         return 0.0F;
      }

      float renderTickCounter = IMinecraft.mc.getRenderTickCounter().getTickDelta(true);
      return Math.max(IMinecraft.mc.world.getRainGradient(renderTickCounter), IMinecraft.mc.world.getThunderGradient(renderTickCounter));
   }

   public boolean reportRenderFailure(String inputText) {
      if (!inputText.equals(this.lastFailureReason)) {
         this.lastFailureReason = inputText;
         ChatUtil.sendMessage("Sky: небо не рисуется — " + inputText);
      }

      return false;
   }

   public int getStormColor() {
      return -13420483;
   }

   public boolean renderCustomSky() {
      if (IMinecraft.mc.getWindow() == null) {
         return this.reportRenderFailure("окна нет");
      }

      float stormStrength = this.getStormStrength();
      if (stormStrength <= 0.001F) {
         return this.reportRenderFailure(
            this.customColorSetting.get() ? "сила = 0: включено \"По погоде сервера\", а на сервере ясно" : "сила = 0: ползунок \"Сила грозы\" на нуле"
         );
      }

      ShaderProgram shaderProgram = IMinecraft.mc.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.STORM_SKY_KEY);
      if (shaderProgram == null) {
         return this.reportRenderFailure("шейдер storm_sky не загрузился");
      }

      Matrix4f matrix4f = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).invert();
      Vec3d vec3d = IMinecraft.mc.gameRenderer.getCamera().getPos();
      float fbWidth = IMinecraft.mc.getWindow().getFramebufferWidth();
      float fbHeight = Math.max(1.0F, IMinecraft.mc.getWindow().getFramebufferHeight());
      float timeSeconds = (float)(System.currentTimeMillis() % 1000000L) / 1000.0F;
      GlUniform invViewProj = shaderProgram.getUniform("InvViewProj");
      GlUniform timeIntensity = shaderProgram.getUniform("TimeIntensity");
      GlUniform cameraPosition = shaderProgram.getUniform("CameraPosition");
      if (invViewProj != null) {
         invViewProj.set(matrix4f);
      }

      if (timeIntensity != null) {
         timeIntensity.set(timeSeconds, stormStrength, fbWidth / fbHeight, 0.0F);
      }

      if (cameraPosition != null) {
         cameraPosition.set((float)vec3d.x, (float)vec3d.y, (float)vec3d.z, 0.0F);
      }

      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.depthMask(false);
      RenderSystem.disableDepthTest();
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION);
      bufferBuilder.vertex(-1.0F, -1.0F, 0.0F);
      bufferBuilder.vertex(1.0F, -1.0F, 0.0F);
      bufferBuilder.vertex(1.0F, 1.0F, 0.0F);
      bufferBuilder.vertex(-1.0F, 1.0F, 0.0F);
      RenderSystem.setShader(ShapeShaderKeys.STORM_SKY_KEY);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
      this.lastFailureReason = null;
      return true;
   }
}
