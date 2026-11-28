package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.item.ItemStack;

public final class EventItemUse extends fun.shpak.event.CancellableEvent {
   public final ItemStack stack;

   public EventItemUse(ItemStack itemStack) {
      this.stack = itemStack;
   }

   public ItemStack getStack() {
      return this.stack;
   }
}
