package fun.shpak.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.util.render.ShapeShaderKeys;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class SkyGradientRenderer {
   public static final MinecraftClient CLIENT = MinecraftClient.getInstance();
   public static SkyGradientRenderer instance;
   public SimpleFramebuffer framebuffer;
   public int width;
   public int height;

   public static SkyGradientRenderer getInstance() {
      if (instance == null) {
         instance = new SkyGradientRenderer();
      }

      return instance;
   }

   public void renderSkyDome(Matrix4f matrix4f, Vector4f vector4f, Vector4f inputVector4f, Vector4f firstVector4f, Vector4f secondVector4f, Vector4f thirdVector4f, Vector4f fourthVector4f) {
      Framebuffer computedFramebuffer = CLIENT.getFramebuffer();
      if (computedFramebuffer != null && computedFramebuffer.textureWidth > 0 && computedFramebuffer.textureHeight > 0) {
         ShaderProgram shaderLoader = CLIENT.getShaderLoader().getOrCreateProgram(ShapeShaderKeys.VOLUMETRIC_FOG_KEY);
         if (shaderLoader != null) {
            int index = this.resizeFramebuffer(computedFramebuffer);
            if (index != 0) {
               uploadMatrixUniform(shaderLoader, "InvViewProj", matrix4f);
               uploadVector4fUniform(shaderLoader, "CameraPos", vector4f);
               uploadVector4fUniform(shaderLoader, "ColorA", inputVector4f);
               uploadVector4fUniform(shaderLoader, "ColorB", firstVector4f);
               uploadVector4fUniform(shaderLoader, "Params", secondVector4f);
               uploadVector4fUniform(shaderLoader, "Params2", thirdVector4f);
               uploadVector4fUniform(shaderLoader, "Light", fourthVector4f);
               RenderSystem.enableBlend();
               RenderSystem.blendFuncSeparate(770, 771, 1, 771);
               RenderSystem.disableDepthTest();
               RenderSystem.depthMask(false);
               RenderSystem.disableCull();
               RenderSystem.setShader(ShapeShaderKeys.VOLUMETRIC_FOG_KEY);
               RenderSystem.setShaderTexture(0, index);
               GL11.glBindTexture(3553, index);
               GL11.glTexParameteri(3553, 10241, 9728);
               GL11.glTexParameteri(3553, 10240, 9728);
               BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION);
               instance.vertex(-1.0F, -1.0F, 0.0F);
               instance.vertex(1.0F, -1.0F, 0.0F);
               instance.vertex(1.0F, 1.0F, 0.0F);
               instance.vertex(-1.0F, 1.0F, 0.0F);
               BufferRenderer.drawWithGlobalProgram(instance.end());
               RenderSystem.setShaderTexture(0, 0);
               RenderSystem.enableCull();
               RenderSystem.depthMask(true);
               RenderSystem.enableDepthTest();
               RenderSystem.defaultBlendFunc();
               RenderSystem.disableBlend();
            }
         }
      }
   }

   public int resizeFramebuffer(Framebuffer Framebuffer2) {
      if (this.framebuffer == null || this.width != Framebuffer2.textureWidth || this.height != Framebuffer2.textureHeight) {
         if (this.framebuffer != null) {
            this.framebuffer.delete();
         }

         this.framebuffer = new SimpleFramebuffer(Framebuffer2.textureWidth, Framebuffer2.textureHeight, true);
         this.width = Framebuffer2.textureWidth;
         this.height = Framebuffer2.textureHeight;
      }

      int count = GL11.glGetInteger(36006);
      GL30.glBindFramebuffer(36008, Framebuffer2.fbo);
      GL30.glBindFramebuffer(36009, this.framebuffer.fbo);
      GL30.glBlitFramebuffer(0, 0, Framebuffer2.textureWidth, Framebuffer2.textureHeight, 0, 0, this.framebuffer.textureWidth, this.framebuffer.textureHeight, 256, 9728);
      GL30.glBindFramebuffer(36160, count);
      return this.framebuffer.getDepthAttachment();
   }

   public void deleteFramebuffer() {
      if (this.framebuffer != null) {
         this.framebuffer.delete();
         this.framebuffer = null;
      }

      this.width = 0;
      this.height = 0;
   }

   public static void uploadMatrixUniform(ShaderProgram shaderProgram, String text, Matrix4f matrix4f) {
      GlUniform UpdatePlayerAbilitiesC2SPacket = shaderProgram.getUniform(text);
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(matrix4f);
      }
   }

   public static void uploadVector4fUniform(ShaderProgram shaderProgram, String text, Vector4f vector4f) {
      GlUniform UpdatePlayerAbilitiesC2SPacket = shaderProgram.getUniform(text);
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(vector4f.x, vector4f.y, vector4f.z, vector4f.w);
      }
   }
}
