package fun.shpak.rpc;
import fun.shpak.core.Shpak;

import fun.shpak.rpc.DiscordCallbackThread;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.DiscordRichPresence;
import fun.shpak.util.system.ClientLogger;

public class DiscordRPC implements IMinecraft {
   public fun.shpak.rpc.DiscordCallbackThread callbackThread;
   public long startTimeSeconds;
   public volatile boolean rpcConnected;
   public String[] rpcDetails;
   public int presenceState;
   public String websiteUrl;
   public String telegramUrl;
   public String discordUrl = "";
   public static DiscordRichPresence discordPresence = new DiscordRichPresence();
   public static fun.shpak.util.system.DiscordRPC discordRPC = fun.shpak.util.system.DiscordRPC.INSTANCE;

   public void shutdown() {
      this.rpcConnected = false;
      fun.shpak.util.system.DiscordRPC.INSTANCE.Discord_Shutdown();
      if (this.callbackThread != null) {
         this.callbackThread.interrupt();
      }
   }

   public void initializePresence() {
      this.callbackThread = new fun.shpak.rpc.DiscordCallbackThread(this);
      this.startTimeSeconds = 1519842265567072357L;
      this.rpcConnected = true;
      this.rpcDetails = new String[]{
         "https://media4.giphy.com/media/v1.Y2lkPTc5MGI3NjExaDNhbjlrampwdzFoeTcyaGcyb3VxZHB6aXRwcHlidTVtMHh0NWFybiZlcD12MV9pbnRlcm5hbF9naWZfYnlfaWQmY3Q9Zw/iBleSKZ4Np4v8s3PNq/giphy.gif"
      };
      this.presenceState = 0;
      this.websiteUrl = "https://t.me/readysrs";
      this.telegramUrl = "https://t.me/readysrs";
   }

   public String nextPresenceImage() {
      if (this.rpcDetails != null && this.rpcDetails.length != 0) {
         String result = this.rpcDetails[this.presenceState];
         this.presenceState = (this.presenceState + 1) % this.rpcDetails.length;
         return result;
      } else {
         return null;
      }
   }

   public DiscordRPC initialize() {
      this.connect();
      return this;
   }

   public void connect() {
      if (this.rpcConnected) return;
      String applicationId = System.getProperty("shpak.discord.applicationId", "");
      if (!applicationId.matches("[0-9]{17,20}")) {
         ClientLogger.logInfo("Discord Rich Presence requires -Dshpak.discord.applicationId=<application ID>");
         return;
      }
      this.initializePresence();
      this.startTimeSeconds = java.time.Instant.now().getEpochSecond();
      discordPresence.startTimestamp = this.startTimeSeconds;
      discordRPC.Discord_Initialize(applicationId, null, false, null);
      this.callbackThread.setDaemon(true);
      this.callbackThread.start();
      Thread presenceThread = new Thread(this::runRpcLoop, "Discord-Presence");
      presenceThread.setDaemon(true);
      presenceThread.start();
   }

   public String getBuyUrl() {
      return this.websiteUrl;
   }

   public String getDiscordUrl() {
      return this.discordUrl;
   }

   public String[] getRpcDetails() {
      return this.rpcDetails;
   }

   public long getStartTime() {
      return this.startTimeSeconds;
   }

   public fun.shpak.rpc.DiscordCallbackThread getCallbackThread() {
      return this.callbackThread;
   }

   public String getTelegramUrl() {
      return this.telegramUrl;
   }

   public boolean isRpcConnected() {
      return this.rpcConnected;
   }

   public int getPresenceState() {
      return this.presenceState;
   }

   // Restored complete synthetic method from recovered dump bytecode.
   public void runRpcLoop() {
      while (this.rpcConnected) {
         try {
            discordPresence.details = "Name » " + Shpak.INSTANCE.getUserProfile().getUsername();
            discordPresence.state = "Minecraft 1.21.4";
            discordPresence.largeImageKey = this.nextPresenceImage();
            discordPresence.button_label_1 = "Купить";
            discordPresence.button_url_1 = this.websiteUrl;
            discordPresence.button_label_2 = "Телеграмм";
            discordPresence.button_url_2 = this.telegramUrl;
            fun.shpak.util.system.DiscordRPC.INSTANCE.Discord_UpdatePresence(discordPresence);
            Thread.sleep(4000L);
         } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }
}
