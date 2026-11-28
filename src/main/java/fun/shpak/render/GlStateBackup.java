package fun.shpak.render;

import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class GlStateBackup implements AutoCloseable {
   public static final int[] CAPABILITIES = new int[]{2929, 3042, 3089, 2884, 36281, 35977};
   public final int savedProgram = GL11.glGetInteger(35725);
   public final int savedVao = GL11.glGetInteger(34229);
   public final int savedArrayBuffer = GL11.glGetInteger(34964);
   public final int savedActiveTexture = GL11.glGetInteger(34016);
   public final int savedDrawFramebuffer = GL11.glGetInteger(36006);
   public final int savedReadFramebuffer = GL11.glGetInteger(36010);
   public final int[] savedViewport = new int[4];
   public final int[] savedTextures = new int[3];
   public final int[] savedSamplers = new int[3];
   public final boolean savedDepthMask = GL11.glGetBoolean(2930);
   public final boolean[] savedCapabilities = new boolean[CAPABILITIES.length];
   public final ByteBuffer savedColorMask = ByteBuffer.allocateDirect(16);

   public GlStateBackup() {
      GL11.glGetIntegerv(2978, this.savedViewport);
      GL11.glGetBooleanv(3107, this.savedColorMask);

      for (int index = 0; index < 3; index++) {
         GL13.glActiveTexture(33984 + index);
         this.savedTextures[index] = GL11.glGetInteger(32873);
         this.savedSamplers[index] = GL11.glGetInteger(35097);
         GL33.glBindSampler(index, 0);
      }

      for (int computedIndex = 0; computedIndex < CAPABILITIES.length; computedIndex++) {
         this.savedCapabilities[computedIndex] = GL11.glIsEnabled(CAPABILITIES[computedIndex]);
         GL11.glDisable(CAPABILITIES[computedIndex]);
      }

      GL11.glDepthMask(false);
      GL11.glColorMask(true, true, true, true);
   }

   @Override
   public void close() {
      for (int index = 0; index < CAPABILITIES.length; index++) {
         if (this.savedCapabilities[index]) {
            GL11.glEnable(CAPABILITIES[index]);
         } else {
            GL11.glDisable(CAPABILITIES[index]);
         }
      }

      GL11.glDepthMask(this.savedDepthMask);
      GL11.glColorMask(this.savedColorMask.get(0) != 0, this.savedColorMask.get(1) != 0, this.savedColorMask.get(2) != 0, this.savedColorMask.get(3) != 0);

      for (int computedIndex = 0; computedIndex < 3; computedIndex++) {
         GL13.glActiveTexture(33984 + computedIndex);
         GL11.glBindTexture(3553, this.savedTextures[computedIndex]);
         GL33.glBindSampler(computedIndex, this.savedSamplers[computedIndex]);
      }

      GL13.glActiveTexture(this.savedActiveTexture);
      GL20.glUseProgram(this.savedProgram);
      GL30.glBindVertexArray(this.savedVao);
      GL15.glBindBuffer(34962, this.savedArrayBuffer);
      GL30.glBindFramebuffer(36009, this.savedDrawFramebuffer);
      GL30.glBindFramebuffer(36008, this.savedReadFramebuffer);
      GL11.glViewport(this.savedViewport[0], this.savedViewport[1], this.savedViewport[2], this.savedViewport[3]);
   }
}
