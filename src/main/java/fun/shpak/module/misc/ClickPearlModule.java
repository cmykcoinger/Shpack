package fun.shpak.module.misc;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemActionTask;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.item.Items;

public class ClickPearlModule extends Module {
   public static final ClickPearlModule INSTANCE = new ClickPearlModule();
   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Кнопка", -1);

   public ClickPearlModule() {
      super("ClickPearl", "Кидает перку по внутреннему бинду", Category.MISC);
      this.addSettings(this.keybindSetting);
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.currentScreen == null && IMinecraft.mc.player != null && !ItemUsageManager.isBusy()) {
         if (event.getKeyCode() == this.keybindSetting.getKeyCode()) {
            ItemUsageManager.useItem(
               ItemActionTask.of("ClickPearl", itemStack -> itemStack != null && !itemStack.isEmpty() && itemStack.isOf(Items.ENDER_PEARL), null)
                  .searchBundle(true)
                  .bypassMove(true)
                  .cooldownMs(150L)
            );
         }
      }
   }
}
