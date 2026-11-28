package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.render.AtmosphereParticleStyle;
import fun.shpak.render.AtmosphereRenderer;
import fun.shpak.render.AtmosphereRenderContext;
import fun.shpak.render.AtmosphereSettings;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.ThemeWaveColorCache;
import fun.shpak.util.system.SodiumFogCompatUtil;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4f;

public class CustomWorldModule extends Module {
   public static final CustomWorldModule INSTANCE = new CustomWorldModule();
   public final fun.shpak.setting.MultiToggleSetting worldSetting = new fun.shpak.setting.MultiToggleSetting("Настройки мира", new BooleanSetting("Время", true), new BooleanSetting("Фог", true));
   public final fun.shpak.setting.SingleModeSetting timeOfDayMode = new fun.shpak.setting.SingleModeSetting("Время суток", "Утро", "Утро", "Вечер", "Ночь", "Рассвет", "Своё")
      .visible(() -> this.worldSetting.get("Время"));
   public final SliderSetting worldTimeSlider = new SliderSetting("Время", 12.0F, 0.0F, 24.0F, 1.0F)
      .visible(() -> this.worldSetting.get("Время") && this.timeOfDayMode.is("Своё"));
   public final SliderSetting fogDistanceSlider = new SliderSetting("Дальность тумана", 100.0F, 20.0F, 200.0F, 1.0F)
      .visible(() -> this.worldSetting.get("Фог") && !this.isVisible());
   public final SliderSetting fogDensitySlider = new SliderSetting("Плотность тумана", 60.0F, 0.0F, 100.0F, 1.0F)
      .visible(() -> this.worldSetting.get("Фог") && !this.isVisible());
   public final SliderSetting fogAlphaSlider = new SliderSetting("Прозрачность тумана", 0.0F, 0.0F, 100.0F, 1.0F)
      .visible(() -> this.worldSetting.get("Фог") && !this.isVisible());
   public final fun.shpak.setting.SingleModeSetting fogColorMode = new fun.shpak.setting.SingleModeSetting("Цвет тумана", "Как небо", "Как небо", "Тема")
      .visible(() -> this.worldSetting.get("Фог") && !this.isVisible());
   public final fun.shpak.setting.SingleModeSetting skyColorSetting = new fun.shpak.setting.SingleModeSetting("Атмосфера мира", "Выкл", "Выкл", "Снежок", "Рассвет");
   public final SliderSetting bloomSlider = new SliderSetting("Частицы", 50.0F, 0.0F, 100.0F, 1.0F).visible(this::isCustomSkyColor);
   public final SliderSetting shadowSlider = new SliderSetting("Скорость", 100.0F, 10.0F, 300.0F, 5.0F).visible(this::isCustomSkyColor);
   public final SliderSetting exposureSlider = new SliderSetting("Дымка", 50.0F, 0.0F, 100.0F, 1.0F).visible(this::isCustomSkyColor);
   public final SliderSetting contrastSlider = new SliderSetting("Тонировка", 70.0F, 0.0F, 100.0F, 1.0F).visible(this::isCustomSkyColor);
   public final SliderSetting saturationSlider = new SliderSetting("Виньетка", 40.0F, 0.0F, 100.0F, 1.0F).visible(this::isCustomSkyColor);
   public final SliderSetting gammaSlider = new SliderSetting("Плотность", 0.35F, 0.05F, 0.8F, 0.01F).visible(this::isRainbowSkyColor);
   public final SliderSetting cloudsSlider = new SliderSetting("Высота рассеивания", 76.0F, 60.0F, 120.0F, 1.0F).visible(this::isRainbowSkyColor);
   public final SliderSetting starsSlider = new SliderSetting("Лучи света", 75.0F, 0.0F, 100.0F, 1.0F).visible(this::isRainbowSkyColor);
   public final SliderSetting vignetteSlider = new SliderSetting("Мягкость", 60.0F, 0.0F, 100.0F, 1.0F).visible(this::isRainbowSkyColor);
   public final fun.shpak.setting.ColorSetting worldKeybind = new fun.shpak.setting.ColorSetting("Цвет зари", -21126).visible(this::isRainbowSkyColor);
   public final AtmosphereRenderer rendernz = new AtmosphereRenderer();
   public final fun.shpak.render.AtmosphereSettings themeParams = new fun.shpak.render.AtmosphereSettings();
   public final fun.shpak.render.AtmosphereRenderContext renderContext = new fun.shpak.render.AtmosphereRenderContext();
   public long worldTimer;

   public CustomWorldModule() {
      super("CustomWorld", "Настройки мира", Category.RENDER);
      this.addSettings(
         this.worldSetting,
         this.timeOfDayMode,
         this.worldTimeSlider,
         this.fogDistanceSlider,
         this.fogDensitySlider,
         this.fogAlphaSlider,
         this.fogColorMode,
         this.skyColorSetting,
         this.bloomSlider,
         this.shadowSlider,
         this.exposureSlider,
         this.contrastSlider,
         this.saturationSlider,
         this.gammaSlider,
         this.cloudsSlider,
         this.starsSlider,
         this.vignetteSlider,
         this.worldKeybind
      );
   }

   public boolean isCustomSkyColor() {
      return this.skyColorSetting.is("Снежок");
   }

   public float getTimeSpeed() {
      return this.fogDistanceSlider.getValue();
   }

   public boolean isVisible() {
      return !this.skyColorSetting.is("Выкл");
   }

