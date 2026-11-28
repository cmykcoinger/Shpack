package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.mixin.ILivingEntity;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;

public class NoJumpDelayModule extends Module {
   public static final NoJumpDelayModule INSTANCE = new NoJumpDelayModule();

   public NoJumpDelayModule() {
      super("NoJumpDelay", "Убирает задержку на прыжок", Category.PLAYER);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         ((ILivingEntity)IMinecraft.mc.player).setJumpingCooldown(0);
      }
   }
}
