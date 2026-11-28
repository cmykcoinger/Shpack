package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.entity.player.PlayerEntity;

public class EventAttack extends fun.shpak.event.CancellableEvent {
   public final PlayerEntity playerTarget;

   public EventAttack(PlayerEntity playerEntity) {
      this.playerTarget = playerEntity;
   }

   public PlayerEntity getTarget() {
      return this.playerTarget;
   }
}
