package fun.shpak.module.render;

import fun.shpak.event.EventBlockInteract;
import fun.shpak.event.EventHandler;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.render.PostProcessingRenderer;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.ThemeWaveColorCache;
import fun.shpak.util.system.ModeSettingHolder;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;

public class HandUtilModule extends Module {
   public static final HandUtilModule INSTANCE = new HandUtilModule();

   public final BooleanSetting handSetting = new BooleanSetting("Настройка рук", false);
   public final BooleanSetting swingBoolSetting = new BooleanSetting("Свинг", false);
   public final BooleanSetting handGlowSetting = new BooleanSetting("Свечение рук", false);
   public final ModeSettingHolder handModeHolder = new ModeSettingHolder("Настройка рук").setVisibility(this.handSetting::get);
   public final ModeSettingHolder swingModeHolder = new ModeSettingHolder("Свинг").setVisibility(this.swingBoolSetting::get);
   public final ModeSettingHolder glowModeHolder = new ModeSettingHolder("Свечение рук").setVisibility(this.handGlowSetting::get);
   public final SliderSetting xSetting = new SliderSetting("Правая рука X", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting ySetting = new SliderSetting("Правая рука Y", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting zSetting = new SliderSetting("Правая рука Z", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting mainHandRollSlider = new SliderSetting("Размер правой руки", 1.0F, 0.1F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting xSetting2 = new SliderSetting("Левая рука X", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting ySetting2 = new SliderSetting("Левая рука Y", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting zSetting2 = new SliderSetting("Левая рука Z", 0.0F, -2.0F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final SliderSetting offHandScaleSlider = new SliderSetting("Размер левой руки", 1.0F, 0.1F, 2.0F, 0.01F).visible(this.handSetting::get);
   public final fun.shpak.setting.SingleModeSetting handAnimMode = new fun.shpak.setting.SingleModeSetting("Тип свинга", "Обычный", "Обычный", "Мод 1", "Мод 2", "Мод 3", "Мод 4")
      .visible(this.swingBoolSetting::get);
   public final SliderSetting offHandYawSlider = new SliderSetting("Сила анимации", 1.0F, 0.1F, 3.0F, 0.01F)
      .visible(() -> this.swingBoolSetting.get() && !this.handAnimMode.is("Обычный"));
   public final SliderSetting offHandPitchSlider = new SliderSetting("Скорость анимации", 1.0F, 0.1F, 3.0F, 0.01F).visible(this.swingBoolSetting::get);
   public final BooleanSetting swingSetting = new BooleanSetting("Заливка предмета", false).visible(this.handGlowSetting::get);
   public final SliderSetting offHandRollSlider = new SliderSetting("Сила заливки", 0.2F, 0.02F, 1.0F, 0.01F)
      .visible(() -> this.handGlowSetting.get() && this.swingSetting.get());
   public final fun.shpak.setting.SingleModeSetting swingAnimationMode = new fun.shpak.setting.SingleModeSetting("Цвет заливки", "Тема", "Тема", "Свой")
      .visible(() -> this.handGlowSetting.get() && this.swingSetting.get());
   public final fun.shpak.setting.ColorSetting customFillColorSetting = new fun.shpak.setting.ColorSetting("Свой цвет заливки", -16711681)
      .visible(() -> this.handGlowSetting.get() && this.swingSetting.get() && this.swingAnimationMode.is("Свой"));
   public final BooleanSetting itemSetting = new BooleanSetting("Свечение краёв", true).visible(this.handGlowSetting::get);
   public final BooleanSetting microOutlineSetting = new BooleanSetting("Микрообводка", true)
      .visible(() -> this.handGlowSetting.get() && this.itemSetting.get());
   public final SliderSetting glowStrengthSetting = new SliderSetting("Сила свечения", 0.2F, 0.0F, 1.0F, 0.01F)
      .visible(() -> this.handGlowSetting.get() && this.itemSetting.get());
   public final fun.shpak.setting.SingleModeSetting heldItemMode = new fun.shpak.setting.SingleModeSetting("Цвет свечения", "Тема", "Тема", "Свой")
      .visible(() -> this.handGlowSetting.get() && this.itemSetting.get());
   public final fun.shpak.setting.ColorSetting customGlowColorSetting = new fun.shpak.setting.ColorSetting("Свой цвет свечения", -16711681)
      .visible(() -> this.handGlowSetting.get() && this.itemSetting.get() && this.heldItemMode.is("Свой"));
   public boolean swingActive;

   public HandUtilModule() {
      super("HandUtil", "Положение и размер рук, анимация удара и стеклянные руки", Category.RENDER);
      this.addSettings(
         this.handSetting,
         this.swingBoolSetting,
         this.handGlowSetting,
         this.handModeHolder,
         this.xSetting,
         this.ySetting,
         this.zSetting,
         this.mainHandRollSlider,
         this.xSetting2,
         this.ySetting2,
         this.zSetting2,
         this.offHandScaleSlider,
         this.swingModeHolder,
         this.handAnimMode,
         this.offHandYawSlider,
         this.offHandPitchSlider,
         this.glowModeHolder,
         this.swingSetting,
         this.offHandRollSlider,
         this.swingAnimationMode,
         this.customFillColorSetting,
         this.itemSetting,
         this.microOutlineSetting,
         this.glowStrengthSetting,
         this.heldItemMode,
         this.customGlowColorSetting
      );
   }

   public boolean shouldOverrideHeldItem() {
      return this.isEnabled() && this.handSetting.get();
   }

   public void applyHandTranslation(MatrixStack matrixStack, Hand hand) {
      if (hand == Hand.MAIN_HAND) {
         matrixStack.translate(this.xSetting.getValue(), this.ySetting.getValue(), this.zSetting.getValue());
      } else {
         matrixStack.translate(this.xSetting2.getValue(), this.ySetting2.getValue(), this.zSetting2.getValue());
      }
   }

   @EventHandler
   public void onBlockInteract(EventBlockInteract event) {
      if (!this.handGlowSetting.get()) {
         this.resetSwingState();
      } else if (IMinecraft.mc.options != null && IMinecraft.mc.options.getPerspective() == Perspective.FIRST_PERSON) {
         PostProcessingRenderer pos = PostProcessingRenderer.getPos();
         if (!this.swingActive) {
            pos.deleteFramebuffers();
            this.swingActive = true;
         }

         pos.setBlurEnabled(true);
         this.applyPostProcessing(pos);
         if (event.isPre()) {
            pos.renderPassBloom();
         } else if (event.isPost()) {
            pos.renderPassBlur();
            pos.renderPassOutline();
         }
      }
   }

   public void applyPostProcessing(PostProcessingRenderer postProcessingRenderer) {
      postProcessingRenderer.setGlowEnabled(false);
      postProcessingRenderer.setBlurScale(1.0F);
      postProcessingRenderer.setExposure(0.0F);
      postProcessingRenderer.setBloomEnabled(false);
      postProcessingRenderer.setVignetteStrength(0.0F);
      postProcessingRenderer.setVignetteRadius(0.0F);
      postProcessingRenderer.setShadowIntensity(0.0F);
      postProcessingRenderer.setHighlightIntensity(0.0F);
      postProcessingRenderer.setVignetteEnabled(false);
      postProcessingRenderer.setPostProcessingActive(false);
      postProcessingRenderer.setChromaticAberration(false);
      postProcessingRenderer.setToneMapMode(0);
      postProcessingRenderer.setGammaValue(0.0F);
      postProcessingRenderer.setSaturationFactor(this.swingSetting.get() ? this.offHandRollSlider.getValue() : 0.0F);
      if (this.swingSetting.get()) {
         int color = this.swingAnimationMode.is("Тема") ? this.getColor() : this.customFillColorSetting.getColorValue();
         postProcessingRenderer.setTintColorInt(0xFF000000 | color & 16777215);
      }

      postProcessingRenderer.setFilmGrain(this.itemSetting.get());
      postProcessingRenderer.setShaderUniformsEnabled(false);
      if (this.itemSetting.get()) {
         postProcessingRenderer.setVignetteOffset(this.glowStrengthSetting.getValue() * 20.0F);
         postProcessingRenderer.setGlowOutlineEnabled(false);
         postProcessingRenderer.setBloomPasses(this.microOutlineSetting.get() ? 1 : 0);
         int computedColor = this.heldItemMode.is("Тема") ? this.getColor() : this.customGlowColorSetting.getColorValue();
         postProcessingRenderer.setVignetteColor(0xFF000000 | computedColor & 16777215);
      }
   }

   public void applyHandScale(MatrixStack matrixStack, Hand hand) {
      float value = hand == Hand.MAIN_HAND ? this.mainHandRollSlider.getValue() : this.offHandScaleSlider.getValue();
      matrixStack.scale(value, value, value);
   }

   public void resetSwingState() {
      if (this.swingActive) {
         PostProcessingRenderer.getPos().setBlurEnabled(false);
         this.swingActive = false;
      }
   }

   public int getColor() {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
   }

   @Override
   public void onDisable() {
      this.resetSwingState();
      super.onDisable();
   }

   public boolean shouldModifySwing() {
      return this.isEnabled() && this.swingBoolSetting.get();
   }

   public int getSwingDuration() {
      return Math.max(1, Math.round(6.0F / Math.max(0.1F, this.offHandPitchSlider.getValue())));
   }
}
