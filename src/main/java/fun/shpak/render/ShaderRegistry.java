package fun.shpak.render;
import fun.shpak.render.RenderStateSnapshot;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

public final class ShaderRegistry {
   public static final Map<String, Integer> stringMap = new HashMap<>();
   public static final Map<String, int[]> stringMap2 = new HashMap<>();
   public static final Map<Integer, Integer> intMap = new HashMap<>();
   public static int vertexShaderId;
   public static int fragmentShaderId;
   public static int attributeLocation;
   public static int shaderId;
   public static int renderStateDepth;
   public static fun.shpak.render.RenderStateSnapshot glStateBackup;

   public static void render(ByteBuffer byteBuffer, int count) {
      byteBuffer.putFloat((count >>> 16 & 0xFF) / 255.0F).putFloat((count >>> 8 & 0xFF) / 255.0F).putFloat((count & 0xFF) / 255.0F).putFloat((count >>> 24) / 255.0F);
   }

   public static void pushRenderState() {
      if (renderStateDepth++ == 0) {
         glStateBackup = new fun.shpak.render.RenderStateSnapshot();
      }
   }

   public static int[] createProgram(int count, String inputText, String desc) {
      return stringMap2.computeIfAbsent(inputText + "#" + desc, text -> {
         int index = GL31.glGetUniformBlockIndex(count, desc);
         if (index == -1) {
            throw new IllegalStateException("Missing uniform " + desc);
         }

         int computedIndex = GL31.glGetActiveUniformBlocki(count, index, 35392);
         GL31.glUniformBlockBinding(count, index, 0);
         return new int[]{index, computedIndex};
      });
   }

   public static int getAttribLocation(int count) {
      int sampler = GL33.glGenSamplers();
      GL33.glSamplerParameteri(sampler, 10241, count);
      GL33.glSamplerParameteri(sampler, 10240, count);
      GL33.glSamplerParameteri(sampler, 10242, 33071);
      GL33.glSamplerParameteri(sampler, 10243, 33071);
      return sampler;
   }

   public static int compileShader(String text, int count) {
      String name = "/assets/shpak/shaders/sadnes/" + text;

      try (InputStream resourceAsStream = ShaderRegistry.class.getResourceAsStream(name)) {
         if (resourceAsStream == null) {
            throw new IllegalStateException("Missing Sadnes shader " + name);
         } else {
            int count3 = GL20.glCreateShader(count);
            GL20.glShaderSource(count3, new String(resourceAsStream.readAllBytes(), StandardCharsets.UTF_8));
            GL20.glCompileShader(count3);
            if (GL20.glGetShaderi(count3, 35713) == 0) {
               throw new IllegalStateException(name + ": " + GL20.glGetShaderInfoLog(count3));
            } else {
               return count3;
            }
         }
      } catch (IOException exception) {
         throw new IllegalStateException(name, exception);
      }
   }

   public static int getOrCreateProgram(String name) {
      return stringMap.computeIfAbsent(name, text -> {
         int index = compileShader(text.equals("font_bloom") ? "shader_esp_glow.vsh" : (text.equals("item") ? "texture.vsh" : text + ".vsh"), 35633);
         int computedIndex = compileShader(text + ".fsh", 35632);
         int result = GL20.glCreateProgram();
         GL20.glAttachShader(result, index);
         GL20.glAttachShader(result, computedIndex);
         GL20.glLinkProgram(result);
         GL20.glDeleteShader(index);
         GL20.glDeleteShader(computedIndex);
         if (GL20.glGetProgrami(result, 35714) == 0) {
            throw new IllegalStateException("Sadnes " + text + ": " + GL20.glGetProgramInfoLog(result));
         } else {
            return result;
         }
      });
   }

   public static int getUniformLocation(int count2) {
      return intMap.computeIfAbsent(count2, integer -> GL20.glGetUniformLocation(integer, "Sampler0"));
   }

   public static void popRenderState() {
      if (renderStateDepth != 0) {
         if (--renderStateDepth == 0) {
            fun.shpak.render.RenderStateSnapshot computedGlStateBackup = glStateBackup;
            glStateBackup = null;
            if (computedGlStateBackup != null) {
               computedGlStateBackup.close();
            }
         }
      }
   }

   public static void bindProgram(int count, boolean enabled) {
      if (enabled) {
         GL11.glEnable(count);
      } else {
         GL11.glDisable(count);
      }
   }

   public static void deletePrograms() {
      for (int index : stringMap.values()) {
         GL20.glDeleteProgram(index);
      }

      stringMap.clear();
      stringMap2.clear();
      intMap.clear();
      renderStateDepth = 0;
      glStateBackup = null;
      if (vertexShaderId != 0) {
         GL30.glDeleteVertexArrays(vertexShaderId);
      }

      if (fragmentShaderId != 0) {
         GL15.glDeleteBuffers(fragmentShaderId);
      }

      if (attributeLocation != 0) {
         GL33.glDeleteSamplers(attributeLocation);
      }

      if (shaderId != 0) {
         GL33.glDeleteSamplers(shaderId);
      }

      shaderId = 0;
      attributeLocation = 0;
      fragmentShaderId = 0;
      vertexShaderId = 0;
   }

   public static ByteBuffer allocateByteBuffer(int count) {
      return BufferUtils.createByteBuffer(count);
   }

   public static void uploadBufferData(String name, String desc, ByteBuffer byteBuffer, int index, boolean enabled, int inputIndex) {
      fun.shpak.render.RenderStateSnapshot renderStateSnapshot = renderStateDepth > 0 ? null : new fun.shpak.render.RenderStateSnapshot();

      try {
         if (vertexShaderId == 0) {
            vertexShaderId = GL30.glGenVertexArrays();
            fragmentShaderId = GL15.glGenBuffers();
            attributeLocation = getAttribLocation(9729);
            shaderId = getAttribLocation(9728);
         }

         int computedIndex = getOrCreateProgram(name);
         GL20.glUseProgram(computedIndex);
         GL30.glBindVertexArray(vertexShaderId);
         GL11.glDisable(2929);
         GL11.glDepthMask(false);
         GL11.glDisable(2884);
         GL11.glEnable(3042);
         GL20.glBlendEquationSeparate(32774, 32774);
         GL14.glBlendFuncSeparate(770, 771, 1, 771);
         if (desc != null) {
            int[] intValues = createProgram(computedIndex, name, desc);
            GL15.glBindBuffer(35345, fragmentShaderId);
            GL15.glBufferData(35345, Math.max(intValues[1], byteBuffer.remaining()), 35040);
            GL15.glBufferSubData(35345, 0L, byteBuffer);
            GL30.glBindBufferBase(35345, 0, fragmentShaderId);
         }

         if (index != 0) {
            GL13.glActiveTexture(33984);
            GL11.glBindTexture(3553, index);
            GL33.glBindSampler(0, enabled ? attributeLocation : shaderId);
            GL20.glUniform1i(getUniformLocation(computedIndex), 0);
         }

         GL11.glDrawArrays(4, 0, inputIndex);
      } finally {
         if (renderStateSnapshot != null) {
            renderStateSnapshot.close();
         }
      }
   }
}
