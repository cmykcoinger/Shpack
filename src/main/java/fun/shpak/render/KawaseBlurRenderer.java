package fun.shpak.render;
import fun.shpak.render.RenderStateSnapshot;

import fun.shpak.render.FramebufferStateSnapshot;
import fun.shpak.render.KawaseBlurRenderer.FontRenderEntry;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class KawaseBlurRenderer {
   public final KawaseBlurRenderer.FramebufferHolder pingFramebuffer = new KawaseBlurRenderer.FramebufferHolder();
   public final KawaseBlurRenderer.FramebufferHolder pongFramebuffer = new KawaseBlurRenderer.FramebufferHolder();
   public final KawaseBlurRenderer.FramebufferHolder[] downsampleFramebuffers = new KawaseBlurRenderer.FramebufferHolder[]{
      new KawaseBlurRenderer.FramebufferHolder(), new KawaseBlurRenderer.FramebufferHolder()
   };
   public final KawaseBlurRenderer.FramebufferHolder[] upsampleFramebuffers = new KawaseBlurRenderer.FramebufferHolder[]{
      new KawaseBlurRenderer.FramebufferHolder(), new KawaseBlurRenderer.FramebufferHolder()
   };
   public int blurWidth;
   public int blurHeight;
   public float blurOffset = -1.0F;
   public int width;
   public static final ByteBuffer uniformBuffer = ShaderRegistry.allocateByteBuffer(16);

   public void renderBlurPass(KawaseBlurRenderer.FramebufferHolder holder, String name, int count, int count2, int count3, float amount) {
      holder.initFramebuffers();
      uniformBuffer.clear();
      uniformBuffer.putFloat(count2).putFloat(count3).putFloat(amount).putFloat(0.0F).flip();
      ShaderRegistry.uploadBufferData(name, "KawaseData", uniformBuffer, count, true, 6);
   }

   public int getWidth(int inputWidth, int index, int inputIndex, int firstIndex, float amount) {
      try (
         fun.shpak.render.FramebufferStateSnapshot framebufferStateSnapshot = new fun.shpak.render.FramebufferStateSnapshot();
         fun.shpak.render.RenderStateSnapshot renderStateSnapshot = new fun.shpak.render.RenderStateSnapshot();
      ) {
         GL11.glDisable(3089);
         int computedIndex = index;
         int secondIndex = inputIndex;

         for (int thirdIndex = 0; thirdIndex < firstIndex; thirdIndex++) {
            int viewportWidth = Math.max(1, index >> thirdIndex + 1);
            int viewportHeight = Math.max(1, inputIndex >> thirdIndex + 1);
            this.downsampleFramebuffers[thirdIndex].resize(viewportWidth, viewportHeight);
            this.upsampleFramebuffers[thirdIndex].resize(viewportWidth, viewportHeight);
            this.renderBlurPass(this.downsampleFramebuffers[thirdIndex], "kawase_down", inputWidth, computedIndex, secondIndex, amount);
            inputWidth = this.downsampleFramebuffers[thirdIndex].textureId;
            computedIndex = viewportWidth;
            secondIndex = viewportHeight;
         }

         for (int fourthIndex = firstIndex - 1; fourthIndex >= 0; fourthIndex--) {
            this.renderBlurPass(this.upsampleFramebuffers[fourthIndex], "kawase_up", inputWidth, computedIndex, secondIndex, amount);
            inputWidth = this.upsampleFramebuffers[fourthIndex].textureId;
            computedIndex = this.upsampleFramebuffers[fourthIndex].viewportWidth;
            secondIndex = this.upsampleFramebuffers[fourthIndex].viewportHeight;
         }

         return inputWidth;
      }
   }

   public void captureMainFramebuffer() {
      MinecraftClient instance = MinecraftClient.getInstance();
      this.blurWidth = instance.getWindow().getFramebufferWidth();
      this.blurHeight = instance.getWindow().getFramebufferHeight();
      this.blurOffset = -1.0F;

      try (
         fun.shpak.render.FramebufferStateSnapshot framebufferStateSnapshot = new fun.shpak.render.FramebufferStateSnapshot();
         fun.shpak.render.RenderStateSnapshot renderStateSnapshot = new fun.shpak.render.RenderStateSnapshot();
      ) {
         this.pingFramebuffer.resize(this.blurWidth, this.blurHeight);
         GL11.glDisable(3089);
         GL30.glBindFramebuffer(36008, instance.getFramebuffer().fbo);
         GL30.glBindFramebuffer(36009, this.pingFramebuffer.framebufferId);
         GL30.glBlitFramebuffer(0, 0, this.blurWidth, this.blurHeight, 0, 0, this.blurWidth, this.blurHeight, 16384, 9728);
      }
   }

   public void renderKawasePasses() {
      this.pingFramebuffer.resizeFramebuffers();
      this.pongFramebuffer.resizeFramebuffers();

      for (KawaseBlurRenderer.FramebufferHolder framebufferHolder : this.downsampleFramebuffers) {
         framebufferHolder.resizeFramebuffers();
      }

      for (KawaseBlurRenderer.FramebufferHolder firstFramebufferHolder : this.upsampleFramebuffers) {
         firstFramebufferHolder.resizeFramebuffers();
      }

      this.blurWidth = this.blurHeight = 0;
      this.blurOffset = -1.0F;
      this.width = 0;
   }

   public void renderTextBloom(List<FontRenderEntry> entries) {
      int viewportWidth = (int)Math.ceil(MinecraftClient.getInstance().getWindow().getFramebufferWidth() / 2.0);
      int viewportHeight = (int)Math.ceil(MinecraftClient.getInstance().getWindow().getFramebufferHeight() / 2.0);

      try (
         fun.shpak.render.FramebufferStateSnapshot framebufferStateSnapshot = new fun.shpak.render.FramebufferStateSnapshot();
         fun.shpak.render.RenderStateSnapshot renderStateSnapshot = new fun.shpak.render.RenderStateSnapshot();
      ) {
         GL11.glDisable(3089);
         this.pongFramebuffer.resize(viewportWidth, viewportHeight);
         this.pongFramebuffer.initFramebuffers();
         GL30.glClearBufferfv(6144, 0, new float[]{0.0F, 0.0F, 0.0F, 0.0F});

         for (FontRenderEntry fontRenderEntry : entries) {
            ShaderRegistry.uploadBufferData("msdf", "FontData", fontRenderEntry.data(), fontRenderEntry.texture(), true, fontRenderEntry.count() * 6);
         }
      }

      int computedWidth = this.getWidth(this.pongFramebuffer.textureId, viewportWidth, viewportHeight, 1, 1.2F);
      ShaderRegistry.uploadBufferData("font_bloom", null, null, computedWidth, true, 6);
   }

   public int getBlurredTexture(float inputBlurOffset) {
      if (this.blurOffset != inputBlurOffset) {
         this.width = this.getWidth(this.pingFramebuffer.textureId, this.blurWidth, this.blurHeight, 2, inputBlurOffset);
         this.blurOffset = inputBlurOffset;
      }

      return this.width;
   }

   public static final class FramebufferHolder {
      public int framebufferId;
      public int textureId;
      public int viewportWidth;
      public int viewportHeight;

      public void initFramebuffers() {
         GL30.glBindFramebuffer(36160, this.framebufferId);
         GL11.glViewport(0, 0, this.viewportWidth, this.viewportHeight);
      }

      public void resize(int inputViewportWidth, int inputViewportHeight) {
         if (this.viewportWidth != inputViewportWidth || this.viewportHeight != inputViewportHeight || this.textureId == 0) {
            if (this.textureId != 0) {
               GL11.glDeleteTextures(this.textureId);
            }

            if (this.framebufferId != 0) {
               GL30.glDeleteFramebuffers(this.framebufferId);
            }

            this.viewportWidth = inputViewportWidth;
            this.viewportHeight = inputViewportHeight;
            this.textureId = GL11.glGenTextures();
            GL11.glBindTexture(3553, this.textureId);
            GL11.glTexImage2D(3553, 0, 32856, inputViewportWidth, inputViewportHeight, 0, 6408, 5121, (ByteBuffer)null);
            GL11.glTexParameteri(3553, 10241, 9729);
            GL11.glTexParameteri(3553, 10240, 9729);
            GL11.glTexParameteri(3553, 10242, 33071);
            GL11.glTexParameteri(3553, 10243, 33071);
            this.framebufferId = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(36160, this.framebufferId);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, this.textureId, 0);
            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
               throw new IllegalStateException("Sadnes framebuffer incomplete");
            }
         }
      }

      public void resizeFramebuffers() {
         if (this.textureId != 0) {
            GL11.glDeleteTextures(this.textureId);
         }

         if (this.framebufferId != 0) {
            GL30.glDeleteFramebuffers(this.framebufferId);
         }

         this.textureId = this.framebufferId = this.viewportWidth = this.viewportHeight = 0;
      }
   }

    public record FontRenderEntry(ByteBuffer data, int texture, int count) {
}
}
