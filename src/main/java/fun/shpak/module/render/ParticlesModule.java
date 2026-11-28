package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender3D;
import fun.shpak.mixin.WorldRendererAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.event.EventAttack;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BlockRaycastUtil;
import fun.shpak.util.render.TextRenderHelper;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ParticlesModule extends Module {
   public static final ParticlesModule INSTANCE = new ParticlesModule();
   public final fun.shpak.setting.SingleModeSetting shapeSetting = new fun.shpak.setting.SingleModeSetting("Режим", "Звездочки", "Сердечки", "Снежинки", "Доллары", "Звездочки", "Тыковки", "Бубенцы");
   public final fun.shpak.setting.MultiToggleSetting triggerSetting = new fun.shpak.setting.MultiToggleSetting(
      "Добавлять при",
      new BooleanSetting("Бездействии", true),
      new BooleanSetting("Беге", false),
      new BooleanSetting("Крите", false),
      new BooleanSetting("Падении перла", false),
      new BooleanSetting("Падении трезубца", false),
      new BooleanSetting("Падении стрелы", false),
      new BooleanSetting("Сносе тотема", false)
   );
   public final SliderSetting particleAmountSlider = new SliderSetting("Количество в мире", 10.0F, 2.0F, 40.0F, 1.0F)
      .visible(() -> this.triggerSetting.get("Бездействии"));
   public final SliderSetting particleSpeedSlider = new SliderSetting("Количество при крите", 35.0F, 5.0F, 80.0F, 1.0F)
      .visible(() -> this.triggerSetting.get("Крите"));
   public final BooleanSetting particlesPhysicsSetting = new BooleanSetting("Свечение", true);
   public final ArrayList<ParticlesModule.ParticleEntry> particleList = new ArrayList<>();
   public ClientWorld clientWorld;

   public ParticlesModule() {
      super("Particles", "Добавляет частицы при разных условиях", Category.RENDER);
      this.addSettings(this.shapeSetting, this.triggerSetting, this.particleAmountSlider, this.particleSpeedSlider, this.particlesPhysicsSetting);
   }

   @Override
   public void onDisable() {
      this.particleList.clear();
      super.onDisable();
   }

   public Frustum getFrustum() {
      return IMinecraft.mc.worldRenderer == null ? null : ((WorldRendererAccessor)IMinecraft.mc.worldRenderer).shpak$getFrustum();
   }

   public int brightenParticleColor(int count) {
      int count2 = this.particlesPhysicsSetting.get() ? 30 : 0;
      int count3 = Math.min(255, (count >> 16 & 0xFF) + count2);
      int index = Math.min(255, (count >> 8 & 0xFF) + count2);
      int computedIndex = Math.min(255, (count & 0xFF) + count2);
      return count >>> 24 << 24 | count3 << 16 | index << 8 | computedIndex;
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      long currentTimeMillis = System.currentTimeMillis();
      this.particleList.removeIf(particleEntry -> currentTimeMillis - particleEntry.createdAtMillis >= particleEntry.lifetimeMillis);
      if (!this.particleList.isEmpty() && IMinecraft.mc.world != null) {
         Quaternionf camera = new Quaternionf(event.getCamera().getRotation()).mul(RotationAxis.POSITIVE_X.rotationDegrees(180.0F));
         Vector3f vector = camera.transform(new Vector3f(1.0F, 0.0F, 0.0F));
         Vector3f computedVector = camera.transform(new Vector3f(0.0F, 1.0F, 0.0F));
         Vec3d computedCamera = event.getCamera().getPos();
         Frustum value = this.getFrustum();
         Matrix4f matrices = event.getMatrices().peek().getPositionMatrix();
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

         for (ParticlesModule.ParticleEntry firstParticleEntry : this.particleList) {
            firstParticleEntry.tick();
            double amount = firstParticleEntry.size * 0.5F;
            if (value == null || value.isVisible(getPos(firstParticleEntry.posX, firstParticleEntry.posY, firstParticleEntry.posZ, amount))) {
               float computedAmount = (float)(firstParticleEntry.posX - computedCamera.x);
               float firstAmount = (float)(firstParticleEntry.posY - computedCamera.y);
               float secondAmount = (float)(firstParticleEntry.posZ - computedCamera.z);
               float thirdAmount = vector.x * (float)amount;
               float fourthAmount = vector.y * (float)amount;
               float fifthAmount = vector.z * (float)amount;
               float sixthAmount = computedVector.x * (float)amount;
               float seventhAmount = computedVector.y * (float)amount;
               float eighthAmount = computedVector.z * (float)amount;
               int index = firstParticleEntry.colorValue & 16777215 | (int)(firstParticleEntry.particleAlpha * 255.0F) << 24;
               int computedIndex = this.particlesPhysicsSetting.get() ? 2 : 1;

               for (int firstIndex = 0; firstIndex < computedIndex; firstIndex++) {
                  appendParticleQuad(instance, matrices, computedAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, fifthAmount, sixthAmount, seventhAmount, eighthAmount, this.brightenParticleColor(index));
               }
            }
         }

         BuiltBuffer builtBuffer = instance.endNullable();
         if (builtBuffer != null) {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(770, 1);
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
            RenderSystem.setShaderTexture(0, Identifier.of("shpak", "textures/world_render/" + textureForStyle(this.shapeSetting.getCurrentMode())));
            BufferRenderer.drawWithGlobalProgram(builtBuffer);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
         }
      }
   }

   public static void appendParticleQuad(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, float fifthAmount, float speed, float dist, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int count
   ) {
      bufferBuilder.vertex(matrix4f, fifthAmount - amount - secondAmount, speed - inputAmount - thirdAmount, dist - firstAmount - fourthAmount).texture(0.0F, 0.0F).color(count);
      bufferBuilder.vertex(matrix4f, fifthAmount + amount - secondAmount, speed + inputAmount - thirdAmount, dist + firstAmount - fourthAmount).texture(1.0F, 0.0F).color(count);
      bufferBuilder.vertex(matrix4f, fifthAmount + amount + secondAmount, speed + inputAmount + thirdAmount, dist + firstAmount + fourthAmount).texture(1.0F, 1.0F).color(count);
      bufferBuilder.vertex(matrix4f, fifthAmount - amount + secondAmount, speed - inputAmount + thirdAmount, dist - firstAmount + fourthAmount).texture(0.0F, 1.0F).color(count);
   }

   public boolean shouldSpawnParticle() {
      return this.isEnabled() && this.triggerSetting.get("Сносе тотема");
   }

   public static Box getPos(double firstAmount, double delta, double amount, double inputAmount) {
      return new Box(firstAmount - inputAmount, delta - inputAmount, amount - inputAmount, firstAmount + inputAmount, delta + inputAmount, amount + inputAmount);
   }

   public static String textureForStyle(String text) {
      return switch (text) {
         case "Сердечки" -> "heart.png";
         case "Доллары" -> "dollar.png";
         case "Снежинки" -> "snowflake.png";
         case "Тыковки" -> "pumpkin.png";
         case "Бубенцы" -> "glow.png";
         default -> "star.png";
      };
   }

   public static boolean hasBlockCollision(double amount, double inputAmount, double firstAmount, float secondAmount) {
      double computedAmount = secondAmount * 0.5;
      int index = MathHelper.floor(amount - computedAmount);
      int computedIndex = MathHelper.floor(amount + computedAmount);
      int firstIndex = MathHelper.floor(inputAmount - computedAmount);
      int secondIndex = MathHelper.floor(inputAmount + computedAmount);
      int thirdIndex = MathHelper.floor(firstAmount - computedAmount);
      int fourthIndex = MathHelper.floor(firstAmount + computedAmount);
      Mutable mutable = new Mutable();

      for (int fifthIndex = index; fifthIndex <= computedIndex; fifthIndex++) {
         for (int sixthIndex = firstIndex; sixthIndex <= secondIndex; sixthIndex++) {
            for (int seventhIndex = thirdIndex; seventhIndex <= fourthIndex; seventhIndex++) {
               if (!IMinecraft.mc.world.getBlockState(mutable.set(fifthIndex, sixthIndex, seventhIndex)).isAir()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   public static float randomFloat(float amount, float speed) {
      return amount >= speed ? amount : amount + ThreadLocalRandom.current().nextFloat() * (speed - amount);
   }

   public void spawnJumpParticles() {
      Vec3d x = new Vec3d(IMinecraft.mc.player.getX(), IMinecraft.mc.player.getY() + IMinecraft.mc.player.getHeight() / 2.0, IMinecraft.mc.player.getZ());
      int value = (int)this.particleAmountSlider.getValue();
      this.particleList.ensureCapacity(this.particleList.size() + value);

      for (int index = 0; index < value; index++) {
         double amount = randomFloat(7.0F, 35.0F);
         double angleRadians = Math.toRadians(randomFloat(0.0F, 360.0F));
         double computedAmount = randomFloat(-7.0F, 25.0F);
         Vec3d position = x.add(Math.cos(angleRadians) * amount, computedAmount, Math.sin(angleRadians) * amount);
         if (this.isInFrustum(position.x, position.y, position.z)) {
            long state = (long)randomFloat(1500.0F, 2000.0F);
            double firstAmount = Math.random() < 0.8 ? randomFloat(0.015F, 0.03F) : 0.125;
            double computedAngleRadians = Math.toRadians(randomFloat(0.0F, 360.0F));
            Vec3d vec3d = new Vec3d(Math.cos(computedAngleRadians) * firstAmount, randomFloat((float)(-firstAmount * 0.1F), (float)(firstAmount * 0.1F)), Math.sin(computedAngleRadians) * firstAmount);
            this.spawnParticle(position.x, position.y, position.z, vec3d, TextRenderHelper.getRainbowColor(), 0.4F, state, 3.0F, 5.0E-6F);
         }
      }
   }

   public boolean hasParticles() {
      return IMinecraft.mc.player.input != null && (IMinecraft.mc.player.input.movementForward != 0.0F || IMinecraft.mc.player.input.movementSideways != 0.0F);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.clientWorld != IMinecraft.mc.world) {
            this.particleList.clear();
            this.clientWorld = IMinecraft.mc.world;
         }

         if (this.triggerSetting.get("Беге") && this.hasParticles()) {
            this.spawnMovementParticles();
         }

         for (Entity entity : IMinecraft.mc.world.getEntities()) {
            if (this.triggerSetting.get("Падении перла") && entity instanceof EnderPearlEntity enderPearlEntity && !enderPearlEntity.isOnGround()) {
               this.spawnAmbientParticles(enderPearlEntity.getPos());
            }

            if (this.triggerSetting.get("Падении трезубца") && entity instanceof TridentEntity tridentEntity && this.shouldSpawnEntityTrail(tridentEntity)) {
               this.spawnAmbientParticles(tridentEntity.getPos());
            }

            if (this.triggerSetting.get("Падении стрелы") && entity instanceof ArrowEntity arrowEntity && this.shouldSpawnEntityTrail(arrowEntity)) {
               this.spawnAmbientParticles(arrowEntity.getPos());
            }
         }

         if (this.triggerSetting.get("Бездействии")) {
            this.spawnJumpParticles();
         }
      }
   }

   public boolean shouldSpawnEntityTrail(Entity entity) {
      if (!entity.isOnGround() && !(entity.getVelocity().lengthSquared() <= 1.0E-4)) {
         Vec3d pos = entity.getPos();
         Vec3d velocity = entity.getVelocity().normalize().multiply(0.5);
         return IMinecraft.mc.world.getBlockState(BlockPos.ofFloored(pos)).isAir()
            && IMinecraft.mc.world.getBlockState(BlockPos.ofFloored(pos.add(velocity))).isAir();
      } else {
         return false;
      }
   }

   public boolean isInFrustum(double inputAmount, double delta, double amount) {
      Frustum frustum = this.getFrustum();
      return frustum == null || frustum.isVisible(getPos(inputAmount, delta, amount, 0.5));
   }

   @EventHandler
   public void onEntityHit(EventEntityHit event) {
      if (this.triggerSetting.get("Крите") && event.getTarget() == IMinecraft.mc.player && event.getEntity() != null) {
         if (BlockRaycastUtil.isRaycastEntitiesEnabled() && !(IMinecraft.mc.player.getAttackCooldownProgress(0.5F) < 0.9F)) {
            Entity entity = event.getEntity();
            int value = (int)this.particleSpeedSlider.getValue();
            this.particleList.ensureCapacity(this.particleList.size() + value);

            for (int index = 0; index < value; index++) {
               double posX = entity.getX() + randomFloat(-0.4F, 0.4F);
               double posY = entity.getY() + randomFloat(-0.5F, entity.getHeight() + 0.4F);
               double posZ = entity.getZ() + randomFloat(-0.4F, 0.4F);
               if (this.isInFrustum(posX, posY, posZ)) {
                  float amount = randomFloat(-0.8F, 0.8F) * 2.0F;
                  float computedAmount = randomFloat(-0.25F, 1.4F);
                  float firstAmount = randomFloat(-0.8F, 0.8F) * 2.0F;
                  long state = (long)randomFloat(1000.0F, 1250.0F);
                  this.spawnParticle(
                     posX, posY, posZ, new Vec3d(amount * 0.07F, computedAmount * 0.07F, firstAmount * 0.07F), TextRenderHelper.getRainbowColor(), 0.3F, state, 0.5F, 5.0E-4F
                  );
               }
            }
         }
      }
   }

   public void spawnMovementParticles() {
      Vec3d velocity = IMinecraft.mc.player.getVelocity();
      double amount = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
      Vec3d position;
      if (amount < 0.01) {
         position = IMinecraft.mc.player.getRotationVector().multiply(-1.0);
      } else if (IMinecraft.mc.player.isGliding()) {
         position = velocity.normalize().multiply(-1.0);
      } else {
         position = new Vec3d(-velocity.x / amount, 0.0, -velocity.z / amount);
      }

      double gliding = (IMinecraft.mc.player.isGliding() ? 1.2 : 0.5) + (amount > 0.1 ? amount * 1.5 : 0.0);
      double computedAmount = randomFloat(-0.35F, 0.35F);
      double firstAmount = randomFloat(-0.35F, 0.35F);
      long state = (long)randomFloat(1500.0F, 2000.0F);
      double posX = IMinecraft.mc.player.getX() + position.x * gliding + computedAmount;
      double computedGliding = IMinecraft.mc.player.isGliding()
         ? IMinecraft.mc.player.getY() + IMinecraft.mc.player.getHeight() / 2.0 + position.y * gliding + randomFloat(-0.35F, 0.35F)
         : IMinecraft.mc.player.getY() + randomFloat(0.2F, IMinecraft.mc.player.getHeight() + 0.1F);
      double posZ = IMinecraft.mc.player.getZ() + position.z * gliding + firstAmount;
      if (this.isInFrustum(posX, computedGliding, posZ)) {
         Vec3d vec3d = position.multiply(0.075).add(new Vec3d(randomFloat(-0.01F, 0.01F), randomFloat(-0.05F, 0.01F), randomFloat(-0.01F, 0.01F))).multiply(0.1F);
         this.spawnParticle(posX, computedGliding, posZ, vec3d, TextRenderHelper.getRainbowColor(), 0.3F, state, 3.0F, 5.0E-6F);
      }
   }

   @EventHandler
   public void onAttack(fun.shpak.event.EventAttack event) {
      if (this.triggerSetting.get("Сносе тотема") && event.getTarget() != null) {
         PlayerEntity target = event.getTarget();
         this.particleList.ensureCapacity(this.particleList.size() + 45);

         for (int index = 0; index < 45; index++) {
            double posX = target.getX() + randomFloat(-0.4F, 0.4F);
            double posY = target.getY() + randomFloat(-0.2F, target.getHeight() + 0.4F);
            double posZ = target.getZ() + randomFloat(-0.4F, 0.4F);
            if (this.isInFrustum(posX, posY, posZ)) {
               float amount = randomFloat(-0.8F, 0.8F);
               float computedAmount = randomFloat(-0.25F, 1.4F);
               float firstAmount = randomFloat(-0.8F, 0.8F);
               int colorValue = Math.random() < 0.7 ? -16711936 : -256;
               long state = (long)randomFloat(1000.0F, 1500.0F);
               this.spawnParticle(posX, posY, posZ, new Vec3d(amount * 0.07F, computedAmount * 0.07F, firstAmount * 0.07F), colorValue, 0.3F, state, 0.6F, 2.0E-4);
            }
         }
      }
   }

   public void spawnAmbientParticles(Vec3d position) {
      if (this.isInFrustum(position.x, position.y, position.z)) {
         for (int index = 0; index < 2; index++) {
            double amount = randomFloat(0.1F, 0.35F);
            long state = (long)randomFloat(2000.0F, 2500.0F);
            float computedAmount = randomFloat(0.015F, 0.0375F);
            float firstAmount = randomFloat(0.05F, 0.075F);
            double secondAmount = randomFloat(computedAmount, firstAmount);
            double thirdAmount = secondAmount * 0.4;
            double angleRadians = Math.toRadians(randomFloat(0.0F, 360.0F));
            Vec3d vec3d = new Vec3d(Math.cos(angleRadians) * secondAmount, randomFloat((float)(-thirdAmount), (float)thirdAmount), Math.sin(angleRadians) * secondAmount);
            this.spawnParticle(position.x, position.y + amount, position.z, vec3d, TextRenderHelper.getRainbowColor(), 0.3F, state, 2.0F, 5.0E-5F);
         }
      }
   }

   public void spawnParticle(double inputPosX, double delta, double posZ, Vec3d vec3d, int count, float secondAmount, long inputState, float speed, double amount) {
      if (hasBlockCollision(inputPosX, delta, posZ, secondAmount)) {
         this.particleList.add(new ParticlesModule.ParticleEntry(inputPosX, delta, posZ, vec3d, count, secondAmount, inputState, speed, amount));
      }
   }

   public static final class ParticleEntry {
      public double posX;
      public double posY;
      public double posZ;
      public double velocityX;
      public double velocityY;
      public double velocityZ;
      public final int colorValue;
      public final float size;
      public final float fadeExponent;
      public final long lifetimeMillis;
      public final long createdAtMillis = System.currentTimeMillis();
      public final double gravity;
      public float particleAlpha = 1.0F;
      public long lastUpdateNanos = System.nanoTime();

      public ParticleEntry(double inputPosX, double inputPosY, double inputPosZ, Vec3d position, int inputColorValue, float inputSize, long inputState, float amount, double inputAmount) {
         this.posX = inputPosX;
         this.posY = inputPosY;
         this.posZ = inputPosZ;
         this.velocityX = position.x;
         this.velocityY = position.y;
         this.velocityZ = position.z;
         this.colorValue = inputColorValue;
         this.size = inputSize;
         this.lifetimeMillis = inputState;
         this.fadeExponent = amount;
         this.gravity = inputAmount;
      }

      public void tick() {
         long currentTimeNanos = System.nanoTime();
         double amount = (currentTimeNanos - this.lastUpdateNanos) / 1.0E9;
         this.lastUpdateNanos = currentTimeNanos;
         float currentTimeMillis = Math.min(1.0F, (float)(System.currentTimeMillis() - this.createdAtMillis) / (float)this.lifetimeMillis);
         double computedAmount = Math.pow(1.0 - currentTimeMillis, this.fadeExponent);
         double firstAmount = amount * 60.0;
         double computedPosX = this.posX + this.velocityX * computedAmount * firstAmount;
         if (!ParticlesModule.hasBlockCollision(computedPosX, this.posY, this.posZ, this.size)) {
            this.velocityX *= -0.8;
            computedPosX = this.posX;
         }

         double computedPosY = this.posY + this.velocityY * computedAmount * firstAmount;
         if (!ParticlesModule.hasBlockCollision(computedPosX, computedPosY, this.posZ, this.size)) {
            this.velocityY *= -1.5;
            computedPosY = this.posY;
         }

         double computedPosZ = this.posZ + this.velocityZ * computedAmount * firstAmount;
         if (!ParticlesModule.hasBlockCollision(computedPosX, computedPosY, computedPosZ, this.size)) {
            this.velocityZ *= -0.8;
            computedPosZ = this.posZ;
         }

         this.posX = computedPosX;
         this.posY = computedPosY;
         this.posZ = computedPosZ;
         this.velocityX *= 0.9999;
         this.velocityY = this.velocityY * 0.9999 - this.gravity;
         this.velocityZ *= 0.9999;
         this.particleAlpha = 1.0F - currentTimeMillis;
      }
   }
}
