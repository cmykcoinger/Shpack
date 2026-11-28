package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

public class FullBrightModule extends Module {
   public static final FullBrightModule INSTANCE = new FullBrightModule();
   public final SliderSetting brightnessSetting = new SliderSetting("Яркость (%)", 100.0F, 0.0F, 100.0F, 1.0F);

   public FullBrightModule() {
      super("FullBright", "Всегда светло", Category.RENDER);
      this.addSettings(this.brightnessSetting);
   }

   public float getBrightnessMultiplier() {
      return this.brightnessSetting.getValue() / 100.0F;
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         IMinecraft.mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 777, 1));
      }
   }

   @Override
   public void onDisable() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         IMinecraft.mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
         super.onDisable();
      }
   }
}
