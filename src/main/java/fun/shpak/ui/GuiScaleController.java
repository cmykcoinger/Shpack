package fun.shpak.ui;
import fun.shpak.util.render.*;

import fun.shpak.module.render.ClickGuiModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class GuiScaleController {
   public static float referenceWidth = 960.0F;

   public static float getRefreshRate() {
      MinecraftClient instance = MinecraftClient.getInstance();
      return (float)(instance.mouse.getY() / Math.max(1, instance.getWindow().getHeight()) * getRefreshAlpha());
   }

   public static void updateGuiScale() {
      float amount = 96000.0F;
      long timestamp = GLFW.glfwGetPrimaryMonitor();
      GLFWVidMode glfwvidMode = timestamp != 0L ? GLFW.glfwGetVideoMode(timestamp) : null;
      int instance = glfwvidMode != null ? glfwvidMode.width() : MinecraftClient.getInstance().getWindow().getWidth();
      int computedInstance = glfwvidMode != null ? glfwvidMode.height() : MinecraftClient.getInstance().getWindow().getHeight();
      if (instance > 0 && computedInstance > 0 && (instance > 1920 || computedInstance > 1080)) {
         amount = instance / 2.0F * 100.0F;
      }

      referenceWidth = amount / ClickGuiModule.clickGuiModule.getGuiScaleSetting().getValue();
   }

   public static void applyGuiScale() {
      Render2D.setRenderScale(0.0F, 0.0F, getPixelScale());
   }

   public static float getRefreshAlpha() {
      Window window = MinecraftClient.getInstance().getWindow();
      return window.getFramebufferHeight() * referenceWidth / Math.max(1.0F, window.getFramebufferWidth());
   }

   public static float getAlpha() {
      return referenceWidth;
   }

   public static float getSpeed() {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      return (float)(minecraftClient.mouse.getX() / Math.max(1, minecraftClient.getWindow().getWidth()) * referenceWidth);
   }

   public static float getPixelScale() {
      return MinecraftClient.getInstance().getWindow().getFramebufferWidth() / (2.0F * referenceWidth);
   }

   public static float getLogicalScale() {
      return MinecraftClient.getInstance().getWindow().getFramebufferWidth() / referenceWidth;
   }
}
