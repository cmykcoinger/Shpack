package fun.shpak.manager;
import fun.shpak.event.*;

import fun.shpak.event.EventAttack;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.ClientLogger;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;

public class PlayerPacketStateTracker implements IMinecraft {
   public int selectedSlot;
   public float serverYaw;
   public float serverPitch;
   public double serverX;
   public double serverY;
   public double serverZ;
   public boolean onGround;
   public boolean sprinting;
   public boolean sneaking;
   public boolean horizontalCollision;

   public int getSelectedSlot() {
      return this.selectedSlot;
   }

   public float getServerPitch() {
      return this.serverPitch;
   }

   public double getServerX() {
      return this.serverX;
   }

   public double getServerZ() {
      return this.serverZ;
   }

   public boolean isOnGround() {
      return this.onGround;
   }

   public boolean isSprinting() {
      return this.sprinting;
   }

   public boolean isSneaking() {
      return this.sneaking;
   }

   public float getServerYaw() {
      return this.serverYaw;
   }

   public void registerEvents() {
      EventManager.register(this);
   }

   @EventHandler
   public void onPacketReceive(EventPacket event) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getDirection() == EventPacket.Direction.RECEIVE) {
            if (event.getPacket() instanceof EntityStatusS2CPacket entityStatusS2CPacket && entityStatusS2CPacket.getStatus() == 35) {
               IMinecraft.mc.execute(() -> {
                  if (IMinecraft.mc.world != null) {
                     if (entityStatusS2CPacket.getEntity(IMinecraft.mc.world) instanceof PlayerEntity playerTarget) {
                        try {
                           EventManager.call(new fun.shpak.event.EventAttack(playerTarget));
                        } catch (Exception exception) {
                           ClientLogger.logException("popTotem", "Обработчик EventPopTotem упал", exception);
                        }
                     }
                  }
               });
            }
         }
      }
   }

   public boolean isHorizontalCollision() {
      return this.horizontalCollision;
   }

   @EventHandler
   public void onPacketSend(EventPacket event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getPacket() instanceof PlayerMoveC2SPacket playerMoveC2SPacket) {
            if (playerMoveC2SPacket.changesPosition()) {
               this.serverX = playerMoveC2SPacket.getX(IMinecraft.mc.player.getX());
               this.serverY = playerMoveC2SPacket.getY(IMinecraft.mc.player.getY());
               this.serverZ = playerMoveC2SPacket.getZ(IMinecraft.mc.player.getZ());
            }

            if (playerMoveC2SPacket.changesLook()) {
               this.serverYaw = playerMoveC2SPacket.getYaw(IMinecraft.mc.player.getYaw());
               this.serverPitch = playerMoveC2SPacket.getPitch(IMinecraft.mc.player.getPitch());
            }

            this.onGround = playerMoveC2SPacket.isOnGround();
            this.horizontalCollision = playerMoveC2SPacket.horizontalCollision();
         }

         if (event.getPacket() instanceof UpdateSelectedSlotC2SPacket updateSelectedSlotC2SPacket) {
            this.selectedSlot = updateSelectedSlotC2SPacket.getSelectedSlot();
         }

         if (event.getPacket() instanceof ClientCommandC2SPacket clientCommandC2SPacket) {
            switch (clientCommandC2SPacket.getMode()) {
               case START_SPRINTING:
                  event.setCancelled(this.sprinting);
                  if (!event.isCancelled()) {
                     this.sprinting = true;
                  }
                  break;
               case STOP_SPRINTING:
                  event.setCancelled(!this.sprinting);
                  if (!event.isCancelled()) {
                     this.sprinting = false;
                  }
                  break;
               case PRESS_SHIFT_KEY:
                  this.sneaking = true;
                  break;
               case RELEASE_SHIFT_KEY:
                  this.sneaking = false;
            }
         }
      }
   }

   public double getServerY() {
      return this.serverY;
   }
}