   public boolean isRainbowSkyColor() {
      return this.skyColorSetting.is("Рассвет");
   }

   public boolean isCustomWeatherEnabled() {
      return this.isEnabled() && this.worldSetting.get("Время");
   }

   public long getConfiguredWorldTime() {
      if (!this.timeOfDayMode.is("Своё")) {
         return switch (this.timeOfDayMode.getCurrentMode()) {
            case "Утро" -> 1000L;
            case "Вечер" -> 13000L;
            case "Ночь" -> 18000L;
            case "Рассвет" -> 23000L;
            default -> 1000L;
         };
      } else {
         return (long)this.worldTimeSlider.getValue() * 1000L;
      }
   }

   public float getFogDensityFactor() {
      float value = Math.max(0.0F, Math.min(100.0F, this.fogDensitySlider.getValue()));
      return 0.85F * (1.0F - value / 100.0F);
   }

   public int getCustomTime() {
      return this.getSkyFogColor(null);
   }

   public fun.shpak.setting.SingleModeSetting getFogColorMode() {
      return this.fogColorMode;
   }

   public float getFogAlphaFactor() {
      float value = Math.max(0.0F, Math.min(100.0F, this.fogAlphaSlider.getValue()));
      return 1.0F - value / 100.0F;
   }

   @EventHandler(priority = 200)
   public void onRender3D(EventRender3D event) {
      if (this.isEnabled() && this.isVisible() && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         Framebuffer framebuffer = IMinecraft.mc.getFramebuffer();
         if (framebuffer != null && framebuffer.textureWidth >= 2 && framebuffer.textureHeight >= 2) {
            this.themeParams.particleStyle = this.isRainbowSkyColor() ? fun.shpak.render.AtmosphereParticleStyle.DAWN : fun.shpak.render.AtmosphereParticleStyle.SNOW;
            this.themeParams.fogDensity = this.gammaSlider.getValue();
            this.themeParams.fogMaxHeight = this.cloudsSlider.getValue();
            this.themeParams.godRaysStrength = this.starsSlider.getValue();
            this.themeParams.softness = this.vignetteSlider.getValue();
            this.themeParams.tintColor = this.worldKeybind.getColorValue();
            this.themeParams.bloomAmount = this.bloomSlider.getValue();
            this.themeParams.speed = this.shadowSlider.getValue();
            this.themeParams.hazeStrength = this.exposureSlider.getValue();
            this.themeParams.contrastGrade = this.contrastSlider.getValue();
            this.themeParams.vignetteAmount = this.saturationSlider.getValue();
            Vec3d camera = event.getCamera().getPos();
            this.renderContext.colorTextureId = framebuffer.getColorAttachment();
            this.renderContext.depthTextureId = framebuffer.getDepthAttachment();
            this.renderContext.framebufferId = framebuffer.fbo;
            this.renderContext.framebufferWidth = framebuffer.textureWidth;
            this.renderContext.framebufferHeight = framebuffer.textureHeight;
            this.renderContext.inverseViewProjection.set(event.getProjectionMatrix()).mul(event.getPositionMatrix()).invert();
            this.renderContext.cameraX = (float)camera.x;
            this.renderContext.cameraY = (float)camera.y;
            this.renderContext.cameraZ = (float)camera.z;
            this.renderContext.groundY = (float)IMinecraft.mc.player.getY();
            this.renderContext.verticalFovRadians = 2.0F * (float)Math.atan(1.0F / event.getProjectionMatrix().m11());
            this.renderContext.viewDistance = IMinecraft.mc.options.getClampedViewDistance() * 16.0F;
            this.renderContext.elapsedSeconds = (System.nanoTime() - this.worldTimer) / 1.0E9;
            this.renderContext.worldTime = IMinecraft.mc.world.getTimeOfDay();
            this.rendernz.renderAtmosphere(this.renderContext, this.themeParams);
         }
      }
   }

   @Override
   public void onDisable() {
      SodiumFogCompatUtil.restore();
      this.rendernz.deleteShaderPrograms();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.worldTimer = System.nanoTime();
      this.rendernz.setValue();
   }

   public int getSkyFogColor(Vector4f vector4f) {
      if (SkyModule.INSTANCE != null && SkyModule.INSTANCE.isEnabled()) {
         return SkyModule.INSTANCE.getStormColor();
      } else if (this.fogColorMode.is("Тема")) {
         return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
      } else if (vector4f != null) {
         int index = Math.max(0, Math.min(255, (int)(vector4f.x * 255.0F)));
         int computedIndex = Math.max(0, Math.min(255, (int)(vector4f.y * 255.0F)));
         int blue = Math.max(0, Math.min(255, (int)(vector4f.z * 255.0F)));
         return 0xFF000000 | index << 16 | computedIndex << 8 | blue;
      } else if (IMinecraft.mc.world != null && IMinecraft.mc.player != null && IMinecraft.mc.gameRenderer != null) {
         float renderTickCounter = IMinecraft.mc.getRenderTickCounter().getTickDelta(true);
         int skyColor = IMinecraft.mc.world.getSkyColor(IMinecraft.mc.gameRenderer.getCamera().getPos(), renderTickCounter);
         return 0xFF000000 | skyColor & 16777215;
      } else {
         return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
      }
   }

   public boolean isCustomFogEnabled() {
      return this.isEnabled() && this.worldSetting.get("Фог") && !this.isVisible();
   }
}
