package fun.shpak.util.system;

import net.minecraft.client.MinecraftClient;

public interface GuiComponent {
   MinecraftClient CLIENT = MinecraftClient.getInstance();

   default void render(float amount, float inputAmount, float firstAmount) {
   }

   default void charTyped(char character, int index) {
   }

   default void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
   }

   default void mouseClicked(float amount, float inputAmount, int index) {
   }

   default boolean mouseScrolled(double amount, double inputAmount, int index, double firstAmount, double secondAmount) {
      return false;
   }

   default void mouseReleased(float amount, float inputAmount, int index) {
   }
}
