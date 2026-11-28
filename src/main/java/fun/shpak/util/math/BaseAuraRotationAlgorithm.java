package fun.shpak.util.math;

import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.util.math.RaycastUtil;
import fun.shpak.util.math.MouseSensitivityQuantizer;
import fun.shpak.util.IMinecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

public abstract class BaseAuraRotationAlgorithm implements IMinecraft {
   public Vec2f vec2f = Vec2f.ZERO;
   public boolean canAttackTarget;
   public int lastProcessedTick = -1;

   public void onTargetAcquired(LivingEntity livingEntity) {
      Rotation rotation = this.calculateRotation(livingEntity);
      if (rotation != null) {
         this.setTargetRotation(livingEntity, rotation);
      }
   }

   public Rotation calculateRotation(LivingEntity target) {
      return null;
   }

   public boolean updatesOncePerTick() {
      return false;
   }

   public final void setTargetRotation(LivingEntity livingEntity, Rotation rotation) {
      this.applyAuraRotation(
         livingEntity,
         rotation,
         this.getYawStep(),
         this.getPitchStep(),
         this.getYawSmoothing(),
         this.getPitchSmoothing(),
         this.getRotationSpeed(),
         this.getRotationRandomness(),
         this.canRotate()
      );
   }

   public static Rotation calculateRotationToVec(Vec3d vec3d) {
      return RaycastUtil.calculateRaycastRotation(vec3d.subtract(IMinecraft.mc.player.getEyePos()));
   }

   public Rotation calculateRotationToEntity(LivingEntity target) {
      if (IMinecraft.mc.player != null && target != null) {
         Vec3d eyePos = IMinecraft.mc.player.getEyePos();
         Box boundingBox = target.getBoundingBox();
         double y = MathHelper.clamp(eyePos.y, boundingBox.minY + boundingBox.getLengthY() * 0.3, boundingBox.maxY - boundingBox.getLengthY() * 0.15);
         return calculateRotationToVec(new Vec3d(boundingBox.getCenter().x, y, boundingBox.getCenter().z));
      } else {
         return null;
      }
   }

   public int getRotationRandomness() {
      return 1;
   }

   public boolean canRotate() {
      return AttackAuraModule.hitDelaySetting.get();
   }

   public float getPitchSmoothing() {
      return 360.0F;
   }

   public final void applyAuraRotationParams(Rotation targetRot, float minYawSpeed, float maxYawSpeed, float minPitchSpeed, float maxPitchSpeed, int priority, int steps, boolean enabled) {
      fun.shpak.manager.rotation.RotationController.applyRotation(targetRot, minYawSpeed, maxYawSpeed, minPitchSpeed, maxPitchSpeed, priority, steps, enabled);
      this.vec2f = new Vec2f(targetRot.getYaw(), targetRot.getPitch());
   }

   public float getYawSmoothing() {
      return 360.0F;
   }

   public static Vec2f clampRotationAngle(float x, float y) {
      if (IMinecraft.mc.player == null) {
         return new Vec2f(x, y);
      } else if ((x != -90.0F || y != 90.0F) && x != -180.0F) {
         float sensitivityMultiplier = fun.shpak.util.math.MouseSensitivityQuantizer.getSensitivityMultiplier();
         x -= x % sensitivityMultiplier;
         y -= y % sensitivityMultiplier;
         return new Vec2f(x, y);
      } else {
         return new Vec2f(IMinecraft.mc.player.getYaw(), IMinecraft.mc.player.getPitch());
      }
   }

   public void updateRotation() {
   }

   public float getYawStep() {
      return 360.0F;
   }

   public final void applyAuraRotation(LivingEntity target, Rotation targetRot, float minYawSpeed, float maxYawSpeed, float minPitchSpeed, float maxPitchSpeed, int priority, int steps, boolean enabled) {
      fun.shpak.manager.rotation.RotationController.applyRotation(targetRot, minYawSpeed, maxYawSpeed, minPitchSpeed, maxPitchSpeed, priority, steps, enabled);
      this.vec2f = new Vec2f(targetRot.getYaw(), targetRot.getPitch());
   }

   public float getPitchStep() {
      return 360.0F;
   }

   public int getRotationSpeed() {
      return 1;
   }

   public final void trackTarget(LivingEntity livingEntity) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && livingEntity != null) {
         if (!this.updatesOncePerTick()) {
            if (IMinecraft.mc.player.age == this.lastProcessedTick) {
               return;
            }

            this.lastProcessedTick = IMinecraft.mc.player.age;
         }

         this.onTargetAcquired(livingEntity);
      }
   }

   public boolean hasValidTarget() {
      return true;
   }

   public double raycast() {
      return 1.0;
   }

   public void resetAuraRotation() {
   }
}
