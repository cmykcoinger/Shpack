package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class EventRender3D extends fun.shpak.event.CancellableEvent {
   public final MatrixStack matrices;
   public final Matrix4f positionMatrix;
   public final Matrix4f projectionMatrix;
   public final Camera camera;
   public final float tickDelta;

   public EventRender3D(MatrixStack matrixStack, Matrix4f matrix4f, Matrix4f matrix4f2, Camera camera, float inputTickDelta) {
      this.matrices = matrixStack;
      this.positionMatrix = matrix4f;
      this.projectionMatrix = matrix4f2;
      this.camera = camera;
      this.tickDelta = inputTickDelta;
   }

   public Camera getCamera() {
      return this.camera;
   }

   public MatrixStack getMatrices() {
      return this.matrices;
   }

   public Matrix4f getPositionMatrix() {
      return this.positionMatrix;
   }

   public Matrix4f getProjectionMatrix() {
      return this.projectionMatrix;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }
}
