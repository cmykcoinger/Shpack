package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.PhrasesManager;
import fun.shpak.setting.TextSetting;
import java.util.List;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;

public class AutoAuthModule extends Module {
   public static final AutoAuthModule INSTANCE = new AutoAuthModule();
   public final fun.shpak.setting.TextSetting textInput = new fun.shpak.setting.TextSetting("Пароль регистрации", "");
   public final fun.shpak.setting.TextSetting textInput2 = new fun.shpak.setting.TextSetting("Пароль авторизации", "");
   public String authCommand;

   public AutoAuthModule() {
      super("AutoAuth", "Автоматически вводит пароль при авторизации и регистрации", Category.PLAYER);
      this.addSettings(this.textInput2, this.textInput);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (this.authCommand != null && IMinecraft.mc.player != null && IMinecraft.mc.player.networkHandler != null) {
         IMinecraft.mc.player.networkHandler.sendChatCommand(this.authCommand);
         this.authCommand = null;
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE) {
         if (event.getPacket() instanceof GameMessageS2CPacket gameMessageS2CPacket) {
            String text = gameMessageS2CPacket.content().getString();
            if (!this.textInput.getValue().isEmpty() && this.isEmpty(text, PhrasesManager.AUTH_COMMANDS)) {
               this.authCommand = "reg " + this.textInput.getValue();
            }

            if (!this.textInput2.getValue().isEmpty() && this.isEmpty(text, PhrasesManager.AUTH_PROMPT_MARKERS)) {
               this.authCommand = "login " + this.textInput2.getValue();
            }
         }
      }
   }

   public boolean isEmpty(String text, List<String> entries) {
      for (String firstText : entries) {
         if (text.contains(firstText)) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void onDisable() {
      this.authCommand = null;
      super.onDisable();
   }
}
