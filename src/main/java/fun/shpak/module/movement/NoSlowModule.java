package fun.shpak.module.movement;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender3D;
import fun.shpak.event.EventSprint;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.PrimitiveShapeRenderer;
import fun.shpak.util.system.PacketQueueManager;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientTickEndC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.Vec3d;

public class NoSlowModule extends Module {
   public static final NoSlowModule INSTANCE = new NoSlowModule();

   public final fun.shpak.setting.SingleModeSetting modeSetting = new fun.shpak.setting.SingleModeSetting("Режим", "Обычный", "Обычный", "Блинк");
   public final fun.shpak.setting.MultiToggleSetting itemsSetting = new fun.shpak.setting.MultiToggleSetting(
      "Предметы", new BooleanSetting("Еда", true), new BooleanSetting("Зелья", true), new BooleanSetting("Лук", true), new BooleanSetting("Щит", false)
   );
   public final SliderSetting slowFactorSlider = new SliderSetting("Сила", 1.0F, 0.2F, 1.0F, 0.05F);
   public final SliderSetting blinkTickBurstSetting = new SliderSetting("Выплеск за тик", 0.0F, 0.0F, 10.0F, 1.0F).visible(() -> this.modeSetting.is("Блинк"));
   public final SliderSetting bufferLimitSlider = new SliderSetting("Лимит буфера", 40.0F, 10.0F, 100.0F, 5.0F).visible(() -> this.modeSetting.is("Блинк"));
   public final BooleanSetting burstOnAttackSetting = new BooleanSetting("Выплеск при атаке", true).visible(() -> this.modeSetting.is("Блинк"));
   public final BooleanSetting renderServerPosSetting = new BooleanSetting("Отображать серв-позицию", false).visible(() -> this.modeSetting.is("Блинк"));
   public final Queue<Packet<?>> packetQueue = new ConcurrentLinkedQueue<>();
   public boolean usingItem;
   public int slowTicks;
   public Vec3d frozenPos;

   public NoSlowModule() {
      super("NoSlow", "Убирает замедление при использовании предметов", Category.MOVEMENT);
      this.addSettings(this.modeSetting, this.itemsSetting, this.slowFactorSlider, this.blinkTickBurstSetting, this.bufferLimitSlider, this.burstOnAttackSetting, this.renderServerPosSetting);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.flushPackets();
      this.frozenPos = null;
   }

