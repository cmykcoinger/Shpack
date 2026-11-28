package fun.shpak.module.combat;
import fun.shpak.setting.*;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.util.math.Vec3i;

import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender3D;
import fun.shpak.mixin.IEntityS2CPacketAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.render.PrimitiveShapeRenderer;
import fun.shpak.module.combat.BackTrackModule.BackTrackPacket;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.TextRenderHelper;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class BackTrackModule extends Module {
   public static final BackTrackModule INSTANCE = new BackTrackModule();

   public final SliderSetting delaySetting = new SliderSetting("Задержка", 300.0F, 10.0F, 600.0F, 10.0F);
   public final SliderSetting maxDistanceSetting = new SliderSetting("Максимальный отрыв", 2.5F, 0.5F, 6.0F, 0.1F);
   public final BooleanSetting showBoxSetting = new BooleanSetting("Показывать бокс", true);
   public final CopyOnWriteArrayList<BackTrackPacket> packets = new CopyOnWriteArrayList<>();
   public volatile int targetEntityId = -1;
   public volatile Vec3d previousPos;
   public long milliTimer;
   public Box targetBox;
   public float maxDistance;
   public long milliTimer2;

   public BackTrackModule() {
      super("BackTrack", "Замораживает цель на прошлой позиции, реальную показывает боксом", Category.COMBAT);
      this.addSettings(this.delaySetting, this.maxDistanceSetting, this.showBoxSetting);
   }

   @EventHandler
   public void setRotation(EventPostTick event) {
      Entity entity = this.targetEntityId != -1 && IMinecraft.mc.world != null ? IMinecraft.mc.world.getEntityById(this.targetEntityId) : null;
      Vec3d computedPreviousPos = this.previousPos;
      int index = entity != null
            && computedPreviousPos != null
            && IMinecraft.mc.player != null
            && computedPreviousPos.squaredDistanceTo(IMinecraft.mc.player.getPos()) < entity.squaredDistanceTo(IMinecraft.mc.player.getPos())
         ? 1
         : 0;
      this.clearExpiredPackets(entity != null && index == 0 ? (long)this.delaySetting.getValue() : 0L);
      if (this.targetEntityId != -1) {
         if (entity == null
            || !entity.isAlive()
            || IMinecraft.mc.player == null
            || System.currentTimeMillis() - this.milliTimer > 1500L
            || computedPreviousPos != null && computedPreviousPos.distanceTo(entity.getPos()) > this.maxDistanceSetting.getValue()) {
            this.resetTracking();
         }
      }
   }

   public void resetTracking() {
      this.clearExpiredPackets(0L);
      this.targetEntityId = -1;
      this.previousPos = null;
   }

   @EventHandler
   public void onEntityHit(EventEntityHit event) {
      if (event.getEntity() instanceof LivingEntity && event.getEntity() != IMinecraft.mc.player) {
         if (event.getEntity().getId() != this.targetEntityId) {
            this.resetTracking();
            this.targetEntityId = event.getEntity().getId();
            this.previousPos = event.getEntity().getTrackedPosition().getPos();
         }

         this.milliTimer = System.currentTimeMillis();
      }
   }

   public void clearExpiredPackets(long timestamp) {
      for (BackTrackPacket backTrackPacket : this.packets) {
         if (System.currentTimeMillis() - backTrackPacket.heldSinceMS() < timestamp) {
            break;
         }

         if (IMinecraft.mc.getNetworkHandler() != null) {
            ((net.minecraft.network.packet.Packet)backTrackPacket.packet()).apply(IMinecraft.mc.getNetworkHandler());
         }

         this.packets.remove(backTrackPacket);
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE) {
         if (event.getPacket() instanceof PlayerPositionLookS2CPacket) {
            this.targetEntityId = -1;
            this.previousPos = null;
         } else if (this.targetEntityId != -1) {
            Packet packet = event.getPacket();
            if (packet instanceof EntityS2CPacket entityS2CPacket && ((IEntityS2CPacketAccessor)entityS2CPacket).getEntityId() == this.targetEntityId) {
               if (entityS2CPacket.isPositionChanged() && this.previousPos != null) {
                  this.previousPos = this.previousPos.add(entityS2CPacket.getDeltaX() / 4096.0, entityS2CPacket.getDeltaY() / 4096.0, entityS2CPacket.getDeltaZ() / 4096.0);
               }
            } else if (packet instanceof EntityPositionSyncS2CPacket entityPositionSyncS2CPacket && entityPositionSyncS2CPacket.id() == this.targetEntityId) {
               this.previousPos = entityPositionSyncS2CPacket.values().position();
            } else if (packet instanceof EntityPositionS2CPacket entityPositionS2CPacket && entityPositionS2CPacket.entityId() == this.targetEntityId) {
               if (entityPositionS2CPacket.relatives().isEmpty()) {
                  this.previousPos = entityPositionS2CPacket.change().position();
               }
            } else if (!(packet instanceof EntityVelocityUpdateS2CPacket entityVelocityUpdateS2CPacket) || entityVelocityUpdateS2CPacket.getEntityId() != this.targetEntityId) {
               return;
            }

            this.packets.add(new BackTrackPacket(packet, System.currentTimeMillis()));
            event.cancel();
         }
      }
   }

   @EventHandler
   public void resetRotation(EventRender3D event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && this.showBoxSetting.get()) {
         float currentTimeMillis = Math.max(1.0F, Math.min((float)(System.currentTimeMillis() - this.milliTimer2), 100.0F)) / 16.666666F;
         this.milliTimer2 = System.currentTimeMillis();
         Entity entityById = this.targetEntityId == -1 ? null : IMinecraft.mc.world.getEntityById(this.targetEntityId);
         Vec3d computedPreviousPos = this.previousPos;
         Box boundingBox = entityById != null && computedPreviousPos != null && !(computedPreviousPos.distanceTo(entityById.getPos()) < 0.3) ? entityById.getBoundingBox().offset(computedPreviousPos.subtract(entityById.getPos())) : null;
         if (boundingBox != null) {
            this.targetBox = this.targetBox != null && !(this.maxDistance < 0.003921569F)
               ? new Box(
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.minX, boundingBox.minX),
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.minY, boundingBox.minY),
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.minZ, boundingBox.minZ),
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.maxX, boundingBox.maxX),
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.maxY, boundingBox.maxY),
                  MathHelper.lerp(Math.min(1.0F, 0.45F * currentTimeMillis), this.targetBox.maxZ, boundingBox.maxZ)
               )
               : boundingBox;
         }

         this.maxDistance = MathHelper.clamp(this.maxDistance + (boundingBox == null ? -0.25F : 0.25F) * currentTimeMillis, 0.0F, 1.0F);
         if (this.targetBox != null && !(this.maxDistance < 0.003921569F)) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawBox(
               event.getMatrices(),
               this.targetBox,
               TextRenderHelper.withAlpha(TextRenderHelper.getRainbowColor() | 0xFF000000, 0.85F * this.maxDistance),
               2.0F,
               true
            );
         }
      } else {
         this.targetBox = null;
         this.maxDistance = 0.0F;
      }
   }

   @Override
   public void onDisable() {
      this.resetTracking();
      this.targetBox = null;
      this.maxDistance = 0.0F;
      super.onDisable();
   }

    public record BackTrackPacket(Packet<?> packet, long heldSinceMS) {
   }
}
