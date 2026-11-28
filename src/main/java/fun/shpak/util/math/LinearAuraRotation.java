package fun.shpak.util.math;

import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BaseAuraRotationAlgorithm;
import fun.shpak.util.math.Rotation;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class LinearAuraRotation extends BaseAuraRotationAlgorithm {

   public final RotationSmoother rotationJitter = new RotationSmoother();
   public LivingEntity previousTarget;
   public int lastProcessedTick = -1;
   public int rotationSteps = 99;
   public Float randomizedYaw;
   public Float randomizedPitch;

   @Override
   public void updateRotation() {
      this.previousTarget = null;
      this.lastProcessedTick = -1;
      this.rotationSteps = 99;
      this.randomizedYaw = null;
      this.randomizedPitch = null;
      this.rotationJitter.reset();
   }

   @Override
   public void resetAuraRotation() {
      this.rotationSteps = 0;
   }

   @Override
   public void onTargetAcquired(LivingEntity target) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && target != null) {
         if (this.previousTarget != target) {
            this.previousTarget = target;
            this.randomizedYaw = null;
            this.randomizedPitch = null;
            this.rotationJitter.reset();
            this.rotationSteps = 99;
         }

         if (IMinecraft.mc.player.age != this.lastProcessedTick) {
            this.lastProcessedTick = IMinecraft.mc.player.age;
            if (this.rotationSteps < 99) {
               this.rotationSteps++;
            }

            Box boundingBox = target.getBoundingBox();
            Vec3d eyePos = IMinecraft.mc.player.getEyePos();
            Vec3d center = new Vec3d(boundingBox.getCenter().x, boundingBox.minY + boundingBox.getLengthY() * 0.75, boundingBox.getCenter().z).subtract(eyePos);
            float angleDegrees = (float)MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(center.z, center.x)) - 90.0);
            float computedAngleDegrees = MathHelper.clamp((float)(-Math.toDegrees(Math.atan2(center.y, center.horizontalLength()))), -90.0F, 90.0F);
            float amount;
            float pitch;
            if (super.canAttackTarget) {
               amount = angleDegrees;
               pitch = computedAngleDegrees;
               this.randomizeAimOffsets(angleDegrees, computedAngleDegrees);
            } else {
               int index = this.randomizedYaw != null && this.rotationSteps < 9 ? 1 : 0;
               float yaw = index != 0 ? this.randomizedYaw : IMinecraft.mc.player.getYaw();
               float computedPitch = index != 0 ? this.randomizedPitch : IMinecraft.mc.player.getPitch();
               amount = this.rotationJitter.applyYawJitter(yaw);
               pitch = this.rotationJitter.smoothPitchAngle(computedPitch);
            }

            this.applyAuraRotation(
               target, new Rotation(MathHelper.wrapDegrees(amount), pitch), 360.0F, 360.0F, 180.0F, 180.0F, 1, 1, AttackAuraModule.hitDelaySetting.get()
            );
         }
      }
   }

   public void randomizeAimOffsets(float amount, float inputAmount) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      float computedAmount = (random.nextBoolean() ? 1.0F : -1.0F) * random.nextFloat(18.0F, 24.0F);
      float firstAmount = random.nextFloat(12.0F, 16.0F);
      int index = inputAmount + firstAmount <= 90.0F ? 1 : 0;
      int computedIndex = inputAmount - firstAmount >= -90.0F ? 1 : 0;
      float secondAmount = index != 0 && computedIndex != 0 ? (random.nextBoolean() ? 1.0F : -1.0F) : (computedIndex != 0 ? -1.0F : 1.0F);
      this.randomizedYaw = MathHelper.wrapDegrees(amount + computedAmount);
      this.randomizedPitch = MathHelper.clamp(inputAmount + secondAmount * firstAmount, -90.0F, 90.0F);
   }
}
