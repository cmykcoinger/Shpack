package fun.shpak.mixin;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Icons;
import net.minecraft.client.util.Window;
import net.minecraft.resource.ResourcePack;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWImage.Buffer;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowMixin {
   @Shadow
   @Final
   private long handle;

   @Inject(method = "setIcon(Lnet/minecraft/resource/ResourcePack;Lnet/minecraft/client/util/Icons;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$setIcon(ResourcePack resourcePack, Icons icons, CallbackInfo callback) {
      if (!MinecraftClient.IS_SYSTEM_MAC) {
         int[] intValues = new int[]{16, 32, 48, 128, 256};
         ArrayList<ByteBuffer> entries = new ArrayList<>();
         Buffer buffer = GLFWImage.malloc(intValues.length);

         try {
            int index = 0;

            for (int firstIndex : intValues) {
               try (InputStream resourceAsStream = WindowMixin.class.getResourceAsStream("/assets/shpak/icons/icon_" + firstIndex + ".png")) {
                  if (resourceAsStream != null) {
                     BufferedImage bufferedImage = ImageIO.read(resourceAsStream);
                     int width = bufferedImage.getWidth();
                     int height = bufferedImage.getHeight();
                     ByteBuffer byteBuffer = MemoryUtil.memAlloc(width * height * 4);

                     for (int computedIndex = 0; computedIndex < height; computedIndex++) {
                        for (int secondIndex = 0; secondIndex < width; secondIndex++) {
                           int rgb = bufferedImage.getRGB(secondIndex, computedIndex);
                           byteBuffer.put((byte)(rgb >> 16)).put((byte)(rgb >> 8)).put((byte)rgb).put((byte)(rgb >> 24));
                        }
                     }

                     byteBuffer.flip();
                     entries.add(byteBuffer);
                     buffer.position(index++);
                     buffer.width(width).height(height).pixels(byteBuffer);
                  }
               }
            }

            if (index != 0) {
               ((Buffer)buffer.position(0)).limit(index);
               GLFW.glfwSetWindowIcon(this.handle, buffer);
               callback.cancel();
               return;
            }
         } catch (Exception exception) {
            return;
         } finally {
            buffer.free();
            entries.forEach(MemoryUtil::memFree);
         }
      }
   }
}
