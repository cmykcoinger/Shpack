package fun.shpak.util.system;

import fun.shpak.module.movement.SprintModule;

public final class InventoryGridHelper {

   public final long lastInventoryUpdateMillis;
   public boolean hasSelectedSlot;

   public InventoryGridHelper() {
      this(1000L);
   }

   public InventoryGridHelper(long inputLastInventoryUpdateMillis) {
      this.lastInventoryUpdateMillis = inputLastInventoryUpdateMillis;
   }

   public void updateSlots() {
      if (!this.hasSelectedSlot) {
         SprintModule.pauseSprint(this.lastInventoryUpdateMillis);
         this.hasSelectedSlot = true;
      }
   }

   public void clearGrid() {
      if (this.hasSelectedSlot) {
         this.hasSelectedSlot = false;
         SprintModule.resumeSprint();
      }
   }

   public boolean isHasSelectedSlot() {
      return this.hasSelectedSlot;
   }
}
