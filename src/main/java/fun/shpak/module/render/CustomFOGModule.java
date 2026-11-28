package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.render.SkyGradientRenderer;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.render.ThemeWaveColorCache;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class CustomFOGModule extends Module {
   public static final CustomFOGModule INSTANCE = new CustomFOGModule();
   public static final int[] DARK_FOG_COLORS = new int[]{-14404537, -7363656, -15070413, -14936814, -15519718};
   public static final int[] BRIGHT_FOG_COLORS = new int[]{-4204289, -1510918, -16718337, -34261, -8585411};
   public final fun.shpak.setting.SingleModeSetting fogColorSetting = new fun.shpak.setting.SingleModeSetting("Режим", "Объёмный", "Объёмный", "Дымка", "Неон", "Пепел", "Токсичный");
   public final fun.shpak.setting.SingleModeSetting colorSetting = new fun.shpak.setting.SingleModeSetting("Цвет", "По режиму", "По режиму", "Тема", "Как небо", "Свой");
   public final fun.shpak.setting.ColorSetting dayFogColorSetting = new fun.shpak.setting.ColorSetting("Цвет тумана", -14996918).visible(() -> this.colorSetting.is("Свой"));
   public final fun.shpak.setting.ColorSetting nightFogColorSetting = new fun.shpak.setting.ColorSetting("Цвет свечения", -8399617).visible(() -> this.colorSetting.is("Свой"));
   public final SliderSetting fogStartSlider = new SliderSetting("Плотность", 35.0F, 5.0F, 100.0F, 1.0F);
   public final SliderSetting fogStrengthSetting = new SliderSetting("Сила", 85.0F, 10.0F, 100.0F, 1.0F);
   public final SliderSetting fogEndSlider = new SliderSetting("Уровень", 72.0F, -64.0F, 320.0F, 1.0F);
   public final BooleanSetting playerLevelFogSetting = new BooleanSetting("Уровень от игрока", false);
   public final SliderSetting fogThicknessSetting = new SliderSetting("Толщина", 26.0F, 2.0F, 120.0F, 1.0F);
   public final SliderSetting fogDistanceSetting = new SliderSetting("Дальность", 180.0F, 32.0F, 512.0F, 8.0F);
   public final SliderSetting fogOffsetSetting = new SliderSetting("Отступ", 6.0F, 0.0F, 48.0F, 1.0F);
   public final SliderSetting fogSpeedSetting = new SliderSetting("Скорость", 1.0F, 0.0F, 4.0F, 0.1F);
   public final SliderSetting fogGlowSetting = new SliderSetting("Свечение", 55.0F, 0.0F, 100.0F, 1.0F);
   public final SliderSetting skyFogSetting = new SliderSetting("Туман на небе", 60.0F, 0.0F, 100.0F, 1.0F);
   public final fun.shpak.setting.SingleModeSetting fogDensitySetting = new fun.shpak.setting.SingleModeSetting("Качество", "Среднее", "Низкое", "Среднее", "Высокое", "Ультра");
   public final BooleanSetting removeVanillaFogSetting = new BooleanSetting("Убрать ванильный туман", true);
   public float fogDistance;
   public long fogTransitionTimer;

   public CustomFOGModule() {
      super("CustomFOG", "Объёмный шейдерный туман с несколькими стилями", Category.RENDER);
      this.addSettings(
         this.fogColorSetting,
         this.colorSetting,
         this.dayFogColorSetting,
         this.nightFogColorSetting,
         this.fogStartSlider,
         this.fogStrengthSetting,
         this.fogEndSlider,
         this.playerLevelFogSetting,
         this.fogThicknessSetting,
         this.fogDistanceSetting,
         this.fogOffsetSetting,
         this.fogSpeedSetting,
         this.fogGlowSetting,
         this.skyFogSetting,
         this.fogDensitySetting,
         this.removeVanillaFogSetting
      );
   }

   public int getDistance() {
      if (this.fogColorSetting.is("Дымка")) {
         return 1;
      } else if (this.fogColorSetting.is("Неон")) {
         return 2;
      } else if (this.fogColorSetting.is("Пепел")) {
         return 3;
      } else {
         return this.fogColorSetting.is("Токсичный") ? 4 : 0;
      }
   }

   public int getFogDistanceSampleCount() {
      if (this.fogDensitySetting.is("Низкое")) {
         return 10;
      } else if (this.fogDensitySetting.is("Высокое")) {
         return 26;
      } else {
         return this.fogDensitySetting.is("Ультра") ? 40 : 16;
      }
   }

   public Vector4f getSkyFogVector() {
      float skyAngle = IMinecraft.mc.world.getSkyAngleRadians(IMinecraft.mc.getRenderTickCounter().getTickDelta(true));
      float cosVal = MathHelper.cos(skyAngle);
      float sinVal = -MathHelper.sin(skyAngle);
      float len = MathHelper.sqrt(cosVal * cosVal + sinVal * sinVal);
      if (len < 1.0E-4F) {
         len = 1.0F;
      }

      return new Vector4f(0.0F, cosVal / len, sinVal / len, this.skyFogSetting.getValue() / 100.0F);
   }

   public int getFogColor() {
      if (this.colorSetting.is("Свой")) {
         return this.nightFogColorSetting.getColorValue();
      } else if (this.colorSetting.is("Тема")) {
         return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(2);
      } else {
         return this.colorSetting.is("Как небо") ? TextRenderHelper.getColor(this.getColor(), -1, 0.45F) : BRIGHT_FOG_COLORS[this.getDistance()];
      }
   }

   public boolean shouldRemoveVanillaFog() {
      return this.isEnabled() && this.removeVanillaFogSetting.get();
   }

   public void updateFogAnimation() {
      long computedFogTransitionTimer = System.nanoTime();
      if (this.fogTransitionTimer != 0L) {
         float amount = Math.min(0.1F, (float)(computedFogTransitionTimer - this.fogTransitionTimer) / 1.0E9F);
         this.fogDistance = this.fogDistance + amount * this.fogSpeedSetting.getValue();
         if (this.fogDistance > 100000.0F) {
            this.fogDistance -= 100000.0F;
         }
      }

      this.fogTransitionTimer = computedFogTransitionTimer;
   }

   public int getBaseFogColor() {
      if (this.colorSetting.is("Свой")) {
         return this.dayFogColorSetting.getColorValue();
      } else if (this.colorSetting.is("Тема")) {
         return TextRenderHelper.applyAlpha(fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0), 0.35F);
      } else {
         return this.colorSetting.is("Как небо") ? TextRenderHelper.applyAlpha(this.getColor(), 0.8F) : DARK_FOG_COLORS[this.getDistance()];
      }
   }

   public float getFogStartDistance() {
      return this.fogStartSlider.getValue() / 100.0F * 0.12F;
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (this.isEnabled() && IMinecraft.mc.world != null && IMinecraft.mc.player != null && IMinecraft.mc.getWindow() != null) {
         this.updateFogAnimation();
         Matrix4f projectionMatrix = new Matrix4f(event.getProjectionMatrix()).mul(event.getPositionMatrix()).invert();
         Vec3d camera = event.getCamera().getPos();
         int color = this.getBaseFogColor();
         int computedColor = this.getFogColor();
         SkyGradientRenderer.getInstance()
            .renderSkyDome(
               projectionMatrix,
               new Vector4f((float)camera.x, (float)camera.y, (float)camera.z, 0.0F),
               new Vector4f(
                  TextRenderHelper.getRedFloat(color), TextRenderHelper.getGreenFloat(color), TextRenderHelper.getBlueFloat(color), this.getFogStartDistance()
               ),
               new Vector4f(
                  TextRenderHelper.getRedFloat(computedColor),
                  TextRenderHelper.getGreenFloat(computedColor),
                  TextRenderHelper.getBlueFloat(computedColor),
                  this.fogGlowSetting.getValue() / 100.0F
               ),
               new Vector4f(this.fogDistance, this.getFogEndDistance(camera), this.fogThicknessSetting.getValue(), this.fogDistanceSetting.getValue()),
               new Vector4f(this.getDistance(), this.getFogDistanceSampleCount(), this.fogOffsetSetting.getValue(), this.fogStrengthSetting.getValue() / 100.0F),
               this.getSkyFogVector()
            );
      }
   }

   public float getFogEndDistance(Vec3d vec3d) {
      return this.playerLevelFogSetting.get() ? (float)vec3d.y + this.fogEndSlider.getValue() : this.fogEndSlider.getValue();
   }

   public int getColor() {
      float renderTickCounter = IMinecraft.mc.getRenderTickCounter().getTickDelta(true);
      return 0xFF000000 | IMinecraft.mc.world.getSkyColor(IMinecraft.mc.gameRenderer.getCamera().getPos(), renderTickCounter) & 16777215;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      SkyGradientRenderer.getInstance().deleteFramebuffer();
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.fogDistance = 0.0F;
      this.fogTransitionTimer = 0L;
   }
}
