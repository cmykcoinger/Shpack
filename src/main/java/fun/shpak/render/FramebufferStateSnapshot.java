package fun.shpak.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class FramebufferStateSnapshot implements AutoCloseable {
   public final int drawFramebuffer = GL11.glGetInteger(36006);
   public final int readFramebuffer = GL11.glGetInteger(36010);
   public final int[] viewport = new int[4];
   public final boolean scissorEnabled = GL11.glIsEnabled(3089);

   public FramebufferStateSnapshot() {
      GL11.glGetIntegerv(2978, this.viewport);
   }

   @Override
   public void close() {
      GL30.glBindFramebuffer(36009, this.drawFramebuffer);
      GL30.glBindFramebuffer(36008, this.readFramebuffer);
      GL11.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
      if (this.scissorEnabled) {
         GL11.glEnable(3089);
      } else {
         GL11.glDisable(3089);
      }
   }
}
