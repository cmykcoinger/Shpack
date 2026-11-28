package fun.shpak.module.misc;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.setting.TextSetting;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;

public class AutoMessageModule extends Module {
   public static final AutoMessageModule INSTANCE = new AutoMessageModule();
   public static final Pattern REWARD_MESSAGE_PATTERN = Pattern.compile("\\[\\$] Вы подобрали \\$\\d+ игрока (.+)");
   public static final Pattern DEATH_MESSAGE_PATTERN = Pattern.compile("Игрок\\s+(.+?)\\s+был\\s+уби[тл]\\s+игроком\\s+(.+?)[\\s.!]*$");
   public static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{1,16}$");

   public final fun.shpak.setting.TextSetting textInput = new fun.shpak.setting.TextSetting("Текст сообщения", "ez", 64);
   public String lastVictimName;
   public long lastMessageMillis;

   public AutoMessageModule() {
      super("AutoMessage", "Пишет в личку игроку, которого вы убили или чьи деньги подобрали", Category.MISC);
      this.addSettings(this.textInput);
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getDirection() == EventPacket.Direction.RECEIVE) {
            if (event.getPacket() instanceof GameMessageS2CPacket gameMessageS2CPacket && !gameMessageS2CPacket.overlay()) {
               String computedText = this.findDefeatedUsername(gameMessageS2CPacket.content().getString().trim());
               String value = this.textInput.getValue().trim();
               if (computedText != null && !value.isEmpty()) {
                  long computedTimer = System.currentTimeMillis();
                  if (!computedText.equalsIgnoreCase(this.lastVictimName) || computedTimer - this.lastMessageMillis >= 10000L) {
                     this.lastVictimName = computedText;
                     this.lastMessageMillis = computedTimer;
                     IMinecraft.mc.execute(() -> {
                        if (IMinecraft.mc.player != null && IMinecraft.mc.player.networkHandler != null) {
                           IMinecraft.mc.player.networkHandler.sendChatCommand("m " + computedText + " " + value);
                        }
                     });
                  }
               }
            }
         }
      }
   }

   public static String extractUsername(String text) {
      Matcher matcher = USERNAME_PATTERN.matcher(text.trim());
      return matcher.find() ? matcher.group() : null;
   }

   public String findDefeatedUsername(String inputText) {
      Matcher matcher = REWARD_MESSAGE_PATTERN.matcher(inputText);
      if (matcher.find()) {
         return extractUsername(matcher.group(1));
      }

      Matcher computedMatcher = DEATH_MESSAGE_PATTERN.matcher(inputText);
      return computedMatcher.find() && IMinecraft.mc.player.getGameProfile().getName().equalsIgnoreCase(extractUsername(computedMatcher.group(2))) ? extractUsername(computedMatcher.group(1)) : null;
   }
}
