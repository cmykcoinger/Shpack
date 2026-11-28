package fun.shpak.module.movement;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventWindowResize;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.math.SilentRotationMovementFixer;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.util.IMinecraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;

public class InventoryWalkModule extends Module {
   public static InventoryWalkModule INSTANCE = new InventoryWalkModule();

   public fun.shpak.setting.SingleModeSetting walkModeSetting = new fun.shpak.setting.SingleModeSetting("Обход", "SpookyTime", "SpookyTime", "Grim");
   public final List<ClickSlotC2SPacket> pendingClickPackets = new ArrayList<>();
   public CloseHandledScreenC2SPacket pendingClosePacket;
   public boolean inventoryOpen;
   public boolean sneakLocked;
   public int walkTicks;
   public boolean allowSneak;

   public InventoryWalkModule() {
      super("InventoryWalk", "Ходьба с открытым инвентарём", Category.MOVEMENT);
      this.addSettings(this.walkModeSetting);
   }

   public void sendPendingPackets() {
      if (IMinecraft.mc.getNetworkHandler() == null) {
         this.pendingClickPackets.clear();
         this.pendingClosePacket = null;
      } else {
         this.inventoryOpen = true;

         try {
            for (ClickSlotC2SPacket clickSlotC2SPacket : this.pendingClickPackets) {
               IMinecraft.mc.getNetworkHandler().sendPacket(clickSlotC2SPacket);
            }

            if (this.pendingClosePacket != null) {
               IMinecraft.mc.getNetworkHandler().sendPacket(this.pendingClosePacket);
            }
         } finally {
            this.inventoryOpen = false;
         }

         this.pendingClickPackets.clear();
         this.pendingClosePacket = null;
      }
   }

   public boolean canMoveInCurrentScreen() {
      return IMinecraft.mc.player != null && (IMinecraft.mc.player.isSprinting() || SilentRotationMovementFixer.isMoving());
   }

   public KeyBinding[] getMovementKeys() {
      return new KeyBinding[]{
         IMinecraft.mc.options.forwardKey,
         IMinecraft.mc.options.backKey,
         IMinecraft.mc.options.leftKey,
         IMinecraft.mc.options.rightKey,
         IMinecraft.mc.options.jumpKey,
         IMinecraft.mc.options.sprintKey
      };
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.options != null) {
         KeyBinding[] keyBindingArray = this.getMovementKeys();
         if (this.walkTicks > 0) {
            for (KeyBinding keyBinding : keyBindingArray) {
               keyBinding.setPressed(false);
            }

            int index = this.pendingClosePacket != null && IMinecraft.mc.currentScreen != null ? 1 : 0;
            if (--this.walkTicks == 0 || index != 0) {
               this.walkTicks = 0;
               this.sendPendingPackets();
               this.resumeSprint();
            }
         } else {
            if (!(IMinecraft.mc.currentScreen instanceof InventoryScreen)) {
               if (!this.pendingClickPackets.isEmpty()) {
                  this.sendPendingPackets();
               }

               this.sneakLocked = false;
            }

            if (!(IMinecraft.mc.currentScreen instanceof ChatScreen) && !(IMinecraft.mc.currentScreen instanceof SignEditScreen)) {
               if (!(IMinecraft.mc.currentScreen instanceof HandledScreen) || IMinecraft.mc.currentScreen instanceof InventoryScreen) {
                  long window = IMinecraft.mc.getWindow().getHandle();

                  for (KeyBinding firstKeyBinding : keyBindingArray) {
                     firstKeyBinding.setPressed(InputUtil.isKeyPressed(window, firstKeyBinding.getDefaultKey().getCode()));
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.SEND && !this.inventoryOpen) {
         if (IMinecraft.mc.currentScreen instanceof InventoryScreen) {
            if (event.getPacket() instanceof ClickSlotC2SPacket clickSlotC2SPacket) {
               if (this.hasSlotChanges(clickSlotC2SPacket)) {
                  this.sneakLocked = true;
               }

               if (!this.canMoveInCurrentScreen()) {
                  this.sendPendingPackets();
               } else {
                  this.pendingClickPackets.add(clickSlotC2SPacket);
                  event.cancel();
               }
            }
         }
      }
   }

   @EventHandler
   public void onWindowResize(EventWindowResize event) {
      if (this.walkModeSetting.is("Grim") || this.sneakLocked) {
         this.sneakLocked = false;
         this.pauseSprint();
         this.walkTicks = 2;
         this.pendingClosePacket = new CloseHandledScreenC2SPacket(event.syncId);
         event.cancel();
      }
   }

   public void resumeSprint() {
      if (this.allowSneak) {
         this.allowSneak = false;
         SprintModule.resumeSprint();
      }
   }

   public boolean hasSlotChanges(ClickSlotC2SPacket clickSlotC2SPacket) {
      return !clickSlotC2SPacket.getModifiedStacks().isEmpty() || !clickSlotC2SPacket.getStack().isEmpty();
   }

   public void pauseSprint() {
      if (!this.allowSneak) {
         SprintModule.pauseSprint(0L);
         this.allowSneak = true;
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.sendPendingPackets();
      this.resumeSprint();
      this.sneakLocked = false;
      this.walkTicks = 0;
      this.inventoryOpen = false;
   }
}
