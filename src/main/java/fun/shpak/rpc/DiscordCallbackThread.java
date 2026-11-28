package fun.shpak.rpc;

import fun.shpak.rpc.DiscordRPC;

public class DiscordCallbackThread extends Thread {
   public final fun.shpak.rpc.DiscordRPC rpc;
   public DiscordCallbackThread(DiscordRPC thisValue) {
      this.rpc = thisValue;
   }

   @Override
   public void run() {
      this.setName("Discord-RPC");

      try {
         while (this.rpc.rpcConnected) {
            fun.shpak.util.system.DiscordRPC.INSTANCE.Discord_RunCallbacks();
            Thread.sleep(15000L);
         }
      } catch (Exception exception) {
         this.rpc.shutdown();
      }

      super.run();
   }
}
