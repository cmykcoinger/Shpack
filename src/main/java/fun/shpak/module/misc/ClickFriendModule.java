package fun.shpak.module.misc;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.friend.FriendStorage;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.entity.player.PlayerEntity;

public class ClickFriendModule extends Module {
   public static final ClickFriendModule INSTANCE = new ClickFriendModule();
   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Кнопка взаимодействия", -1);

   public ClickFriendModule() {
      super("ClickFriend", "Одной кнопкой добавляет игрока под прицелом в друзья", Category.MISC);
      this.addSettings(this.keybindSetting);
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (event.getKeyCode() == this.keybindSetting.getKeyCode()) {
         if (IMinecraft.mc.player != null && IMinecraft.mc.currentScreen == null) {
            if (IMinecraft.mc.targetedEntity instanceof PlayerEntity player && player != IMinecraft.mc.player) {
               String gameProfile = player.getGameProfile().getName();
               if (gameProfile != null && !gameProfile.isEmpty()) {
                  fun.shpak.friend.FriendStorage friendStorage = Shpak.INSTANCE.friendStorage;
                  if (friendStorage.isFriend(gameProfile)) {
                     friendStorage.remove(gameProfile);
                     ChatUtil.sendMessage(gameProfile + " убран из друзей");
                  } else {
                     friendStorage.add(gameProfile);
                     ChatUtil.sendMessage(gameProfile + " добавлен в друзья");
                  }
               }
            }
         }
      }
   }
}
