package fun.shpak.rpc;

public enum DiscordJoinReply {
   NO(0),
   IGNORE(2),
   YES(1);

   public final int reply;

   private DiscordJoinReply(int inputReply) {
      this.reply = inputReply;
   }

   public static fun.shpak.rpc.DiscordJoinReply[] orderedReplies() {
      return new fun.shpak.rpc.DiscordJoinReply[]{NO, YES, IGNORE};
   }
   public static fun.shpak.rpc.DiscordJoinReply[] declaredReplies() {
      return new fun.shpak.rpc.DiscordJoinReply[]{NO, IGNORE, YES};
   }
}
