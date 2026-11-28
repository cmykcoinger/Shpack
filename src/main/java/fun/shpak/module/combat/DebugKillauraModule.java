package fun.shpak.module.combat;
import fun.shpak.event.OverlayRenderEvent;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.TextRenderHelper;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class DebugKillauraModule extends Module {
   public static final DebugKillauraModule INSTANCE = new DebugKillauraModule();

   public final Deque<Float> hitQueue = new ArrayDeque<>(220);
   public float hitDistance = Float.NaN;
   public long hitTimer;
   public float averageDistance;
   public float hitDamage;
   public int missCount = -1;
   public String name = "-";
   public int hitCount;
   public Vec3d hitPos;
   public long lastAttackTimer;
   public float lastHitPitch;
   public float lastHitYaw;

   public DebugKillauraModule() {
      super("DebugKillaura", "Дебаг ротки: питч, инерция, хиты", Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.hitQueue.clear();
      this.hitDistance = Float.NaN;
      this.hitTimer = 0L;
      this.averageDistance = 0.0F;
      this.hitDamage = 0.0F;
      this.missCount = -1;
      this.name = "-";
      this.hitCount = 0;
      this.hitPos = null;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.hitQueue.clear();
      this.hitPos = null;
      super.onDisable();
   }

   @EventHandler
   public void isRotating(EventEntityHit event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         Entity entity = event.getEntity();
         if (entity instanceof LivingEntity livingEntity) {
            if (entity.getId() != this.missCount) {
               this.missCount = entity.getId();
               this.hitCount = 0;
               this.name = livingEntity.getName().getString();
            }

            this.hitCount++;
            this.lastHitPitch = IMinecraft.mc.player.getPitch();
            this.lastHitYaw = IMinecraft.mc.player.getYaw();
            this.hitPos = getAimIntersection(livingEntity, this.lastHitYaw, this.lastHitPitch);
            this.lastAttackTimer = System.currentTimeMillis();
         }
      }
   }

   @EventHandler
   public void onRenderOverlay(fun.shpak.event.OverlayRenderEvent event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         this.updatePitchSamples();
         int index = !Render2D.isFrameActive() ? 1 : 0;

         try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (index != 0) {
               Render2D.beginFrame(event.getContext());
            }

            this.drawPitchGraph();
         } finally {
            if (index != 0 && Render2D.isFrameActive()) {
               Render2D.endRender();
            }
         }
      }
   }

   @EventHandler
   public void getPitch(EventRender3D event) {
      if (this.hitPos != null) {
         long currentTimeMillis = System.currentTimeMillis() - this.lastAttackTimer;
         if (currentTimeMillis <= 2000L) {
            float amount = (float)currentTimeMillis / 2000.0F;
            float computedAmount = 1.0F - amount;
            float firstAmount = 0.35F + amount * 0.25F;
            int rainbowColor = TextRenderHelper.getRainbowColor();
            int index = TextRenderHelper.blendColors(rainbowColor, (int)(255.0F * computedAmount));
            Vec3d camera = event.getCamera().getPos();
            MatrixStack matrices = event.getMatrices();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.lineWidth(2.0F);
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            matrices.push();
            matrices.translate(this.hitPos.x - camera.x, this.hitPos.y - camera.y, this.hitPos.z - camera.z);
            Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
            int computedIndex = index >> 16 & 0xFF;
            int firstIndex = index >> 8 & 0xFF;
            int secondIndex = index & 0xFF;
            int alpha = index >> 24 & 0xFF;
            BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.LINES, VertexFormats.POSITION_COLOR);
            instance.vertex(positionMatrix, -firstAmount, 0.0F, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(positionMatrix, firstAmount, 0.0F, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(positionMatrix, 0.0F, -firstAmount, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(positionMatrix, 0.0F, firstAmount, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(positionMatrix, 0.0F, 0.0F, -firstAmount).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(positionMatrix, 0.0F, 0.0F, firstAmount).color(computedIndex, firstIndex, secondIndex, alpha);
            BufferRenderer.drawWithGlobalProgram(instance.end());
            matrices.pop();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   public void updatePitchSamples() {
      float computedHitDistance = IMinecraft.mc.player.getPitch();
      long computedHitTimer = System.nanoTime();
      if (!Float.isNaN(this.hitDistance) && this.hitTimer != 0L) {
         float amount = (float)(computedHitTimer - this.hitTimer) / 1.0E9F;
         if (!(amount < 1.0E-4F)) {
            float computedAverageDistance = (computedHitDistance - this.hitDistance) / amount;
            this.averageDistance = computedAverageDistance;
            this.hitDamage = this.hitDamage + (computedAverageDistance - this.hitDamage) * 0.18F;
            this.hitDistance = computedHitDistance;
            this.hitTimer = computedHitTimer;
            this.hitQueue.addLast(this.hitDamage);

            while (this.hitQueue.size() > 220) {
               this.hitQueue.pollFirst();
            }
         }
      } else {
         this.hitDistance = computedHitDistance;
         this.hitTimer = computedHitTimer;
      }
   }

   public void drawPitchGraph() {
      float x = 8.0F;
      float y = 60.0F;
      float width = 220.0F;
      float height = 90.0F;
      int rainbowColor = TextRenderHelper.getRainbowColor();
      int radius = -1341124588;
      int computedRadius = TextRenderHelper.blendColors(rainbowColor, 255);
      int firstRadius = TextRenderHelper.blendColors(rainbowColor, 90);
      int color = -1775893;
      int computedColor = -6644315;
      Render2D.drawRect(x, y, width, height, radius, 3.0F);
      Render2D.drawRoundedOutline(x, y, width, height, 1.0F, TextRenderHelper.blendColors(rainbowColor, 140), 3.0F);
      Fonts.SF_BOLD.drawString("DebugKillaura", x + 6.0F, y + 6.0F, 6.5F, color);
      String text = "hits " + this.hitCount + " / " + this.name;
      Fonts.SF_BOLD.drawString(text, x + width - Fonts.SF_BOLD.getStringWidth(text, 6.0F) - 6.0F, y + 6.0F, 6.0F, computedColor);
      String computedText = String.format("pitch v: %+.1f°/s", this.averageDistance);
      String firstText = String.format("inertia: %+.1f°/s", this.hitDamage);
      Fonts.fontBold.drawString(computedText, x + 6.0F, y + 18.0F, 6.0F, color);
      Fonts.fontBold.drawString(firstText, x + 6.0F, y + 27.0F, 6.0F, computedColor);
      float computedX = x + 6.0F;
      float computedY = y + 40.0F;
      float computedWidth = width - 12.0F;
      float computedHeight = height - 46.0F;
      Render2D.drawRect(computedX, computedY, computedWidth, computedHeight, 1711276032, 2.0F);

      for (int index = 1; index < 4; index++) {
         float firstY = computedY + computedHeight * (index / 4.0F);
         Render2D.drawQuad(computedX, firstY, computedWidth, 0.5F, TextRenderHelper.blendColors(-1, 22));
      }

      float secondY = computedY + computedHeight * 0.5F;
      Render2D.drawQuad(computedX, secondY, computedWidth, 0.5F, firstRadius);
      float amount = 20.0F;

      for (float firstAmount : this.hitQueue) {
         float computedAmount = Math.abs(firstAmount);
         if (computedAmount > amount) {
            amount = computedAmount;
         }
      }

      amount = Math.min(amount, 900.0F);
      int size = this.hitQueue.size();
      if (size >= 2) {
         float secondAmount = computedWidth / 219.0F;
         float thirdAmount = computedX + secondAmount * (220 - size);
         int computedIndex = 0;
         float fourthAmount = 0.0F;
         byte byteValue = 1;

         for (float fifthAmount : this.hitQueue) {
            float sixthAmount = thirdAmount + secondAmount * computedIndex;
            float seventhAmount = secondY - MathHelper.clamp(fifthAmount / amount, -1.0F, 1.0F) * (computedHeight * 0.48F);
            if (byteValue == 0) {
               float thirdY = Math.min(fourthAmount, seventhAmount);
               float eighthAmount = Math.max(fourthAmount, seventhAmount);
               Render2D.drawQuad(sixthAmount - secondAmount, thirdY, Math.max(1.0F, secondAmount + 0.6F), Math.max(1.0F, eighthAmount - thirdY), computedRadius);
            }

            fourthAmount = seventhAmount;
            byteValue = 0;
            computedIndex++;
         }
      }
   }

   public static Vec3d getAimIntersection(LivingEntity livingEntity, float yaw, float pitch) {
      Vec3d eyePos = IMinecraft.mc.player.getEyePos();
      Vec3d lookVec = Vec3d.fromPolar(pitch, yaw);
      Box targetBox = livingEntity.getBoundingBox();
      Optional optional = targetBox.raycast(eyePos, eyePos.add(lookVec.multiply(8.0)));
      if (optional.isPresent()) {
         return (Vec3d)optional.get();
      }

      Vec3d center = targetBox.getCenter();
      return new Vec3d(
         MathHelper.clamp(eyePos.x + lookVec.x * 3.0, targetBox.minX, targetBox.maxX),
         MathHelper.clamp(eyePos.y + lookVec.y * 3.0, targetBox.minY, targetBox.maxY),
         MathHelper.clamp(eyePos.z + lookVec.z * 3.0, targetBox.minZ, targetBox.maxZ)
      );
   }
}
