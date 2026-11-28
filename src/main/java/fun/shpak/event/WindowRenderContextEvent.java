package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import lombok.Generated;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class WindowRenderContextEvent extends fun.shpak.event.CancellableEvent {
   public final Window window;
   public final float tickDelta;
   public final Matrix4f projectionMatrix;
   public final MatrixStack matrices;

   @Generated
   public Window getWindow() {
      return this.window;
   }

   @Generated
   public float getTickDelta() {
      return this.tickDelta;
   }

   @Generated
   public Matrix4f getProjectionMatrix() {
      return this.projectionMatrix;
   }

   @Generated
   public MatrixStack getMatrices() {
      return this.matrices;
   }

   @Generated
   public WindowRenderContextEvent(Window inputWindow, float inputTickDelta, Matrix4f inputProjectionMatrix, MatrixStack inputMatrices) {
      this.window = inputWindow;
      this.tickDelta = inputTickDelta;
      this.projectionMatrix = inputProjectionMatrix;
      this.matrices = inputMatrices;
   }
}
