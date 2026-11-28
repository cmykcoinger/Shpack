package fun.shpak.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

public interface IMinecraft {
   MinecraftClient mc = MinecraftClient.getInstance();

   static Window getWindow() {
      return mc.getWindow();
   }
}
