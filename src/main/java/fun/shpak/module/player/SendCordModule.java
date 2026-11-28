package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.setting.KeybindSetting;

public class SendCordModule extends Module {
   public static final SendCordModule INSTANCE = new SendCordModule();
   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Бинд", -1);

   public SendCordModule() {
      super("SendCord", "Отправляет координаты в глобальный чат", Category.PLAYER);
      this.addSettings(this.keybindSetting);
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.getNetworkHandler() != null && IMinecraft.mc.currentScreen == null) {
         if (event.getKeyCode() == this.keybindSetting.getKeyCode()) {
            int blockX = IMinecraft.mc.player.getBlockX();
            int blockY = IMinecraft.mc.player.getBlockY();
            int blockZ = IMinecraft.mc.player.getBlockZ();
            IMinecraft.mc.getNetworkHandler().sendChatMessage("! " + blockX + " " + blockY + " " + blockZ);
         }
      }
   }
}
