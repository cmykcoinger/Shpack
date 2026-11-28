package fun.shpak.module.movement;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPosition;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class FreeCamModule extends Module {
   public static final FreeCamModule INSTANCE = new FreeCamModule();
   public final SliderSetting xZSetting = new SliderSetting("X/Z Скорость", 1.0F, 0.1F, 5.0F, 0.1F);
   public final SliderSetting ySetting = new SliderSetting("Y Скорость", 1.0F, 0.1F, 5.0F, 0.1F);
   public Vec3d freecamPos;

   public FreeCamModule() {
      super("FreeCam", "Обзор местности за фейк игрока", Category.MOVEMENT);
      this.addSettings(this.xZSetting, this.ySetting);
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null) {
         if (IMinecraft.mc.player.getPose() == EntityPose.CROUCHING || IMinecraft.mc.player.getPose() == EntityPose.SWIMMING) {
            movementInput.setStrafe(movementInput.getStrafe() * 5.0F);
         }
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (this.freecamPos != null && IMinecraft.mc.player != null) {
         float amount = IMinecraft.mc.player.getWidth() / 2.0F;
         float height = IMinecraft.mc.player.getHeight();
         Box box = new Box(
            this.freecamPos.x - amount, this.freecamPos.y, this.freecamPos.z - amount, this.freecamPos.x + amount, this.freecamPos.y + height, this.freecamPos.z + amount
         );
         this.renderBoxOutline(event.getMatrices(), box, event.getCamera().getPos());
      }
   }

   public void renderBoxOutline(MatrixStack matrixStack, Box box, Vec3d camPos) {
      double minX = box.minX - camPos.x;
      double minY = box.minY - camPos.y;
      double minZ = box.minZ - camPos.z;
      double maxX = box.maxX - camPos.x;
      double maxY = box.maxY - camPos.y;
      double maxZ = box.maxZ - camPos.z;
      Matrix4f matrix4f = matrixStack.peek().getPositionMatrix();
      Tessellator tessellator = Tessellator.getInstance();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      RenderSystem.lineWidth(1.5F);
      BufferBuilder bufferBuilder = tessellator.begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      float r = 1.0F;
      float g = 1.0F;
      float b = 1.0F;
      float a = 1.0F;
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)minZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)maxX, (float)maxY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)minY, (float)maxZ).color(r, g, b, a);
      bufferBuilder.vertex(matrix4f, (float)minX, (float)maxY, (float)maxZ).color(r, g, b, a);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   @EventHandler
   public void onPosition(EventPosition event) {
      if (IMinecraft.mc.player != null) {
         IMinecraft.mc.player.noClip = true;
         double value = this.xZSetting.getValue();
         double computedValue = this.ySetting.getValue();
         double amount = IMinecraft.mc.player.input.movementForward;
         double computedAmount = IMinecraft.mc.player.input.movementSideways;
         double angleRadians = Math.toRadians(IMinecraft.mc.player.getYaw());
         double firstAmount = 0.0;
         double secondAmount = 0.0;
         if (amount != 0.0 || computedAmount != 0.0) {
            double thirdAmount = angleRadians + Math.atan2(-computedAmount, amount);
            firstAmount = -Math.sin(thirdAmount) * value;
            secondAmount = Math.cos(thirdAmount) * value;
         }

         double fourthAmount = 0.0;
         if (IMinecraft.mc.options.jumpKey.isPressed()) {
            fourthAmount = computedValue;
         } else if (IMinecraft.mc.options.sneakKey.isPressed()) {
            fourthAmount = -computedValue;
         }

         IMinecraft.mc.player.setVelocity(Vec3d.ZERO);
         IMinecraft.mc.player.setPosition(IMinecraft.mc.player.getX() + firstAmount, IMinecraft.mc.player.getY() + fourthAmount, IMinecraft.mc.player.getZ() + secondAmount);
         event.setPos(Vec3d.ZERO);
         event.cancel();
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      Packet packet = event.getPacket();
      if (packet instanceof PlayerMoveC2SPacket) {
         event.cancel();
      } else if (packet instanceof PlayerRespawnS2CPacket || packet instanceof GameJoinS2CPacket) {
         this.toggle();
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (IMinecraft.mc.player != null) {
         IMinecraft.mc.player.noClip = false;
         if (this.freecamPos != null) {
            IMinecraft.mc.player.setPosition(this.freecamPos);
         }
      }
   }

   @Override
   public void onEnable() {
      super.onEnable();
      if (IMinecraft.mc.player != null) {
         this.freecamPos = IMinecraft.mc.player.getPos();
      }
   }
}
