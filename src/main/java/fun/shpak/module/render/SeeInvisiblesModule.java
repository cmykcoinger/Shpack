package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;

public class SeeInvisiblesModule extends Module {

   public static final int TRANSLUCENT_WHITE = Math.round(178.5F) << 24 | 16777215;
   public static final SeeInvisiblesModule INSTANCE = new SeeInvisiblesModule();

   public SeeInvisiblesModule() {
      super("SeeInvisibles", "Показывает невидимых игроков", Category.RENDER);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         for (PlayerEntity playerEntity : IMinecraft.mc.world.getPlayers()) {
            if (this.isVisible(playerEntity)) {
               playerEntity.setInvisible(false);
            }
         }
      }
   }

   public boolean isVisible(PlayerEntity playerEntity) {
      return this.isEnabled()
         && IMinecraft.mc.player != null
         && playerEntity != null
         && playerEntity != IMinecraft.mc.player
         && (playerEntity.isInvisible() || playerEntity.hasStatusEffect(StatusEffects.INVISIBILITY));
   }
}
