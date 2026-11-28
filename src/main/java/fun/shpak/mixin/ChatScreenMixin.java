package fun.shpak.mixin;

import fun.shpak.core.Shpak;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.util.render.DraggableElement;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.util.system.InterfaceElementRegistry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
   @Unique
   private boolean shpak$leftPressed;

   @Inject(method = "mouseClicked(DDI)Z", at = @At("HEAD"), cancellable = true)
   private void onMouseClicked(double amount, double inputAmount, int index, CallbackInfoReturnable<Boolean> callback) {
      if (InterfaceModule.interfaceModule.isEnabled() && InterfaceModule.interfaceModule.getHudOverlay().onMouseClicked(amount, inputAmount, index)) {
         callback.setReturnValue(true);
      } else {
         for (DraggableElement draggableElement : InterfaceElementRegistry.draggableElementMap.values()) {
            if (!(draggableElement.getModule() instanceof InterfaceModule) && draggableElement.getModule().isEnabled() && draggableElement.mouseClicked(amount, inputAmount, index)) {
               callback.setReturnValue(true);
               return;
            }
         }
      }
   }

   @Inject(method = "mouseScrolled(DDDD)Z", at = @At("HEAD"), cancellable = true)
   private void onMouseScrolled(double amount, double inputAmount, double firstAmount, double secondAmount, CallbackInfoReturnable<Boolean> callback) {
      if (InterfaceModule.interfaceModule.isEnabled() && InterfaceModule.interfaceModule.getHudOverlay().handleMouseScroll(amount, inputAmount, secondAmount)) {
         callback.setReturnValue(true);
      }
   }

   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("HEAD"))
   private void onRender(DrawContext drawContext, int index, int inputIndex, float amount, CallbackInfo callback) {
      MinecraftClient instance = MinecraftClient.getInstance();
      Window window = instance.getWindow();
      boolean shpakLeftPressed = GLFW.glfwGetMouseButton(instance.getWindow().getHandle(), 0) == 1;
      if (this.shpak$leftPressed && !shpakLeftPressed) {
         for (DraggableElement draggableElement : InterfaceElementRegistry.draggableElementMap.values()) {
            draggableElement.onElementClick(0);
         }
      }

      this.shpak$leftPressed = shpakLeftPressed;

      for (DraggableElement firstDraggableElement : InterfaceElementRegistry.draggableElementMap.values()) {
         if (!(firstDraggableElement.getModule() instanceof InterfaceModule) && firstDraggableElement.getModule().isEnabled()) {
            firstDraggableElement.renderDraggableOverlay(index, inputIndex, window, drawContext.getMatrices());
         }
      }
   }

   @Inject(method = "removed()V", at = @At("HEAD"))
   private void onRemoved(CallbackInfo callback) {
      this.shpak$leftPressed = false;
      InterfaceModule.interfaceModule.getHudOverlay().finishDrag();

      for (DraggableElement draggableElement : InterfaceElementRegistry.draggableElementMap.values()) {
         draggableElement.onElementClick(0);
      }

      CompletableFuture.runAsync(() -> {
         try {
            if (Shpak.INSTANCE != null && Shpak.INSTANCE.configManager != null) {
               Shpak.INSTANCE.configManager.saveConfig();
            }
         } catch (Exception exception) {
            ClientLogger.logWarn("Конфиг не сохранён при закрытии чата", exception);
         }
      });
   }
}
