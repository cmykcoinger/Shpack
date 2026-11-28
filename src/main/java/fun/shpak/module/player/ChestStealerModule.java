package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.HopperScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.collection.DefaultedList;

public class ChestStealerModule extends Module {
   public static final ChestStealerModule INSTANCE = new ChestStealerModule();
   public final SliderSetting delaySetting = new SliderSetting("Задержка", 100.0F, 0.0F, 1000.0F, 1.0F);
   public final BooleanSetting autoCloseSetting = new BooleanSetting("Рандомизация", false);
   public long timer = 0L;

   public ChestStealerModule() {
      super("ChestStealer", "Автоматически открывает сундуки и забирает из них предметы", Category.PLAYER);
      this.addSettings(this.delaySetting, this.autoCloseSetting);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         ScreenHandler screenHandler = IMinecraft.mc.player.currentScreenHandler;
         if (screenHandler != null && screenHandler != IMinecraft.mc.player.playerScreenHandler) {
            if (screenHandler instanceof GenericContainerScreenHandler || screenHandler instanceof HopperScreenHandler) {
               long computedTimer = System.currentTimeMillis();
               long value = (long)this.delaySetting.getValue();
               if (computedTimer - this.timer >= value) {
                  DefaultedList<Slot> defaultedList = screenHandler.slots;
                  this.getTransferableSlots(defaultedList, screenHandler).ifPresent(slot -> {
                     if (IMinecraft.mc.player.currentScreenHandler == screenHandler) {
                        IMinecraft.mc.interactionManager.clickSlot(screenHandler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, IMinecraft.mc.player);
                        this.timer = computedTimer;
                     }
                  });
               }
            }
         }
      }
   }

   public int findNextItemSlot(ScreenHandler screenHandler) {
      if (screenHandler instanceof GenericContainerScreenHandler genericContainerScreenHandler) {
         Inventory inventory = genericContainerScreenHandler.getInventory();
         return inventory.size();
      } else {
         return screenHandler instanceof HopperScreenHandler ? 5 : 0;
      }
   }

   public Optional<Slot> getTransferableSlots(List<Slot> entries, ScreenHandler screenHandler) {
      int nextItemSlot = this.findNextItemSlot(screenHandler);
      if (nextItemSlot > 0 && nextItemSlot <= entries.size()) {
         List<Slot> computedEntries = entries.subList(0, nextItemSlot);
         ArrayList<Slot> firstEntries = new ArrayList<>();

         for (Slot slot : computedEntries) {
            if (slot.hasStack() && !slot.getStack().isEmpty() && !IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(slot.getStack())) {
               firstEntries.add(slot);
            }
         }

         if (firstEntries.isEmpty()) {
            return Optional.empty();
         } else if (this.autoCloseSetting.get()) {
            int size = ThreadLocalRandom.current().nextInt(firstEntries.size());
            return Optional.of((Slot)firstEntries.get(size));
         } else {
            return Optional.of((Slot)firstEntries.get(0));
         }
      } else {
         return Optional.empty();
      }
   }

   @Override
   public void onDisable() {
      this.timer = 0L;
      super.onDisable();
   }
}
