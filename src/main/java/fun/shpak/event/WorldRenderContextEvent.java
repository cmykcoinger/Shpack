package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import lombok.Generated;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class WorldRenderContextEvent extends fun.shpak.event.CancellableEvent {
   public final WorldRenderer worldRenderer;
   public final MatrixStack matrices;
   public final Matrix4f projectionMatrix;
   public final Camera camera;
   public final float tickDelta;
   public final long frameStartNanos;

   @Generated
   public WorldRenderer getWorldRenderer() {
      return this.worldRenderer;
   }

   @Generated
   public MatrixStack getMatrices() {
      return this.matrices;
   }

   @Generated
   public Matrix4f getProjectionMatrix() {
      return this.projectionMatrix;
   }

   @Generated
   public Camera getCamera() {
      return this.camera;
   }

   @Generated
   public float getTickDelta() {
      return this.tickDelta;
   }

   @Generated
   public long getFrameStartNanos() {
      return this.frameStartNanos;
   }

   @Generated
   public WorldRenderContextEvent(WorldRenderer inputWorldRenderer, MatrixStack inputMatrices, Matrix4f inputProjectionMatrix, Camera inputCamera, float inputTickDelta, long inputFrameStartNanos) {
      this.worldRenderer = inputWorldRenderer;
      this.matrices = inputMatrices;
      this.projectionMatrix = inputProjectionMatrix;
      this.camera = inputCamera;
      this.tickDelta = inputTickDelta;
      this.frameStartNanos = inputFrameStartNanos;
   }
}
