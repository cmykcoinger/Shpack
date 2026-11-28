package fun.shpak.module.render;

import fun.shpak.event.EventAspectRatio;
import fun.shpak.event.EventHandler;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;

public class AspectRatioModule extends Module {
   public static final AspectRatioModule INSTANCE = new AspectRatioModule();
   public final fun.shpak.setting.SingleModeSetting aspectRatioMode = new fun.shpak.setting.SingleModeSetting("Соотношение", "4:3", "21:9", "16:9", "16:10", "4:3", "5:4", "1:1", "9:16", "Кастом");
   public final SliderSetting customRatioSetting = new SliderSetting("Своё соотношение", 1.78F, 0.4F, 3.2F, 0.01F)
      .visible(() -> this.aspectRatioMode.is("Кастом"));
   public float smoothedAspectRatio;
   public long lastUpdateMillis;

   public AspectRatioModule() {
      super("AspectRatio", "Меняет соотношение сторон картинки мира с плавной анимацией перехода", Category.RENDER);
      this.addSettings(this.aspectRatioMode, this.customRatioSetting);
   }

   @Override
   public void onEnable() {
      this.smoothedAspectRatio = 0.0F;
      this.lastUpdateMillis = System.currentTimeMillis();
      super.onEnable();
   }

   @EventHandler
   public void onAspectRatio(EventAspectRatio event) {
      if (IMinecraft.mc.getWindow() != null) {
         float computedVal = (float)IMinecraft.mc.getWindow().getFramebufferWidth() / Math.max(1, IMinecraft.mc.getWindow().getFramebufferHeight());

         float amount = switch (this.aspectRatioMode.getCurrentMode()) {
            case "21:9" -> 2.3333333F;
            case "16:9" -> 1.7777778F;
            case "16:10" -> 1.6F;
            case "5:4" -> 1.25F;
            case "1:1" -> 1.0F;
            case "9:16" -> 0.5625F;
            case "Кастом" -> this.customRatioSetting.getValue();
            default -> 1.3333334F;
         };
         long computedTimer = System.currentTimeMillis();
         if (this.smoothedAspectRatio == 0.0F) {
            this.smoothedAspectRatio = computedVal;
         }

         this.smoothedAspectRatio = this.smoothedAspectRatio + (amount - this.smoothedAspectRatio) * (1.0F - (float)Math.exp(-Math.min(100L, computedTimer - this.lastUpdateMillis) / 160.0));
         this.lastUpdateMillis = computedTimer;
         event.setRatio(this.smoothedAspectRatio);
         event.setCancelled(true);
      }
   }
}
