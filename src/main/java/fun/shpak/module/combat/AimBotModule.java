package fun.shpak.module.combat;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender2D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.math.MouseSensitivityQuantizer;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AimBotModule extends Module {
   public static final AimBotModule INSTANCE = new AimBotModule();
   public final SliderSetting yawSetting = new SliderSetting("Скорость Yaw", 60.0F, 1.0F, 100.0F, 1.0F);
   public final SliderSetting pitchSetting = new SliderSetting("Скорость Pitch", 50.0F, 1.0F, 100.0F, 1.0F);
   public final SliderSetting smoothSetting = new SliderSetting("Сглаживание", 30.0F, 0.0F, 100.0F, 1.0F);
   public final SliderSetting fOVSetting = new SliderSetting("FOV", 90.0F, 10.0F, 180.0F, 1.0F);
   public final SliderSetting rangeSetting = new SliderSetting("Дальность", 4.0F, 1.0F, 6.0F, 0.1F);
   public final SliderSetting aimHeightSetting = new SliderSetting("Высота прицела", 80.0F, 0.0F, 100.0F, 1.0F);
   public final fun.shpak.setting.MultiToggleSetting conditionsSetting = new fun.shpak.setting.MultiToggleSetting(
      "Условия",
      new BooleanSetting("Не при еде", true),
      new BooleanSetting("Только меч", true),
      new BooleanSetting("Не в инвентаре", true),
      new BooleanSetting("Не при использовании", true)
   );
   public final fun.shpak.setting.MultiToggleSetting aimTargetMode = new fun.shpak.setting.MultiToggleSetting(
      "Тип таргета",
      new BooleanSetting("Players", true),
      new BooleanSetting("Mobs", false),
      new BooleanSetting("Animals", false),
      new BooleanSetting("Friends", false),
      new BooleanSetting("Armor Stand", false)
   );
   public final fun.shpak.setting.SingleModeSetting prioritySetting = new fun.shpak.setting.SingleModeSetting("Приоритет", "Угол", "Дистанция", "Здоровье", "Угол", "Никакой");
   public LivingEntity targetEntity;
   public Vec3d targetAimPos;
   public long aimTimer;

   public AimBotModule() {
      super("AimBot", "Плавно наводит прицел на выбранную цель", Category.COMBAT);
      this.addSettings(
         this.yawSetting,
         this.pitchSetting,
         this.smoothSetting,
         this.fOVSetting,
         this.rangeSetting,
         this.aimHeightSetting,
         this.conditionsSetting,
         this.aimTargetMode,
         this.prioritySetting
      );
   }

   public double getAngleDistance(LivingEntity livingEntity) {
      Vec3d targetPos = this.calculateAimPos(livingEntity);
      Vec3d eyePos = IMinecraft.mc.player.getEyePos();
      double deltaX = targetPos.x - eyePos.x;
      double deltaY = targetPos.y - eyePos.y;
      double deltaZ = targetPos.z - eyePos.z;
      float targetYaw = (float)Math.toDegrees(Math.atan2(-deltaX, deltaZ));
      float targetPitch = (float)(-Math.toDegrees(Math.atan2(deltaY, Math.hypot(deltaX, deltaZ))));
      float yawDiff = MathHelper.wrapDegrees(IMinecraft.mc.player.getYaw() - targetYaw);
      float pitchDiff = IMinecraft.mc.player.getPitch() - targetPitch;
      return Math.hypot(yawDiff, pitchDiff);
   }

   public double calculatePriorityScore(LivingEntity target, double amount) {
      return switch (this.prioritySetting.getCurrentMode()) {
         case "Дистанция" -> target.getBoundingBox().getCenter().squaredDistanceTo(IMinecraft.mc.player.getEyePos());
         case "Здоровье" -> target.getHealth();
         default -> amount;
      };
   }

   public boolean isValidTarget(LivingEntity target) {
      if (target == null || target == IMinecraft.mc.player || !target.isAlive() || target.getHealth() <= 0.0F) {
         return false;
      } else if (target instanceof PlayerEntity player) {
         boolean friend = Shpak.INSTANCE.friendStorage.isFriend(player.getName().getString());
         return this.aimTargetMode.get("Players") && (this.aimTargetMode.get("Friends") || !friend);
      } else if (target instanceof AnimalEntity) {
         return this.aimTargetMode.get("Animals");
      } else if (target instanceof MobEntity) {
         return this.aimTargetMode.get("Mobs");
      } else {
         return target instanceof ArmorStandEntity ? this.aimTargetMode.get("Armor Stand") : false;
      }
   }

   public Vec3d calculateAimPos(LivingEntity livingEntity) {
      Box box = livingEntity.getBoundingBox();
      double height = box.maxY - box.minY;
      double targetY = box.minY + height * (this.aimHeightSetting.getValue() / 100.0);
      return new Vec3d(
         clampCoord(MathHelper.lerp(0.5, box.minX, box.maxX), box.minX, box.maxX),
         clampCoord(targetY, box.minY, box.maxY),
         clampCoord(MathHelper.lerp(0.5, box.minZ, box.maxZ), box.minZ, box.maxZ)
      );
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      this.updateTarget();
   }

   public LivingEntity getCurrentTarget() {
      return this.isEnabled() ? this.targetEntity : null;
   }

   public void updateTarget() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && this.canAim()) {
         LivingEntity computedTargetEntity = this.targetEntity;
         this.targetEntity = this.findTarget();
         if (this.targetEntity != computedTargetEntity) {
            this.targetAimPos = null;
         }
      } else {
         this.targetEntity = null;
         this.targetAimPos = null;
      }
   }

   public float quantizeAimStep(float angleStep) {
      float aimStep = fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep();
      return aimStep <= 0.0F ? angleStep : Math.round(angleStep / aimStep) * aimStep;
   }

   public float calculateSpeed(float angleDiff, float speedSetting, float deltaTime) {
      float smoothFactor = 1.0F - this.smoothSetting.getValue() / 100.0F * 0.7F;
      float clampedSpeed = MathHelper.clamp((0.08F + speedSetting / 100.0F * 0.9F) * smoothFactor, 0.0F, 0.99F);
      float stepFactor = 1.0F - (float)Math.pow(1.0F - clampedSpeed, deltaTime / 50.0F);
      return this.quantizeAimStep(angleDiff * stepFactor);
   }

   public boolean isEating() {
      if (!IMinecraft.mc.player.isUsingItem()) {
         return false;
      }

      ItemStack itemStack = IMinecraft.mc.player.getActiveItem();
      return itemStack.contains(DataComponentTypes.FOOD);
   }

   public boolean canAim() {
      if (IMinecraft.mc.player == null) {
         return false;
      } else if (this.conditionsSetting.get("Не в инвентаре") && IMinecraft.mc.currentScreen != null) {
         return false;
      } else if (this.conditionsSetting.get("Не при еде") && this.isEating()) {
         return false;
      } else {
         return this.conditionsSetting.get("Не при использовании") && IMinecraft.mc.player.isUsingItem()
            ? false
            : !this.conditionsSetting.get("Только меч") || IMinecraft.mc.player.getMainHandStack().isIn(ItemTags.SWORDS);
      }
   }

   public static double clampCoord(double value, double min, double max) {
      return Math.max(min + 0.05, Math.min(max - 0.05, value));
   }

   @EventHandler
   public void onRender2D(EventRender2D event) {
      this.aimAtTarget();
   }

   public void aimAtTarget() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && this.targetEntity != null && !IMinecraft.mc.isPaused() && this.canAim()) {
         long computedAimTimer = System.currentTimeMillis();
         float deltaTime = this.aimTimer == 0L ? 16.0F : MathHelper.clamp((float)(computedAimTimer - this.aimTimer), 1.0F, 100.0F);
         this.aimTimer = computedAimTimer;
         Vec3d smoothedAimPos = this.getSmoothedAimPos(this.targetEntity, deltaTime);
         Vec3d eyePos = IMinecraft.mc.player.getEyePos();
         double amount = smoothedAimPos.x - eyePos.x;
         double computedAmount = smoothedAimPos.y - eyePos.y;
         double firstAmount = smoothedAimPos.z - eyePos.z;
         float angleDegrees = (float)Math.toDegrees(Math.atan2(-amount, firstAmount));
         float computedAngleDegrees = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(computedAmount, Math.hypot(amount, firstAmount))), -90.0, 90.0);
         float yaw = IMinecraft.mc.player.getYaw();
         float pitch = IMinecraft.mc.player.getPitch();
         float angleDiff = MathHelper.wrapDegrees(angleDegrees - yaw);
         float computedAngleDiff = MathHelper.wrapDegrees(computedAngleDegrees - pitch);
         float speed = this.calculateSpeed(angleDiff, this.yawSetting.getValue(), deltaTime);
         float computedSpeed = this.calculateSpeed(computedAngleDiff, this.pitchSetting.getValue(), deltaTime);
         if (speed != 0.0F || computedSpeed != 0.0F) {
            IMinecraft.mc.player.setYaw(yaw + speed);
            IMinecraft.mc.player.setPitch(MathHelper.clamp(pitch + computedSpeed, -90.0F, 90.0F));
            IMinecraft.mc.player.prevYaw += speed;
            IMinecraft.mc.player.prevPitch = MathHelper.clamp(IMinecraft.mc.player.prevPitch + computedSpeed, -90.0F, 90.0F);
         }
      } else {
         this.aimTimer = 0L;
      }
   }

   public void resetTarget() {
      this.targetEntity = null;
      this.targetAimPos = null;
      this.aimTimer = 0L;
   }

   public Vec3d getSmoothedAimPos(LivingEntity livingEntity, float amount) {
      Vec3d computedTargetAimPos = this.calculateAimPos(livingEntity);
      if (this.targetAimPos == null) {
         this.targetAimPos = computedTargetAimPos;
      } else {
         float computedAmount = 1.0F - (float)Math.pow(0.14999998F, amount / 50.0F);
         this.targetAimPos = new Vec3d(
            this.targetAimPos.x + (computedTargetAimPos.x - this.targetAimPos.x) * computedAmount,
            this.targetAimPos.y + (computedTargetAimPos.y - this.targetAimPos.y) * computedAmount,
            this.targetAimPos.z + (computedTargetAimPos.z - this.targetAimPos.z) * computedAmount
         );
      }

      return this.targetAimPos;
   }

   public LivingEntity findTarget() {
      float value = this.rangeSetting.getValue();
      float computedValue = this.fOVSetting.getValue();
      if (this.isValidTarget(this.targetEntity)
         && this.targetEntity.distanceTo(IMinecraft.mc.player) <= value
         && this.getAngleDistance(this.targetEntity) <= computedValue) {
         return this.targetEntity;
      }

      LivingEntity target = null;
      double amount = Double.MAX_VALUE;

      for (Entity entity : IMinecraft.mc.world.getEntities()) {
         if (entity instanceof LivingEntity firstTarget && this.isValidTarget(firstTarget) && !(firstTarget.distanceTo(IMinecraft.mc.player) > value)) {
            double angleDistance = this.getAngleDistance(firstTarget);
            if (!(angleDistance > computedValue)) {
               if (this.prioritySetting.is("Никакой")) {
                  return firstTarget;
               }

               double priorityScore = this.calculatePriorityScore(firstTarget, angleDistance);
               if (priorityScore < amount) {
                  amount = priorityScore;
                  target = firstTarget;
               }
            }
         }
      }

      return target;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.resetTarget();
   }
}
