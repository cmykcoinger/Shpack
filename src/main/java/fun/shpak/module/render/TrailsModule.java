package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.TextRenderHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class TrailsModule extends Module {
   public static final TrailsModule INSTANCE = new TrailsModule();
   public final SliderSetting trailWidthSlider = new SliderSetting("Длительность", 300.0F, 100.0F, 1000.0F, 10.0F);
   public final List<TrailsModule.TrailPoint> trailPoints = new ArrayList<>();

   public TrailsModule() {
      super("Trails", "Красивый след за игроком", Category.RENDER);
      this.addSettings(this.trailWidthSlider);
   }

   public void drawTrail(MatrixStack matrices) {
      if (this.trailPoints.size() >= 2) {
         this.setupRenderState();
         matrices.push();
         Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
         matrices.translate(-camera.x, -camera.y, -camera.z);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         int color = TextRenderHelper.getRainbowColor();
         float redFloat = TextRenderHelper.getRedFloat(color);
         float greenFloat = TextRenderHelper.getGreenFloat(color);
         float blueFloat = TextRenderHelper.getBlueFloat(color);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
         int index = 0;

         for (TrailsModule.TrailPoint trailPoint : this.trailPoints) {
            float size = (float)index / this.trailPoints.size() * 0.7F;
            int computedIndex = (int)(size * 255.0F);
            instance.vertex(positionMatrix, (float)trailPoint.pos.x, (float)(trailPoint.pos.y + IMinecraft.mc.player.getHeight()), (float)trailPoint.pos.z)
               .color((int)(redFloat * 255.0F), (int)(greenFloat * 255.0F), (int)(blueFloat * 255.0F), computedIndex);
            instance.vertex(positionMatrix, (float)trailPoint.pos.x, (float)trailPoint.pos.y, (float)trailPoint.pos.z)
               .color((int)(redFloat * 255.0F), (int)(greenFloat * 255.0F), (int)(blueFloat * 255.0F), computedIndex);
            index++;
         }

         BufferRenderer.drawWithGlobalProgram(instance.end());
         RenderSystem.lineWidth(2.0F);
         this.renderTrailLines(positionMatrix, this.trailPoints, true, redFloat, greenFloat, blueFloat);
         this.renderTrailLines(positionMatrix, this.trailPoints, false, redFloat, greenFloat, blueFloat);
         matrices.pop();
         this.restoreRenderState();
      }
   }

   public void renderTrailLines(Matrix4f matrix4f, List<TrailsModule.TrailPoint> list, boolean isTopLine, float red, float green, float blue) {
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
      int index = 0;

      for (TrailsModule.TrailPoint point : list) {
         float progress = Math.min((float)index / list.size() * 1.5F, 1.0F);
         int lineAlpha = (int)(progress * 255.0F);
         float pointY = isTopLine ? (float)(point.pos.y + IMinecraft.mc.player.getHeight()) : (float)point.pos.y;
         bufferBuilder.vertex(matrix4f, (float)point.pos.x, pointY, (float)point.pos.z)
            .color((int)(red * 255.0F), (int)(green * 255.0F), (int)(blue * 255.0F), lineAlpha);
         index++;
      }

      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (IMinecraft.mc.options.getPerspective() != Perspective.FIRST_PERSON) {
         if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
            long currentTimeMillis = System.currentTimeMillis();
            this.trailPoints.removeIf(trailPoint -> (float)(currentTimeMillis - trailPoint.time) > this.trailWidthSlider.getValue());
            Vec3d pos = this.getPlayerInterpolatedPos(event.getTickDelta());
            this.trailPoints.add(new TrailsModule.TrailPoint(pos));
            this.drawTrail(event.getMatrices());
         }
      }
   }

   public Vec3d getInterpolatedPos(PlayerEntity playerEntity, float progress) {
      return new Vec3d(
         MathHelper.lerp(progress, playerEntity.prevX, playerEntity.getX()), MathHelper.lerp(progress, playerEntity.prevY, playerEntity.getY()), MathHelper.lerp(progress, playerEntity.prevZ, playerEntity.getZ())
      );
   }

   public void setupRenderState() {
      RenderSystem.enableBlend();
      RenderSystem.disableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
   }

   public void restoreRenderState() {
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   public Vec3d getPlayerInterpolatedPos(float progress) {
      return new Vec3d(
         MathHelper.lerp(progress, IMinecraft.mc.player.prevX, IMinecraft.mc.player.getX()),
         MathHelper.lerp(progress, IMinecraft.mc.player.prevY, IMinecraft.mc.player.getY()),
         MathHelper.lerp(progress, IMinecraft.mc.player.prevZ, IMinecraft.mc.player.getZ())
      );
   }

   @Override
   public void onDisable() {
      this.trailPoints.clear();
      super.onDisable();
   }

   public static class TrailPoint {
      public Vec3d pos;
      public long time;

      public TrailPoint(Vec3d inputPos) {
         this.pos = inputPos;
         this.time = System.currentTimeMillis();
      }
   }
}
