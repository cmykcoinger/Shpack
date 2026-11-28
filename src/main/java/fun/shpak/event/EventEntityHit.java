package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

public class EventEntityHit extends fun.shpak.event.CancellableEvent {
   public final PlayerEntity playerTarget;
   public final Entity target;

   public EventEntityHit(PlayerEntity playerEntity, Entity entity) {
      this.playerTarget = playerEntity;
      this.target = entity;
   }

   public Entity getEntity() {
      return this.target;
   }

   public PlayerEntity getTarget() {
      return this.playerTarget;
   }
}
