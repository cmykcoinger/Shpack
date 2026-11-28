package fun.shpak.util.system;

import java.util.Arrays;
import java.util.List;

public class DiscordUser {
   public String userId;
   public String username;
   @Deprecated
   public String discriminator;
   public String avatar;

   public List<String> getFieldOrder() {
      return Arrays.asList("userId", "username", "discriminator", "avatar");
   }
}
