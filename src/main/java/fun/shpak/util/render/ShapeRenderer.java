package fun.shpak.util.render;

import fun.shpak.render.ShaderRegistry;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

public abstract class ShapeRenderer {
   public final String shaderName;
   public final String name;
   public final int maxElements;
   public final int elementSizeBytes;
   public ShapeRenderer.BufferEntry currentBuffer;

   public ShapeRenderer(String inputShaderName, String name, int maxElements, int elementSizeBytes) {
      this.shaderName = inputShaderName;
      this.name = name;
      this.maxElements = maxElements;
      this.elementSizeBytes = elementSizeBytes;
   }

   public final void submitElement() {
      ShapeRenderer.BufferEntry computedCurrentBuffer = this.currentBuffer;
      computedCurrentBuffer.elementCount++;
      if (computedCurrentBuffer.elementCount == 1) {
         Render2D.addRenderTask(this.getVertexCount(), () -> {
            computedCurrentBuffer.byteBuffer.flip();

            try {
               ShaderRegistry.uploadBufferData(this.shaderName, this.name, computedCurrentBuffer.byteBuffer, 0, true, computedCurrentBuffer.elementCount * 6);
            } finally {
               if (this.currentBuffer == computedCurrentBuffer) {
                  this.currentBuffer = null;
               }
            }
         });
      }
   }

   public abstract int getVertexCount();

   public final ByteBuffer getByteBuffer() {
      if (this.currentBuffer == null || this.currentBuffer.elementCount >= this.maxElements) {
         this.currentBuffer = new ShapeRenderer.BufferEntry(Render2D.acquireByteBuffer(16 + this.maxElements * this.elementSizeBytes));
         Window window = MinecraftClient.getInstance().getWindow();
         this.currentBuffer.byteBuffer.putFloat(window.getFramebufferWidth() / 2.0F).putFloat(window.getFramebufferHeight() / 2.0F).putFloat(2.0F).putFloat(0.0F);
      }

      return this.currentBuffer.byteBuffer;
   }

   public static final class BufferEntry {
      public final ByteBuffer byteBuffer;
      public int elementCount;

      public BufferEntry(ByteBuffer buffer) {
         this.byteBuffer = buffer;
      }
   }
}
