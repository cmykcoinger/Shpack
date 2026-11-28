package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;

public class AutoToolModule extends Module {
   public static final AutoToolModule INSTANCE = new AutoToolModule();
   public int previousToolSlot = -1;

   public AutoToolModule() {
      super("AutoTool", "При копании берет лучший предмет", Category.PLAYER);
   }

   public int findToolForTargetBlock() {
      if (IMinecraft.mc.crosshairTarget instanceof BlockHitResult blockHit) {
         BlockState blockState = IMinecraft.mc.world.getBlockState(blockHit.getBlockPos());
         return this.findBestToolSlot(blockState);
      } else {
         return -1;
      }
   }

   public int findBestToolSlot(BlockState blockState) {
      int bestToolSlot = -1;
      float amount = 1.0F;

      for (int index = 0; index < 9; index++) {
         float inventory = IMinecraft.mc.player.getInventory().getStack(index).getMiningSpeedMultiplier(blockState);
         if (inventory > amount) {
            amount = inventory;
            bestToolSlot = index;
         }
      }

      return bestToolSlot;
   }

   public void selectHotbarSlot(int index) {
      if (index >= 0 && index <= 8) {
         if (IMinecraft.mc.player.getInventory().selectedSlot != index) {
            IMinecraft.mc.player.getInventory().selectedSlot = index;
         }
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && IMinecraft.mc.interactionManager != null && !IMinecraft.mc.player.isCreative()) {
         if (IMinecraft.mc.interactionManager.isBreakingBlock()) {
            if (this.previousToolSlot == -1) {
               this.previousToolSlot = IMinecraft.mc.player.getInventory().selectedSlot;
            }

            int index = this.findToolForTargetBlock();
            if (index != -1) {
               this.selectHotbarSlot(index);
            }
         } else if (this.previousToolSlot != -1) {
            this.selectHotbarSlot(this.previousToolSlot);
            this.previousToolSlot = -1;
         }
      } else {
         this.previousToolSlot = -1;
      }
   }

   @Override
   public void onDisable() {
      this.previousToolSlot = -1;
      super.onDisable();
   }
}
