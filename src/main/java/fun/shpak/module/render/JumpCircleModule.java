package fun.shpak.module.render;
import fun.shpak.module.render.JumpCircleModule.JumpCircle;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.ClientResourceIdentifier;
import fun.shpak.util.render.ThemeWaveColorCache;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class JumpCircleModule extends Module {
   public static final JumpCircleModule INSTANCE = new JumpCircleModule();
   public final SliderSetting circleRadiusSetting = new SliderSetting("Радиус", 1.85F, 0.5F, 4.0F, 0.1F);
   public final SliderSetting expandSpeedSlider = new SliderSetting("Скорость", 1.2F, 1.0F, 5.0F, 0.1F);
   public final SliderSetting fadeSpeedSetting = new SliderSetting("Скорость исчезновения", 1.5F, 1.0F, 5.0F, 0.5F);
   public final List<fun.shpak.module.render.JumpCircleModule.JumpCircle> jumpCircles = new ArrayList<>();
   public final Identifier CIRCLE_TEXTURE = ClientResourceIdentifier.getIdentifier("textures/jumpcircle/circle.png");
   public boolean enabled = true;

   public JumpCircleModule() {
      super("JumpCircle", "Круг при прыжке", Category.RENDER);
      this.addSettings(this.circleRadiusSetting, this.expandSpeedSlider, this.fadeSpeedSetting);
   }

   @Override
   public void onEnable() {
      if (IMinecraft.mc.player != null) {
         this.enabled = IMinecraft.mc.player.isOnGround();
      }

      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.jumpCircles.clear();
      super.onDisable();
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         boolean computedEnabled = IMinecraft.mc.player.isOnGround();
         if (this.enabled && !computedEnabled) {
            Vec3d x = new Vec3d(IMinecraft.mc.player.getX(), Math.floor(IMinecraft.mc.player.getY()) + 0.001, IMinecraft.mc.player.getZ());
            this.jumpCircles.add(new fun.shpak.module.render.JumpCircleModule.JumpCircle(x, System.currentTimeMillis()));

            while (this.jumpCircles.size() > 8) {
               this.jumpCircles.remove(0);
            }
         }

         this.enabled = computedEnabled;
         long currentTimeMillis = System.currentTimeMillis();
         float value = this.getCircleLifetimeMillis();
         Iterator iterator = this.jumpCircles.iterator();

         while (iterator.hasNext()) {
            fun.shpak.module.render.JumpCircleModule.JumpCircle jumpCircle = (fun.shpak.module.render.JumpCircleModule.JumpCircle)iterator.next();
            if (currentTimeMillis - jumpCircle.startTimeMs() > (long)value) {
               iterator.remove();
            }
         }
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (!this.jumpCircles.isEmpty()) {
         long currentTimeMillis = System.currentTimeMillis();
         Vec3d camera = event.getCamera().getPos();
         MatrixStack matrices = event.getMatrices();
         RenderSystem.enableBlend();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.blendFunc(770, 1);
         RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
         RenderSystem.setShaderTexture(0, this.CIRCLE_TEXTURE);

         for (fun.shpak.module.render.JumpCircleModule.JumpCircle jumpCircle : this.jumpCircles) {
            float amount = this.getLifeProgress(currentTimeMillis, jumpCircle);
            if (!(amount >= 1.0F)) {
               float fadeAlpha = this.calculateFadeAlpha(amount);
               if (!(fadeAlpha <= 0.01F)) {
                  this.renderAnimatedCircle(matrices, camera, jumpCircle, amount, fadeAlpha, currentTimeMillis);
               }
            }
         }

         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public float getCircleLifetimeMillis() {
      return 1850.0F / Math.max(0.25F, this.expandSpeedSlider.getValue());
   }

   public float getLifeProgress(long timestamp, fun.shpak.module.render.JumpCircleModule.JumpCircle jumpCircle) {
      return (float)(timestamp - jumpCircle.startTimeMs()) / this.getCircleLifetimeMillis();
   }

   public float calculateFadeAlpha(float amount) {
      float speed = MathHelper.clamp(amount * this.fadeSpeedSetting.getValue(), 0.0F, 1.0F);
      return 1.0F - speed;
   }

   public void renderAnimatedCircle(MatrixStack matrices, Vec3d cameraPosition, fun.shpak.module.render.JumpCircleModule.JumpCircle jumpCircle, float lifeProgress, float alpha, long nowMillis) {
      float computedAmount = (float)(nowMillis - jumpCircle.startTimeMs()) / 1000.0F;
      float firstAmount = easeOutCubic(lifeProgress);
      float value = Math.min(firstAmount * this.circleRadiusSetting.getValue(), this.circleRadiusSetting.getValue());
      float computedValue = computedAmount * 120.0F * this.expandSpeedSlider.getValue();
      computedValue += (float)Math.sin(lifeProgress * Math.PI * 2.0) * 30.0F;
      float firstValue = (float)Math.sin(computedAmount * 7.0F * this.expandSpeedSlider.getValue());
      float secondAmount = 1.0F + firstValue * 0.06F;
      float thirdAmount = MathHelper.clamp(alpha * (1.0F + firstValue * 0.12F), 0.0F, 1.0F);
      float fourthAmount = MathHelper.clamp(thirdAmount * 1.25F, 0.0F, 1.0F);
      float fifthAmount = value * secondAmount;
      int firstWaveColor = this.getFirstWaveColor();
      int secondWaveColor = this.getSecondWaveColor();
      int startColor = TextRenderHelper.blendColors(firstWaveColor, (int)(255.0F * fourthAmount));
      int endColor = TextRenderHelper.blendColors(secondWaveColor, (int)(255.0F * fourthAmount));
      int computedStartColor = TextRenderHelper.blendColors(TextRenderHelper.applyAlpha(firstWaveColor, 0.65F), (int)(255.0F * MathHelper.clamp(fourthAmount * 0.9F, 0.0F, 1.0F)));
      int computedEndColor = TextRenderHelper.blendColors(TextRenderHelper.applyAlpha(secondWaveColor, 0.65F), (int)(255.0F * MathHelper.clamp(fourthAmount * 0.9F, 0.0F, 1.0F)));
      matrices.push();
      matrices.translate(jumpCircle.pos().x - cameraPosition.x, jumpCircle.pos().y - cameraPosition.y, jumpCircle.pos().z - cameraPosition.z);
      matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
      matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(computedValue));
      Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
      float maxY = fifthAmount * 0.5F;
      float sixthAmount = fifthAmount * 1.08F;
      float computedMaxY = sixthAmount * 0.5F;
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      this.renderCircleQuad(instance, positionMatrix, -maxY, -maxY, maxY, maxY, startColor, endColor);
      this.renderCircleQuad(instance, positionMatrix, -computedMaxY, -computedMaxY, computedMaxY, computedMaxY, computedStartColor, computedEndColor);
      BufferRenderer.drawWithGlobalProgram(instance.end());
      matrices.pop();
   }

   public void renderCircleQuad(BufferBuilder bufferBuilder, Matrix4f matrix4f, float minX, float minY, float maxX, float maxY, int startColor, int endColor) {
      int red1 = startColor >> 16 & 0xFF;
      int green1 = startColor >> 8 & 0xFF;
      int blue1 = startColor & 0xFF;
      int alpha1 = startColor >> 24 & 0xFF;
      int red2 = endColor >> 16 & 0xFF;
      int green2 = endColor >> 8 & 0xFF;
      int blue2 = endColor & 0xFF;
      int alpha2 = endColor >> 24 & 0xFF;
      bufferBuilder.vertex(matrix4f, minX, minY, 0.0F).texture(0.0F, 1.0F).color(red1, green1, blue1, alpha1);
      bufferBuilder.vertex(matrix4f, minX, maxY, 0.0F).texture(0.0F, 0.0F).color(red2, green2, blue2, alpha2);
      bufferBuilder.vertex(matrix4f, maxX, maxY, 0.0F).texture(1.0F, 0.0F).color(red2, green2, blue2, alpha2);
      bufferBuilder.vertex(matrix4f, maxX, minY, 0.0F).texture(1.0F, 1.0F).color(red1, green1, blue1, alpha1);
   }

   public int getFirstWaveColor() {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
   }

   public int getSecondWaveColor() {
      return fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(180);
   }

   public static float easeOutCubic(float amount) {
      float speed = 1.0F - amount;
      return 1.0F - speed * speed * speed;
   }

public record JumpCircle(Vec3d pos, long startTimeMs) {
}
}
