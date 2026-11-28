package fun.shpak.render;

import org.joml.Matrix4f;

public final class AtmosphereRenderContext {
   public int colorTextureId;
   public int depthTextureId;
   public int framebufferId;
   public int framebufferWidth;
   public int framebufferHeight;
   public final Matrix4f inverseViewProjection = new Matrix4f();
   public float cameraX;
   public float cameraY;
   public float cameraZ;
   public float groundY;
   public float verticalFovRadians;
   public float viewDistance;
   public double elapsedSeconds;
   public long worldTime;
}
