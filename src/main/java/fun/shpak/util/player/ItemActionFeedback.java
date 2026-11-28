package fun.shpak.util.player;

import net.minecraft.item.ItemStack;

public interface ItemActionFeedback {
   default void missing() {
   }

   default void used(ItemStack itemStack) {
   }

   default void cooling() {
   }

   default void noSpace() {
      this.missing();
   }
}
