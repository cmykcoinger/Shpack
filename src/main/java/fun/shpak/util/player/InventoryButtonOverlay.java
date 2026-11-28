package fun.shpak.util.player;

import fun.shpak.util.IMinecraft;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

public final class InventoryButtonOverlay implements IMinecraft {
   public static volatile boolean buttonHovered;

   public static void renderButton() {
      if (!buttonHovered && IMinecraft.mc.player != null) {
         buttonHovered = true;
         Thread thread = new Thread(() -> {
            try {
               for (int index = 5; index <= 45; index++) {
                  int computedIndex = index;
                  boolean[] booleanValues = new boolean[]{false};
                  IMinecraft.mc.submit(() -> {
                     if (IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
                        PlayerScreenHandler playerScreenHandler = IMinecraft.mc.player.playerScreenHandler;
                        if (!playerScreenHandler.getSlot(computedIndex).getStack().isEmpty()) {
                           IMinecraft.mc.interactionManager.clickSlot(playerScreenHandler.syncId, computedIndex, 1, SlotActionType.THROW, IMinecraft.mc.player);
                           booleanValues[0] = true;
                        }
                     }
                  }).join();
                  if (IMinecraft.mc.player == null) {
                     return;
                  }

                  if (booleanValues[0]) {
                     Thread.sleep(5L);
                  }
               }
            } catch (InterruptedException exception) {
               Thread.currentThread().interrupt();
            } finally {
               buttonHovered = false;
            }
         }, "readysrs-DropAll");
         thread.setDaemon(true);
         thread.start();
      }
   }

   public static void updateButtonPosition() {
      ScreenEvents.AFTER_INIT
         .register(
            (AfterInit)(client, screen, index, inputIndex) -> {
               if (screen instanceof InventoryScreen) {
                  int computedIndex = (index - 176) / 2;
                  int firstIndex = (inputIndex - 166) / 2;
                  Screens.getButtons(screen)
                     .add(ButtonWidget.builder(Text.literal("Выкинуть все"), buttonWidget -> renderButton()).dimensions(computedIndex + 38, firstIndex - 24, 100, 20).build());
               }
            }
         );
   }
}
