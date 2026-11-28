package fun.shpak.util.math;

import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.module.combat.MaceHelperModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BaseAuraRotationAlgorithm;
import fun.shpak.util.math.BlockRaycastUtil;
import fun.shpak.util.math.Rotation;
import fun.shpak.util.system.EasingFunctions;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AdaptiveAuraRotation extends BaseAuraRotationAlgorithm {
   public float yawOffset;
   public float adaptiveYawOffset;
   public float pitchOffset;
   public float previousTargetYaw;
   public float adaptivePitchOffset = 1.0F;
   public float aimHeightOffset = 0.21F;
   public int lastProcessedTick = -1;
   public int adaptiveStepTicks;
   public int adaptiveDelayTicks = 2;
   public boolean hasTargetYaw;
   public int adaptiveTicks = -1;
   public int adaptiveHitCounter;
   public float randomYawSpeed;
   public float hitYawJitterAmplitude;
   public float randomPitchSpeed;
   public float minTurnSpeed;
   public float maxTurnSpeed;

   public static final float OFFSET_SMOOTHING = 1.0F - (float)Math.pow(0.44F, 0.24F);
   public static final float YAW_DAMPING = (float)Math.pow(0.8F, 0.24F);
   public static final float TARGET_TURN_SMOOTHING = 1.0F - (float)Math.pow(0.92F, 12.0);
   public static final float TARGET_TURN_DAMPING = (float)Math.pow(0.85F, 12.0);

   @Override
   public boolean hasValidTarget() {
      return false;
   }

   @Override
   public void onTargetAcquired(LivingEntity target) {
      if (target != null && IMinecraft.mc.player != null) {
         float attackRange = AttackAuraModule.INSTANCE.getAttackRange();
         if (super.canAttackTarget && BlockRaycastUtil.getDistanceToEntity(target) < attackRange) {
            this.aimHeightOffset = getPos(0.05F, 0.32F);
         }

         Vec3d eyePos = IMinecraft.mc.player.getEyePos();
         Box boundingBox = target.getBoundingBox();
         Box lengthX = boundingBox.contract(boundingBox.getLengthX() * 0.4, 0.0, boundingBox.getLengthZ() * 0.4);
         int index = eyePos.x > boundingBox.minX && eyePos.x < boundingBox.maxX && eyePos.z > boundingBox.minZ && eyePos.z < boundingBox.maxZ ? 1 : 0;
         float angleDegrees = (float)Math.toDegrees(Math.atan2(boundingBox.getCenter().z - eyePos.z, boundingBox.getCenter().x - eyePos.x)) - 90.0F;
         if (index != 0) {
            this.pitchOffset = this.pitchOffset * TARGET_TURN_DAMPING;
         } else if (this.hasTargetYaw) {
            float amount = MathHelper.clamp(MathHelper.wrapDegrees(angleDegrees - this.previousTargetYaw) / 12.0F, -1.2F, 1.2F);
            this.pitchOffset = this.pitchOffset + (amount - this.pitchOffset) * TARGET_TURN_SMOOTHING;
         }

         this.hasTargetYaw = (index == 0);
         this.previousTargetYaw = angleDegrees;
         double center = Math.hypot(boundingBox.getCenter().x - eyePos.x, boundingBox.getCenter().z - eyePos.z);
         float computedAngleDegrees = (float)Math.toDegrees(Math.atan2(Math.max(boundingBox.getLengthX(), boundingBox.getLengthZ()) * 0.5 + target.getTargetingMargin(), Math.max(0.6, center)));
         float firstAngleDegrees = (float)Math.toDegrees(Math.atan2(boundingBox.getLengthY() * 0.5, Math.max(0.6, center)));
         float computedAmount = getSpeed((float)center, 0.55F, 1.3F, 0.0F, 1.0F);
         if (this.lastProcessedTick != IMinecraft.mc.player.age) {
            this.lastProcessedTick = IMinecraft.mc.player.age;
            if (++this.adaptiveStepTicks >= this.adaptiveDelayTicks) {
               this.adaptiveStepTicks = 0;
               this.adaptiveDelayTicks = (int)getPos(1.0F, 3.99F);
            }

            float firstAmount = MathHelper.sin((this.adaptiveStepTicks + 0.5F) / this.adaptiveDelayTicks * (float) Math.PI);
            this.adaptivePitchOffset = 1.0F + (firstAmount * getPos(1.25F, 1.6F) - 1.0F) * 0.55F;
         }

         int computedIndex = MaceHelperModule.isOnGround() && !IMinecraft.mc.player.isOnGround() ? 1 : 0;
         float secondAmount = computedIndex != 0 ? 1.45F : 1.0F;
         float thirdAmount = secondAmount > 1.0F ? 1.9F : 1.0F;
         float fourthAmount = IMinecraft.mc.player.getYaw() - this.maxTurnSpeed;
         float pitch = MathHelper.clamp(IMinecraft.mc.player.getPitch() + this.minTurnSpeed, -90.0F, 90.0F);
         this.updateHitJitter();

         for (int firstIndex = 0; firstIndex < 50; firstIndex++) {
            float fifthAmount = (firstIndex + 1.0F) / 50.0F;
            float attackCooldownProgress = IMinecraft.mc.player.getAttackCooldownProgress(fifthAmount);
            double value = eyePos.x - MathHelper.sin(fourthAmount * (float) (Math.PI / 180.0)) * center;
            double computedValue = eyePos.z + MathHelper.cos(fourthAmount * (float) (Math.PI / 180.0)) * center;
            double sixthAmount = MathHelper.clamp(value, lengthX.minX, lengthX.maxX) - eyePos.x;
            double seventhAmount = MathHelper.clamp(computedValue, lengthX.minZ, lengthX.maxZ) - eyePos.z;
            double eighthAmount = Math.max(0.6, Math.hypot(sixthAmount, seventhAmount));
            float secondAngleDegrees = MathHelper.wrapDegrees((float)Math.toDegrees(Math.atan2(seventhAmount, sixthAmount)) - 90.0F - fourthAmount);
            float thirdAngleDegrees = (float)(-Math.toDegrees(Math.atan2(boundingBox.getCenter().y + this.aimHeightOffset - eyePos.y, eighthAmount))) - pitch;
            float ninthAmount = Math.abs(MathHelper.wrapDegrees(angleDegrees - fourthAmount));
            float tenthAmount = Math.abs(thirdAngleDegrees);
            int secondIndex = index == 0 && (!(ninthAmount < computedAngleDegrees) || !(tenthAmount < firstAngleDegrees)) ? 0 : 1;
            int thirdIndex = super.canAttackTarget && secondIndex == 0 ? 1 : 0;
            int fourthIndex = thirdIndex != 0 || index == 0 && !(ninthAmount < computedAngleDegrees * 0.4F) ? 0 : 1;
            float eleventhAmount = Math.abs(secondAngleDegrees);
            float twelfthAmount = this.predictAttackCooldown(attackCooldownProgress);
            float thirteenthAmount = getSpeed(eleventhAmount, 25.0F, 90.0F, 0.12F, 0.75F);
            float maximum = (thirdIndex != 0 ? 49.0F : 38.0F) * secondAmount;
            float computedMaximum = (thirdIndex != 0 ? 10.0F : 7.0F) * thirdAmount;
            float fourteenthAmount = (thirdIndex != 0 ? 1.28F : getSpeed(eleventhAmount, 15.0F, 90.0F, 1.05F, 0.62F) * Math.max(twelfthAmount, thirteenthAmount)) * secondAmount;
            float fifteenthAmount = (thirdIndex != 0 ? 0.9F : 0.32F * twelfthAmount) * thirdAmount;
            if (fourthIndex != 0) {
               this.yawOffset = this.yawOffset * YAW_DAMPING;
            } else {
               float sixteenthAmount = 1.0F + MathHelper.sin(IMinecraft.mc.player.age * 0.47F + fifthAmount) * 0.08F + getPos(-0.05F, 0.05F);
               float seventeenthAmount = MathHelper.clamp(secondAngleDegrees * fourteenthAmount * sixteenthAmount + this.pitchOffset * 10.8F * computedAmount, -maximum, maximum) / 50.0F;
               this.yawOffset = this.yawOffset + (seventeenthAmount - this.yawOffset) * OFFSET_SMOOTHING;
            }

            float eighteenthAmount = 1.0F + MathHelper.cos(IMinecraft.mc.player.age * 0.29F + fifthAmount) * 0.1F + getPos(-0.06F, 0.06F);
            float nineteenthAmount = MathHelper.clamp(thirdAngleDegrees * fifteenthAmount * eighteenthAmount, -computedMaximum, computedMaximum) / 50.0F;
            this.adaptiveYawOffset = this.adaptiveYawOffset + (nineteenthAmount - this.adaptiveYawOffset) * OFFSET_SMOOTHING;
            fourthAmount += this.yawOffset * (thirdIndex != 0 ? Math.max(0.9F, this.adaptivePitchOffset) : this.adaptivePitchOffset);
            pitch = MathHelper.clamp(pitch + this.adaptiveYawOffset, -90.0F, 90.0F);
         }

         this.applyAuraRotation(
            target,
            new Rotation(MathHelper.wrapDegrees(fourthAmount + this.maxTurnSpeed), MathHelper.clamp(pitch - this.minTurnSpeed, -90.0F, 90.0F)),
            360.0F,
            360.0F,
            180.0F,
            180.0F,
            1,
            1,
            AttackAuraModule.hitDelaySetting.get()
         );
      }
   }

   @Override
   public void resetAuraRotation() {
      this.adaptiveTicks = 0;
      this.adaptiveHitCounter = ThreadLocalRandom.current().nextInt(1, 3);
      this.randomYawSpeed = getPos(2.4F, 4.6F);
      this.hitYawJitterAmplitude = this.randomYawSpeed * getPos(-0.3F, 0.3F);
      this.randomPitchSpeed = getPos(0.58F, 0.72F);
   }

   public void updateHitJitter() {
      float amount = 0.0F;
      if (this.adaptiveTicks >= 0) {
         this.adaptiveTicks++;
         if (this.adaptiveTicks <= this.adaptiveHitCounter) {
            amount = MathHelper.sin((float)this.adaptiveTicks / this.adaptiveHitCounter * (float) (Math.PI / 2));
         } else {
            amount = (float)Math.pow(this.randomPitchSpeed, this.adaptiveTicks - this.adaptiveHitCounter);
         }

         if (amount < 0.03F) {
            amount = 0.0F;
            this.adaptiveTicks = -1;
         }
      }

      this.minTurnSpeed = this.randomYawSpeed * amount;
      this.maxTurnSpeed = this.hitYawJitterAmplitude * amount;
   }

   public float predictAttackCooldown(float progress) {
      float cooldownRate = Math.max(1.0F, IMinecraft.mc.player.getAttackCooldownProgressPerTick());
      float nextProgress = Math.min(1.0F, progress + 2.5F / cooldownRate);
      double attributeValue = IMinecraft.mc.player.getAttributeValue(EntityAttributes.ATTACK_SPEED);
      if (attributeValue > 1.6) {
         nextProgress *= (float)(1.6 / attributeValue);
      }

      double delta = attributeValue < 2.0 ? EasingFunctions.easeInBack.ease(nextProgress) : EasingFunctions.easeInOutQuart.ease(nextProgress);
      return MathHelper.clamp((1.0F + 29.0F * (float)delta) / 30.0F, 0.05F, 1.0F);
   }

   @Override
   public void updateRotation() {
      this.yawOffset = 0.0F;
      this.adaptiveYawOffset = 0.0F;
      this.pitchOffset = 0.0F;
      this.adaptivePitchOffset = 1.0F;
      this.lastProcessedTick = -1;
      this.adaptiveStepTicks = 0;
      this.adaptiveDelayTicks = 2;
      this.aimHeightOffset = 0.21F;
      this.hasTargetYaw = false;
      this.adaptiveTicks = -1;
      this.minTurnSpeed = 0.0F;
      this.maxTurnSpeed = 0.0F;
   }

   public static float getPos(float minVal, float maxVal) {
      return minVal + ThreadLocalRandom.current().nextFloat() * (maxVal - minVal);
   }

   public static float getSpeed(float amount, float inputAmount, float firstAmount, float speed, float secondAmount) {
      if (amount <= inputAmount) {
         return speed;
      } else {
         return amount >= firstAmount ? secondAmount : speed + (amount - inputAmount) / (firstAmount - inputAmount) * (secondAmount - speed);
      }
   }
}
