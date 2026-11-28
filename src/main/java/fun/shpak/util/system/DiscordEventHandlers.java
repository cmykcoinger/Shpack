package fun.shpak.util.system;

import java.util.Arrays;
import java.util.List;

public class DiscordEventHandlers {
   public DiscordReadyCallback disconnected;
   public DiscordJoinCallback joinRequest;
   public DiscordJoinRequestCallback spectateGame;
   public DiscordSpectateCallback ready;
   public DiscordDisconnectedCallback errored;
   public DiscordErrorCallback joinGame;

   public List<String> getFieldOrder() {
      return Arrays.asList("ready", "disconnected", "errored", "joinGame", "spectateGame", "joinRequest");
   }
}
