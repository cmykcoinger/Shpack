package fun.shpak.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.Uniform;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;

public abstract class ShaderManager {
   public final ShaderProgramKey activeShaderKey;
   public ShaderProgram activeProgram;

   public ShaderManager(Identifier texture, VertexFormat vertexFormat) {
      this.activeShaderKey = new ShaderProgramKey(texture, vertexFormat, Defines.EMPTY);
   }

   public ShaderProgramKey getShaderKey() {
      return this.activeShaderKey;
   }

   public ShaderProgram getActiveProgram() {
      return this.activeProgram;
   }

   public void bind() {
      this.activeProgram = RenderSystem.setShader(this.activeShaderKey);
      this.setupUniforms();
   }

   public abstract void setupUniforms();

   public Uniform getUniform(String text) {
      return this.activeProgram != null ? this.activeProgram.getUniform(text) : null;
   }
}
