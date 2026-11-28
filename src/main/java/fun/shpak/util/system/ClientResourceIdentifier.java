package fun.shpak.util.system;

import net.minecraft.util.Identifier;

public final class ClientResourceIdentifier {

   public static Identifier getIdentifier(String text) {
      return Identifier.of("shpak", text);
   }
}
