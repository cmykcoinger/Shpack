package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.mixin.IMinecraftClientAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class FastExpModule extends Module {
   public static final FastExpModule INSTANCE = new FastExpModule();

   public FastExpModule() {
      super("FastExp", "Позволяет бросать пузырьки опыта без задержки", Category.PLAYER);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null) {
         ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
         if (mainHandStack.isOf(Items.EXPERIENCE_BOTTLE)) {
            ((IMinecraftClientAccessor)IMinecraft.mc).setItemUseCooldown(0);
         }
      }
   }
}
