package fun.shpak.render;
import fun.shpak.render.ShaderRegistry;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class RenderStateSnapshot implements AutoCloseable {
   public final int shaderProgram = GL11.glGetInteger(35725);
   public final int vertexArray = GL11.glGetInteger(34229);
   public final int uniformBuffer = GL11.glGetInteger(35368);
   public final int indexedUniformBuffer = GL30.glGetIntegeri(35368, 0);
   public final int activeTexture = GL11.glGetInteger(34016);
   public final int textureBinding;
   public final int samplerBinding;
   public final boolean blendEnabled = GL11.glIsEnabled(3042);
   public final boolean depthTestEnabled = GL11.glIsEnabled(2929);
   public final boolean cullEnabled = GL11.glIsEnabled(2884);
   public final boolean depthWriteEnabled = GL11.glGetBoolean(2930);
   public final int blendSourceRgb = GL11.glGetInteger(32969);
   public final int blendDestinationRgb = GL11.glGetInteger(32968);
   public final int blendSourceAlpha = GL11.glGetInteger(32971);
   public final int blendDestinationAlpha = GL11.glGetInteger(32970);
   public final int blendEquationRgb = GL11.glGetInteger(32777);
   public final int blendEquationAlpha = GL11.glGetInteger(34877);

   public RenderStateSnapshot() {
      GL13.glActiveTexture(33984);
      this.textureBinding = GL11.glGetInteger(32873);
      this.samplerBinding = GL33.glGetIntegeri(35097, 0);
   }

   @Override
   public void close() {
      GL20.glUseProgram(this.shaderProgram);
      GL30.glBindVertexArray(this.vertexArray);
      GL30.glBindBufferBase(35345, 0, this.indexedUniformBuffer);
      GL15.glBindBuffer(35345, this.uniformBuffer);
      GL13.glActiveTexture(33984);
      GL11.glBindTexture(3553, this.textureBinding);
      GL33.glBindSampler(0, this.samplerBinding);
      GL13.glActiveTexture(this.activeTexture);
      ShaderRegistry.bindProgram(3042, this.blendEnabled);
      ShaderRegistry.bindProgram(2929, this.depthTestEnabled);
      ShaderRegistry.bindProgram(2884, this.cullEnabled);
      GL11.glDepthMask(this.depthWriteEnabled);
      GL20.glBlendEquationSeparate(this.blendEquationRgb, this.blendEquationAlpha);
      GL14.glBlendFuncSeparate(this.blendSourceRgb, this.blendDestinationRgb, this.blendSourceAlpha, this.blendDestinationAlpha);
   }
}
