package fun.shpak.module.player;

import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.PrimitiveShapeRenderer;
import fun.shpak.util.system.PacketQueueManager;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;

public class FakeLagsModule extends Module {
   public static final FakeLagsModule INSTANCE = new FakeLagsModule();
   public final SliderSetting simulationDelaySetting = new SliderSetting("Задержка симуляции", 20.0F, 1.0F, 40.0F, 1.0F);
   public final BooleanSetting showServerPosSetting = new BooleanSetting("Отображать серв-позицию", false);
   public final Queue<Packet<?>> packetQueue = new ConcurrentLinkedQueue<>();
   public int bufferAgeTicks;
   public int lagTicks;
   public Vec3d lagPos;

   public FakeLagsModule() {
      super("FakeLags", "Задерживает отправку пакетов, имитируя лаги на сервере", Category.PLAYER);
      this.addSettings(this.simulationDelaySetting, this.showServerPosSetting);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.packetQueue.clear();
      this.bufferAgeTicks = 0;
      this.lagTicks = 0;
      this.lagPos = null;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.flushPackets();
      this.lagPos = null;
   }

   @EventHandler
   public void onEntityHit(EventEntityHit event) {
      if (event.getTarget() == IMinecraft.mc.player) {
         this.lagTicks = 2;
         this.flushPackets();
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (IMinecraft.mc.player != null) {
         if (event.getDirection() == EventPacket.Direction.RECEIVE) {
            if (event.getPacket() instanceof EntityVelocityUpdateS2CPacket entityVelocityUpdateS2CPacket && entityVelocityUpdateS2CPacket.getEntityId() == IMinecraft.mc.player.getId()) {
               this.flushPackets();
            }
         } else if (this.lagTicks <= 0 && !this.isInteractionPacket(event.getPacket())) {
            this.packetQueue.offer(event.getPacket());
            event.cancel();
         } else {
            this.flushPackets();
         }
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (this.lagTicks > 0) {
         this.lagTicks--;
      }

      if (++this.bufferAgeTicks >= this.simulationDelaySetting.getNumberValue().intValue() && !this.packetQueue.isEmpty()) {
         this.flushPackets();
         this.bufferAgeTicks = 0;
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (this.showServerPosSetting.get() && IMinecraft.mc.player != null && this.lagPos != null) {
         fun.shpak.util.render.PrimitiveShapeRenderer.drawBox(
            event.getMatrices(),
            IMinecraft.mc.player.getBoundingBox().offset(this.lagPos.subtract(IMinecraft.mc.player.getPos())),
            -2130706433,
            0.75F,
            true
         );
      }
   }

   public boolean isInteractionPacket(Packet<?> packet) {
      return packet instanceof PlayerInteractEntityC2SPacket
         || packet instanceof ChatMessageC2SPacket
         || packet instanceof UpdateSelectedSlotC2SPacket
         || packet instanceof HandSwingC2SPacket
         || packet instanceof PlayerInteractBlockC2SPacket
         || packet instanceof PlayerInteractItemC2SPacket
         || packet instanceof ClickSlotC2SPacket;
   }

   public void flushPackets() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.getNetworkHandler() != null) {
         Packet packet;
         while ((packet = this.packetQueue.poll()) != null) {
            PacketQueueManager.sendPacket(packet);
         }

         this.lagPos = IMinecraft.mc.player.getPos();
      }
   }
}
