package fun.shpak.core;
import fun.shpak.util.system.*;

import net.minecraft.client.MinecraftClient;

public class UserProfile {
   public final String username;
   public final int userId;
   public final String role;
   public final String profileDescription;
   public final String accountIdentifier;

   public UserProfile(String inputUsername, int count, String name, String desc, String text) {
      this.username = inputUsername;
      this.userId = count;
      this.role = name;
      this.profileDescription = desc;
      this.accountIdentifier = text;
   }

   public String getUsername() {
      return this.username;
   }

   public String getDescription() {
      return this.profileDescription;
   }

   public int getUserId() {
      return this.userId;
   }

   public static fun.shpak.core.UserProfile fromMinecraftSession() {
      var session = MinecraftClient.getInstance().getSession();
      return new fun.shpak.core.UserProfile(session.getUsername(), 0, "", "", session.getUuidOrNull() == null ? "" : session.getUuidOrNull().toString());
   }

   public String getRole() {
      return this.role;
   }

   public String getAccountIdentifier() {
      return this.accountIdentifier;
   }
}
