package fun.shpak.module.misc;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import java.util.Locale;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;

public class AutoAcceptModule extends Module {
   public static final AutoAcceptModule INSTANCE = new AutoAcceptModule();
   public final BooleanSetting onlyFriendsSetting = new BooleanSetting("Только друзья", false);

   public AutoAcceptModule() {
      super("AutoAccept", "Автоматически принимает телепорт", Category.MISC);
      this.addSettings(this.onlyFriendsSetting);
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getDirection() == EventPacket.Direction.RECEIVE) {
            if (event.getPacket() instanceof GameMessageS2CPacket gameMessageS2CPacket) {
               String string = gameMessageS2CPacket.content().getString().toLowerCase(Locale.ROOT);
               if (string.contains("телепортироваться") || string.contains("has requested teleport") || string.contains("просит к вам телепортироваться")) {
                  if (this.onlyFriendsSetting.get()) {
                     byte byteValue = 0;
                     if (Shpak.INSTANCE.friendStorage != null) {
                        for (String text : Shpak.INSTANCE.friendStorage.getFriendNames()) {
                           if (string.contains(text.toLowerCase(Locale.ROOT))) {
                              byteValue = 1;
                              break;
                           }
                        }
                     }

                     if (byteValue == 0) {
                        return;
                     }
                  }

                  IMinecraft.mc.player.networkHandler.sendChatCommand("tpaccept");
               }
            }
         }
      }
   }
}