   @EventHandler
   public void onSprint(EventSprint event) {
      if (IMinecraft.mc.player != null && this.isEnabledForItem(IMinecraft.mc.player.getActiveItem())) {
         event.setCancelled(true);
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      float numberValue = this.slowFactorSlider.getNumberValue().floatValue();
      if (!(numberValue >= 1.0F) && IMinecraft.mc.player != null && IMinecraft.mc.player.isUsingItem()) {
         if (this.isEnabledForItem(IMinecraft.mc.player.getActiveItem())) {
            movementInput.setForward(movementInput.getForward() * numberValue);
            movementInput.setStrafe(movementInput.getStrafe() * numberValue);
         }
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (IMinecraft.mc.player != null) {
         if (event.getDirection() == EventPacket.Direction.RECEIVE) {
            this.handleIncomingPacket(event.getPacket());
         } else if (this.isBlinking()) {
            if (this.burstOnAttackSetting.get() && event.getPacket() instanceof PlayerInteractEntityC2SPacket) {
               this.flushPackets();
            } else if (this.isBufferedMovementPacket(event.getPacket())) {
               this.packetQueue.offer(event.getPacket());
               event.cancel();
            }
         }
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         int index = this.modeSetting.is("Блинк") && IMinecraft.mc.player.isUsingItem() && this.isEnabledForItem(IMinecraft.mc.player.getActiveItem()) ? 1 : 0;
         if (index != 0) {
            if (!this.usingItem) {
               this.usingItem = true;
               this.slowTicks = 0;
               this.frozenPos = IMinecraft.mc.player.getPos();
            } else if (++this.slowTicks >= this.bufferLimitSlider.getNumberValue().intValue()) {
               this.flushPackets();
            }
         } else {
            this.usingItem = false;
            if (!this.packetQueue.isEmpty()) {
               this.flushBurstPackets();
            }
         }
      } else {
         this.packetQueue.clear();
         this.usingItem = false;
         this.slowTicks = 0;
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (this.renderServerPosSetting.get() && IMinecraft.mc.player != null && this.frozenPos != null && this.isBlinking()) {
         fun.shpak.util.render.PrimitiveShapeRenderer.drawBox(
            event.getMatrices(),
            IMinecraft.mc.player.getBoundingBox().offset(this.frozenPos.subtract(IMinecraft.mc.player.getPos())),
            -2130706433,
            0.75F,
            true
         );
      }
   }

   public boolean isUsingItem() {
      return this.usingItem;
   }

   public void handleIncomingPacket(Packet<?> packet) {
      if (packet instanceof PlayerPositionLookS2CPacket) {
         this.packetQueue.clear();
         this.usingItem = false;
      } else {
         if (packet instanceof ExplosionS2CPacket || packet instanceof EntityVelocityUpdateS2CPacket entityVelocityUpdateS2CPacket && entityVelocityUpdateS2CPacket.getEntityId() == IMinecraft.mc.player.getId()) {
            this.flushPackets();
         }
      }
   }

   public boolean isBlinking() {
      return this.usingItem || !this.packetQueue.isEmpty();
   }

   public boolean isEnabledForItem(ItemStack itemStack) {
      if (this.isEnabled() && itemStack != null && !itemStack.isEmpty()) {
         UseAction useAction = itemStack.getUseAction();

         return (boolean)(switch (useAction) {
            case EAT -> this.itemsSetting.get("Еда");
            case DRINK -> this.itemsSetting.get("Зелья");
            case BOW, CROSSBOW, SPEAR -> this.itemsSetting.get("Лук");
            case BLOCK -> this.itemsSetting.get("Щит");
            default -> 0;
         });
      } else {
         return false;
      }
   }

   public boolean isBufferedMovementPacket(Packet<?> packet) {
      if (!(packet instanceof PlayerMoveC2SPacket) && !(packet instanceof ClientTickEndC2SPacket) && !(packet instanceof PlayerInputC2SPacket)) {
         if (packet instanceof ClientCommandC2SPacket clientCommandC2SPacket) {
            switch (clientCommandC2SPacket.getMode()) {
               case START_SPRINTING:
               case STOP_SPRINTING:
               case PRESS_SHIFT_KEY:
               case RELEASE_SHIFT_KEY:
                  return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public void flushBurstPackets() {
      if (IMinecraft.mc.getNetworkHandler() == null) {
         this.packetQueue.clear();
      } else {
         int numberValue = this.blinkTickBurstSetting.getNumberValue().intValue();
         int index = numberValue <= 0 ? Integer.MAX_VALUE : Math.max(2, numberValue);

         Packet packet;
         while (index-- > 0 && (packet = this.packetQueue.poll()) != null) {
            PacketQueueManager.sendPacket(packet);
         }

         if (this.packetQueue.isEmpty() && IMinecraft.mc.player != null) {
            this.frozenPos = IMinecraft.mc.player.getPos();
         }
      }
   }

   public void flushPackets() {
      this.usingItem = false;
      this.slowTicks = 0;
      if (IMinecraft.mc.getNetworkHandler() == null) {
         this.packetQueue.clear();
      } else {
         Packet packet;
         while ((packet = this.packetQueue.poll()) != null) {
            PacketQueueManager.sendPacket(packet);
         }

         if (IMinecraft.mc.player != null) {
            this.frozenPos = IMinecraft.mc.player.getPos();
         }
      }
   }

   public void reset() {
      this.packetQueue.clear();
      this.usingItem = false;
      this.slowTicks = 0;
      this.frozenPos = null;
   }
}
