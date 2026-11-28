package fun.shpak.util.player;

import fun.shpak.util.player.InventoryItemSearch;
import fun.shpak.util.IMinecraft;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public record FindItemResult(int slot, boolean found, ItemStack stack) implements IMinecraft {
   public static final FindItemResult NOT_FOUND = new FindItemResult(-1, false, ItemStack.EMPTY);

   public static FindItemResult notFound() {
      return NOT_FOUND;
   }

   @NotNull
   public static FindItemResult inOffhand(ItemStack itemStack) {
      return new FindItemResult(999, true, itemStack);
   }

   public boolean isHolding() {
      return IMinecraft.mc.player == null ? false : this.isOffhand() || IMinecraft.mc.player.getInventory().selectedSlot == this.slot;
   }

   public boolean isOffhand() {
      return this.slot == 999;
   }

   public boolean isInHotBar() {
      return this.slot >= 0 && this.slot < 9;
   }

   public void switchTo() {
      if (this.found && this.isInHotBar()) {
         fun.shpak.util.player.InventoryItemSearch.selectHotbarSlot(this.slot);
      }
   }

   public void switchToSilent() {
      if (this.found && this.isInHotBar()) {
         fun.shpak.util.player.InventoryItemSearch.sendHotbarSlot(this.slot);
      }
   }
}
