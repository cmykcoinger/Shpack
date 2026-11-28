package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.mixin.SlotAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public class LockSlotModule extends Module {
   public static final LockSlotModule INSTANCE = new LockSlotModule();
   public final fun.shpak.setting.MultiToggleSetting lockSlotMode = new fun.shpak.setting.MultiToggleSetting(
      "Слоты",
      new BooleanSetting("1", false),
      new BooleanSetting("2", false),
      new BooleanSetting("3", false),
      new BooleanSetting("4", false),
      new BooleanSetting("5", false),
      new BooleanSetting("6", false),
      new BooleanSetting("7", false),
      new BooleanSetting("8", false),
      new BooleanSetting("9", false)
   );

   public LockSlotModule() {
      super("LockSlot", "Блокирует выброс предметов из выбранных слотов", Category.PLAYER);
      this.addSettings(this.lockSlotMode);
   }

   public void showBlockedDropMessage(int index) {
      ChatUtil.sendMessage("Выброс предмета из слота " + (index + 1) + " заблокирован");
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (IMinecraft.mc.player != null && event.getDirection() == EventPacket.Direction.SEND) {
         if (!(IMinecraft.mc.currentScreen instanceof HandledScreen)) {
            if (event.getPacket() instanceof PlayerActionC2SPacket playerActionC2SPacket) {
               if (playerActionC2SPacket.getAction() == Action.DROP_ITEM || playerActionC2SPacket.getAction() == Action.DROP_ALL_ITEMS) {
                  if (this.shouldBlockMainHandDrop()) {
                     event.cancel();
                     this.showBlockedDropMessage(IMinecraft.mc.player.getInventory().selectedSlot);
                  }
               }
            } else {
               if (event.getPacket() instanceof ClickSlotC2SPacket clickSlotC2SPacket && clickSlotC2SPacket.getActionType() == SlotActionType.THROW) {
                  int slot = this.resolveHotbarIndex(clickSlotC2SPacket.getSlot());
                  if (slot >= 0 && this.isSelected(slot)) {
                     event.cancel();
                     this.showBlockedDropMessage(slot);
                  }
               }
            }
         }
      }
   }

   public int resolveHotbarIndex(int index) {
      if (IMinecraft.mc.player != null && index >= 0 && index < IMinecraft.mc.player.currentScreenHandler.slots.size()) {
         Slot slot = IMinecraft.mc.player.currentScreenHandler.getSlot(index);
         SlotAccessor slotAccessor = (SlotAccessor)slot;
         int computedIndex = slotAccessor.shpak$getIndex();
         return slotAccessor.shpak$getInventory() == IMinecraft.mc.player.getInventory() && computedIndex >= 0 && computedIndex <= 8 ? computedIndex : -1;
      } else {
         return -1;
      }
   }

   public boolean isSelected(int index) {
      return index >= 0 && index < this.lockSlotMode.getModes().size() ? this.lockSlotMode.getModes().get(index).get() : false;
   }

   public boolean shouldBlockMainHandDrop() {
      if (!this.isEnabled() || IMinecraft.mc.player == null || IMinecraft.mc.player.getMainHandStack().isEmpty()) {
         return false;
      } else {
         return IMinecraft.mc.currentScreen instanceof HandledScreen ? false : this.isSelected(IMinecraft.mc.player.getInventory().selectedSlot);
      }
   }
}
