package fun.shpak.util.math;

import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.module.combat.MaceHelperModule;
import fun.shpak.util.math.MouseSensitivityQuantizer;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.EasingFunctions;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class HumanizedAuraRotation extends BaseAuraRotationAlgorithm {

   public float jitterYaw;
   public float jitterPitch;
   public float humanizedSpeedFactor;
   public long milliTimer;
   public long jitterHoldMillis;
   public float humanizedSpeed;
   public float smoothSpeed;
   public float yawAcceleration;
   public float pitchAcceleration;
   public float yawVelocity;
   public float pitchVelocity;
   public float maxTurnSpeed;
   public long lastAccelerationChangeMillis;
   public long accelerationIntervalMillis;
   public long humanizedAimTimer;
   public long rotationTimer;
   public float smoothYaw;
   public float smoothPitch;
   public float aimOffsetX;
   public float aimOffsetZ;

   @Override
   public void onTargetAcquired(LivingEntity livingEntity) {
      if (livingEntity != null && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         AttackAuraModule attackAuraModule = AttackAuraModule.INSTANCE;
         long computedHumanizedAimTimer = System.currentTimeMillis();
         int index = !isOnGround() && (!MaceHelperModule.isOnGround() || IMinecraft.mc.player.isOnGround()) ? 0 : 1;
         float attackRange = attackAuraModule.getAttackRange();
         if (this.humanizedAimTimer == 0L) {
            this.humanizedAimTimer = computedHumanizedAimTimer;
         }

         if (this.smoothPitch == 0.0F) {
            this.smoothPitch = randomFloat(0.34F, 0.65F);
         }

         if (computedHumanizedAimTimer - this.lastAccelerationChangeMillis > this.accelerationIntervalMillis) {
            this.lastAccelerationChangeMillis = computedHumanizedAimTimer;
            this.accelerationIntervalMillis = (long)randomFloat(25.0F, 50.0F);
            this.yawAcceleration = randomFloat(142.0F, 200.0F);
            this.pitchAcceleration = randomFloat(34.0F, 54.0F);
            this.yawVelocity = randomFloat(7.0F, 14.0F);
            this.pitchVelocity = randomFloat(0.04F, 0.12F) * (ThreadLocalRandom.current().nextBoolean() ? 1.0F : -1.0F);
            this.maxTurnSpeed = randomFloat(0.4F, 0.9F);
         }

         int y = index == 0 || !(livingEntity.getY() >= IMinecraft.mc.player.getY() - 0.3) && !(livingEntity.getY() - livingEntity.prevY > 0.05) ? 0 : 1;
         double seventhAmount = index != 0 ? (y != 0 ? 0.25 : 0.9) : this.smoothPitch;
         Vec3d cameraPosVec = IMinecraft.mc.player.getCameraPosVec(IMinecraft.mc.getRenderTickCounter().getTickDelta(false));
         Vec3d position = getTargetAimPoint(livingEntity, seventhAmount, index != 0 ? 0.0 : this.aimOffsetX, 0.0, index != 0 ? 0.0 : this.aimOffsetZ).subtract(cameraPosVec).normalize();
         float computedJitterPitch = (float)Math.toDegrees(Math.atan2(-position.x, position.z));
         float computedHumanizedSpeedFactor = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(position.y, Math.hypot(position.x, position.z))), -90.0, 90.0);
         float yaw = IMinecraft.mc.player.getYaw();
         float pitch = IMinecraft.mc.player.getPitch();
         byte byteValue = 0;
         if (this.jitterYaw > getSpeed(0.43F, 0.75F)) {
            byteValue = 1;
            this.jitterYaw = getSpeed(0.13F, 0.25F);
         }

         if (byteValue != 0) {
            this.jitterPitch = computedJitterPitch;
            this.humanizedSpeedFactor = computedHumanizedSpeedFactor;
         } else if (computedHumanizedAimTimer - this.milliTimer < this.jitterHoldMillis) {
            computedJitterPitch = this.jitterPitch;
            computedHumanizedSpeedFactor = this.humanizedSpeedFactor;
         }

         Rotation rotation = new Rotation(yaw, pitch);
         if (rayIntersectsBox(IMinecraft.mc.player.getEyePos(), rotation.getDirectionVector(), livingEntity.getBoundingBox(), attackRange + 1.0)) {
            if (this.rotationTimer == 0L) {
               this.rotationTimer = computedHumanizedAimTimer;
            }
         } else {
            this.rotationTimer = 0L;
         }

         float computedSmoothYaw = MathHelper.clamp(((float)(this.rotationTimer == 0L ? 0L : computedHumanizedAimTimer - this.rotationTimer) - 250.0F) / 300.0F, 0.0F, 1.0F);
         if (computedSmoothYaw >= this.smoothYaw) {
            this.smoothYaw = computedSmoothYaw;
         } else {
            this.smoothYaw = this.smoothYaw + (computedSmoothYaw - this.smoothYaw) * 4.0F;
         }

         float amount = MathHelper.wrapDegrees(computedJitterPitch - yaw);
         float computedAmount = computedHumanizedSpeedFactor - pitch;
         float firstAmount = (float)Math.hypot(amount, computedAmount);
         float secondAmount = this.yawAcceleration
            * (float)EasingFunctions.linear.ease(MathHelper.clamp(firstAmount / this.pitchAcceleration, 0.0F, 1.0F))
            * MathHelper.lerp(MathHelper.clamp((float)(computedHumanizedAimTimer - this.humanizedAimTimer) / 220.0F, 0.0F, 1.0F), 0.78F, 1.0F)
            * (1.0F - MathHelper.clamp(this.smoothYaw, 0.0F, 1.0F) * (index != 0 ? 0.35F : 1.0F))
            * (byteValue != 0 ? 1.25F : 1.0F)
            * (y != 0 ? 2.2F : (index != 0 ? 1.8F : 1.0F))
            * (IMinecraft.mc.player.handSwingTicks > getSpeed(0.2F, 0.4F) && index == 0 ? 0.5F : 1.0F);
         float thirdAmount = this.yawVelocity * (byteValue != 0 ? 4.0F : 1.0F) * (y != 0 ? 2.0F : (index != 0 ? 1.5F : 1.0F));
         float fourthAmount = isValidTargetEntity(livingEntity) ? 2.0F : 1.0F;
         float fifthAmount = firstAmount < 0.001F ? 0.0F : amount / firstAmount;
         float sixthAmount = firstAmount < 0.001F ? 0.0F : computedAmount / firstAmount;
         this.humanizedSpeed = this.humanizedSpeed
            + MathHelper.clamp(secondAmount * fifthAmount * 1.25F / fourthAmount - this.humanizedSpeed, -thirdAmount * (index != 0 ? 0.6F : 1.2F), thirdAmount * (index != 0 ? 0.6F : 1.2F));
         this.smoothSpeed = this.smoothSpeed
            + MathHelper.clamp(secondAmount * sixthAmount + this.humanizedSpeed * this.pitchVelocity - this.smoothSpeed, -thirdAmount * 0.68F, thirdAmount * 0.68F);
         this.humanizedSpeed = MathHelper.clamp(this.humanizedSpeed, -Math.abs(amount), Math.abs(amount));
         this.smoothSpeed = MathHelper.clamp(
            this.smoothSpeed,
            -Math.abs(computedAmount) - Math.abs(this.humanizedSpeed * this.pitchVelocity),
            Math.abs(computedAmount) + Math.abs(this.humanizedSpeed * this.pitchVelocity)
         );
         if (firstAmount < this.maxTurnSpeed) {
            this.humanizedSpeed = this.smoothSpeed = 0.0F;
         }

         Rotation computedRotation = new Rotation(computedJitterPitch, computedHumanizedSpeedFactor);
         float currentYaw = Math.min(Math.abs(this.humanizedSpeed), getYawDifference(computedRotation, index != 0 ? 0.8F : 1.0F, index != 0 ? 1.2F : 1.5F))
            * (y != 0 ? 2.2F : (index != 0 ? 1.9F : 1.0F));
         float currentPitch = Math.min(
               Math.abs(this.smoothSpeed),
               calculateAngleDelta(computedRotation, y != 0 ? 1.0F : (index != 0 ? 1.5F : 2.5F), y != 0 ? 1.8F : (index != 0 ? 2.5F : 4.0F))
            )
            * (y != 0 ? 2.4F : (index != 0 ? 1.9F : 1.0F));
         if (index != 0 && y == 0) {
            currentYaw *= 2.0F;
            currentPitch *= 2.0F;
         }

         this.applyAuraRotationParams(computedRotation, currentYaw, currentPitch, 25.0F, 25.0F, 1, 1, this.canRotate());
      }
   }

   public static boolean isOnGround() {
      return IMinecraft.mc.player != null && IMinecraft.mc.player.getMainHandStack().isOf(Items.MACE) && !IMinecraft.mc.player.isOnGround();
   }

   public static Vec3d getTargetAimPoint(LivingEntity livingEntity, double firstAmount, double delta, double amount, double inputAmount) {
      return livingEntity.getPos().add(delta, MathHelper.clamp(livingEntity.getHeight() * firstAmount + amount, 0.1, Math.max(0.1, livingEntity.getHeight() - 0.1)), inputAmount);
   }

   @Override
   public void updateRotation() {
      this.jitterYaw = 0.0F;
      this.jitterPitch = this.humanizedSpeedFactor = 0.0F;
      this.milliTimer = this.jitterHoldMillis = 0L;
      this.humanizedSpeed = this.smoothSpeed = 0.0F;
      this.lastAccelerationChangeMillis = this.accelerationIntervalMillis = 0L;
      this.humanizedAimTimer = 0L;
      this.rotationTimer = 0L;
      this.smoothYaw = 0.0F;
      this.smoothPitch = 0.0F;
      this.aimOffsetX = this.aimOffsetZ = 0.0F;
   }

   public static float randomFloat(float minVal, float maxVal) {
      return minVal + ThreadLocalRandom.current().nextFloat() * (maxVal - minVal);
   }

   public static float getSpeed(float minVal, float maxVal) {
      return RandomVectorMath.randomBetween(minVal, maxVal);
   }

   public static boolean rayIntersectsBox(Vec3d position, Vec3d inputPosition, Box boundingBox, double amount) {
      double computedAmount = 0.0;
      double firstAmount = amount;

      for (int index = 0; index < 3; index++) {
         double secondAmount = index == 0 ? inputPosition.x : (index == 1 ? inputPosition.y : inputPosition.z);
         double thirdAmount = index == 0 ? position.x : (index == 1 ? position.y : position.z);
         double fourthAmount = index == 0 ? boundingBox.minX : (index == 1 ? boundingBox.minY : boundingBox.minZ);
         double fifthAmount = index == 0 ? boundingBox.maxX : (index == 1 ? boundingBox.maxY : boundingBox.maxZ);
         if (Math.abs(secondAmount) < 1.0E-9) {
            if (thirdAmount < fourthAmount || thirdAmount > fifthAmount) {
               return false;
            }
         } else {
            double sixthAmount = 1.0 / secondAmount;
            double seventhAmount = (fourthAmount - thirdAmount) * sixthAmount;
            double eighthAmount = (fifthAmount - thirdAmount) * sixthAmount;
            if (seventhAmount > eighthAmount) {
               double ninthAmount = seventhAmount;
               seventhAmount = eighthAmount;
               eighthAmount = ninthAmount;
            }

            computedAmount = Math.max(computedAmount, seventhAmount);
            firstAmount = Math.min(firstAmount, eighthAmount);
            if (computedAmount > firstAmount) {
               return false;
            }
         }
      }

      return firstAmount >= 0.0 && computedAmount <= amount;
   }

   public static boolean isValidTargetEntity(LivingEntity livingEntity) {
      return IMinecraft.mc.player.getBoundingBox().intersects(livingEntity.getBoundingBox());
   }

   public static float calculateAngleDelta(Rotation rotation, float minVal, float maxVal) {
      return IMinecraft.mc.player == null
         ? 360.0F
         : Math.max(fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep(), Math.abs(rotation.getPitch() - IMinecraft.mc.player.getPitch()) / Math.max(1.0F, randomFloat(minVal, maxVal)));
   }

   public static float getYawDifference(Rotation rotation, float minVal, float maxVal) {
      return IMinecraft.mc.player == null
         ? 360.0F
         : Math.max(
            fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep(),
            Math.abs(MathHelper.wrapDegrees(rotation.getYaw() - IMinecraft.mc.player.getYaw())) / Math.max(1.0F, randomFloat(minVal, maxVal))
         );
   }

   @Override
   public double raycast() {
      return 1.5;
   }

   @Override
   public void resetAuraRotation() {
      this.jitterYaw = getSpeed(1.9F, 2.3F);
      this.milliTimer = System.currentTimeMillis();
      this.jitterHoldMillis = (long)ThreadLocalRandom.current().nextDouble(180.0, 240.0);
      this.smoothPitch = randomFloat(0.54F, 0.72F);
      this.aimOffsetX = randomFloat(-0.12F, 0.12F);
      this.aimOffsetZ = randomFloat(-0.12F, 0.12F);
   }
}
