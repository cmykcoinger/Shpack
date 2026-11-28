package fun.shpak.module.player;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SliderSetting;

public class ItemScrollerModule extends Module {
   public static final ItemScrollerModule INSTANCE = new ItemScrollerModule();
   public final SliderSetting delaySetting = new SliderSetting("Задержка", 50.0F, 0.0F, 200.0F, 1.0F);
   public long timer;

   public ItemScrollerModule() {
      super("ItemScroller", "Убирает задержку перемещения предметов", Category.PLAYER);
      this.addSettings(this.delaySetting);
   }

   @Override
   public void onDisable() {
      this.resetDelay();
      super.onDisable();
   }

   public boolean tryAcquireTransferDelay() {
      long computedTimer = System.currentTimeMillis();
      if (computedTimer - this.timer < (long)this.delaySetting.getValue()) {
         return false;
      }

      this.timer = computedTimer;
      return true;
   }

   public void resetDelay() {
      this.timer = 0L;
   }
}
