package fun.shpak.util.math;

import fun.shpak.module.combat.MaceHelperModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ModuleCategoryRegistry;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class BlockRaycastUtil implements IMinecraft {
   public static int raycastSteps = 10;
   public static int rayStep;
   public static long raycastTimer = -1L;

   public static boolean raycastEntityHit(float amount, float speed, double firstAmount, Entity entity, boolean enabled) {
      return isEnabled(amount, speed, firstAmount, entity, enabled, 1.0);
   }

   public static boolean isRaycastEntitiesEnabled() {
      return ModuleCategoryRegistry.airStuckModule != null && ModuleCategoryRegistry.airStuckModule.isInAir()
         ? true
         : IMinecraft.mc.player != null
            && isRaycastThroughWallsEnabled()
            && IMinecraft.mc.player.fallDistance > 0.0F
            && !IMinecraft.mc.player.isOnGround()
            && IMinecraft.mc.player.getVelocity().y < 0.0;
   }

   public static double getPosition(Vec3d vec3d, Entity entity) {
      if (entity == null) {
         return Double.POSITIVE_INFINITY;
      }

      Box Vec3i = entity.getBoundingBox();
      double thirdAmount = MathHelper.clamp(vec3d.x, Vec3i.minX, Vec3i.maxX);
      double delta = MathHelper.clamp(vec3d.y, Vec3i.minY, Vec3i.maxY);
      double amount = MathHelper.clamp(vec3d.z, Vec3i.minZ, Vec3i.maxZ);
      double computedAmount = thirdAmount - vec3d.x;
      double firstAmount = delta - vec3d.y;
      double secondAmount = amount - vec3d.z;
      return computedAmount * computedAmount + firstAmount * firstAmount + secondAmount * secondAmount;
   }

   public static int getBlockId(int index) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (IMinecraft.mc.player.isOnGround()) {
            return 0;
         }

         Box boundingBox = IMinecraft.mc.player.getBoundingBox();
         double amount = IMinecraft.mc.player.getVelocity().y;
         double computedAmount = 0.0;

         for (int blockId = 1; blockId <= index; blockId++) {
            computedAmount += amount;
            if (!IMinecraft.mc.world.isSpaceEmpty(IMinecraft.mc.player, boundingBox.offset(0.0, computedAmount, 0.0))) {
               return blockId;
            }

            amount = (amount - 0.08) * 0.98;
         }

         return index + 1;
      } else {
         return index + 1;
      }
   }

   public static boolean hasObstacleInLineOfSight() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         double amount = (IMinecraft.mc.player.getVelocity().y - 0.08000000049877275) * 0.9799995837206814;
         if (amount >= 0.0) {
            return false;
         }

         Box boundingBox = IMinecraft.mc.player.getBoundingBox().offset(0.0, amount, 0.0);
         Box computedBoundingBox = new Box(boundingBox.minX, boundingBox.minY - 0.010000001417203743, boundingBox.minZ, boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
         return !IMinecraft.mc.world.isBlockSpaceEmpty(IMinecraft.mc.player, computedBoundingBox);
      } else {
         return false;
      }
   }

   public static boolean isRaycastThroughWallsEnabled() {
      if (IMinecraft.mc.player == null || IMinecraft.mc.world == null) {
         return false;
      }

      if (ModuleCategoryRegistry.airStuckModule != null && ModuleCategoryRegistry.airStuckModule.isInAir()) {
         return true;
      }

      BlockPos blockPos = BlockPos.ofFloored(IMinecraft.mc.player.getEyePos());
      FluidState fluidState = IMinecraft.mc.world.getFluidState(blockPos);
      return !IMinecraft.mc.player.hasStatusEffect(StatusEffects.LEVITATION)
         && !IMinecraft.mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
         && !fluidState.isIn(FluidTags.WATER)
         && !fluidState.isIn(FluidTags.LAVA)
         && !IMinecraft.mc.player.getAbilities().flying
         && !IMinecraft.mc.player.isGliding()
         && !IMinecraft.mc.player.isClimbing()
         && !IMinecraft.mc.player.hasVehicle();
   }

   public static double calculateDistanceToBox(Vec3d vec3d, Box Vec3i) {
      double thirdAmount = MathHelper.clamp(vec3d.x, Vec3i.minX, Vec3i.maxX);
      double delta = MathHelper.clamp(vec3d.y, Vec3i.minY, Vec3i.maxY);
      double amount = MathHelper.clamp(vec3d.z, Vec3i.minZ, Vec3i.maxZ);
      double computedAmount = thirdAmount - vec3d.x;
      double firstAmount = delta - vec3d.y;
      double secondAmount = amount - vec3d.z;
      return computedAmount * computedAmount + firstAmount * firstAmount + secondAmount * secondAmount;
   }

   public static boolean isEntityReachable(LivingEntity entity, double amount) {
      if (IMinecraft.mc.player == null || IMinecraft.mc.world == null || entity == null) {
         return false;
      }

      if (!isWithinDistance(entity, amount)) {
         return false;
      }

      if (hasObstacleInLineOfSight()) {
         return true;
      }

      double computedAmount = IMinecraft.mc.player.getVelocity().y;
      if (computedAmount < 0.0) {
         Box boundingBox = IMinecraft.mc.player.getBoundingBox().offset(0.0, computedAmount * 2.0, 0.0);
         if (!IMinecraft.mc.world.isBlockSpaceEmpty(IMinecraft.mc.player, boundingBox)) {
            return true;
         }
      }

      Vec3d velocity = IMinecraft.mc.player.getVelocity();
      double y = IMinecraft.mc.player.getY() + (velocity.y - 0.08) * 0.98;
      Vec3d x = new Vec3d(IMinecraft.mc.player.getX() + velocity.x, y + IMinecraft.mc.player.getStandingEyeHeight(), IMinecraft.mc.player.getZ() + velocity.z);
      Vec3d computedVelocity = entity.getVelocity();
      Box computedBoundingBox = entity.getBoundingBox().offset(computedVelocity.x, computedVelocity.y, computedVelocity.z);
      double eyePos = getPosition(IMinecraft.mc.player.getEyePos(), entity);
      double firstAmount = calculateDistanceToBox(x, computedBoundingBox);
      return !(firstAmount > amount * amount) && !(firstAmount >= eyePos - 0.001) ? IMinecraft.mc.player.getY() <= entity.getY() + entity.getHeight() * 0.5 : true;
   }

   public static int getRaycastDistance() {
      return rayStep;
   }

   public static void initRaycast() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         long computedRaycastTimer = IMinecraft.mc.world.getTime();
         if (computedRaycastTimer != raycastTimer) {
            raycastTimer = computedRaycastTimer;
            raycastSteps++;
            if (rayStep > 0) {
               rayStep--;
            }
         }
      }
   }

   public static boolean isWithinDistance(Entity entity, double amount) {
      return IMinecraft.mc.player != null && entity != null ? getPosition(IMinecraft.mc.player.getEyePos(), entity) <= amount * amount : false;
   }

   public static void resetRaycast() {
      rayStep = 0;
      raycastSteps = 10;
      raycastTimer = -1L;
   }

   public static boolean isEnabled(float amount, float inputAmount, double firstAmount, Entity entity, boolean enabled, double secondAmount) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && entity != null) {
         Vec3d eyePos = IMinecraft.mc.player.getEyePos();
         Vec3d position = Vec3d.fromPolar(inputAmount, amount).multiply(firstAmount);
         Box boundingBox = entity.getBoundingBox();
         if (secondAmount != 1.0) {
            double computedAmount = (secondAmount - 1.0) * 0.5;
            boundingBox = boundingBox.expand(boundingBox.getLengthX() * computedAmount, boundingBox.getLengthY() * computedAmount, boundingBox.getLengthZ() * computedAmount);
         }

         Optional optionalResult = boundingBox.contains(eyePos) ? Optional.of(eyePos) : boundingBox.raycast(eyePos, eyePos.add(position));
         if (optionalResult.isEmpty()) {
            return false;
         } else if (!enabled) {
            BlockHitResult blockHit = IMinecraft.mc
               .world
               .raycast(new RaycastContext(eyePos, (Vec3d)optionalResult.get(), ShapeType.OUTLINE, FluidHandling.NONE, IMinecraft.mc.player));
            return blockHit.getType() == Type.MISS;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static double getDistanceToEntity(Entity entity) {
      return IMinecraft.mc.player != null && entity != null ? Math.sqrt(getPosition(IMinecraft.mc.player.getEyePos(), entity)) : Double.MAX_VALUE;
   }

   public static boolean isAttackCooldownReady() {
      return IMinecraft.mc.player != null && IMinecraft.mc.player.getAttackCooldownProgress(1.2F) >= 0.9F && raycastSteps + 1 >= 10;
   }

   public static boolean isRaycastValid() {
      if (IMinecraft.mc.player == null || IMinecraft.mc.world == null || !isRaycastThroughWallsEnabled()) {
         return false;
      }

      if (IMinecraft.mc.player.isOnGround()) {
         return false;
      }

      double amount = IMinecraft.mc.player.getVelocity().y;
      return amount >= 0.0 ? false : IMinecraft.mc.world.isSpaceEmpty(IMinecraft.mc.player, IMinecraft.mc.player.getBoundingBox().offset(0.0, amount, 0.0));
   }

   public static boolean canHitEntityAtRange(LivingEntity target, double amount, boolean enabled, boolean inputEnabled) {
      if (IMinecraft.mc.player == null || IMinecraft.mc.world == null || target == null) {
         return false;
      }

      if (inputEnabled && IMinecraft.mc.player.isUsingItem() && IMinecraft.mc.player.getItemUseTimeLeft() > 0 && raycastSteps >= 8) {
         raycastSteps = 8;
         return false;
      }

      if (!isWithinDistance(target, amount)) {
         return false;
      }

      ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
      if (mainHandStack.isOf(Items.MACE)) {
         boolean computedEnabled = IMinecraft.mc.player.hasStatusEffect(StatusEffects.MINING_FATIGUE);
         if (IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(mainHandStack)) {
            return false;
         } else if (!computedEnabled && IMinecraft.mc.player.getAttackCooldownProgress(0.0F) < 0.1F) {
            return false;
         } else if (raycastSteps < 3) {
            return false;
         } else if (!isRaycastEntitiesEnabled()) {
            return false;
         } else {
            return MaceHelperModule.INSTANCE.isEnabled() && !MaceHelperModule.INSTANCE.isMaximumDamageEnabled() && getBlockId(4) <= 4 ? true : isEntityReachable(target, amount);
         }
      } else if (!(IMinecraft.mc.player.getAttackCooldownProgress(0.5F) < 0.9F) && raycastSteps >= 10) {
         int index = (IMinecraft.mc.options == null || !IMinecraft.mc.options.jumpKey.isPressed())
               && (IMinecraft.mc.player.input == null || !IMinecraft.mc.player.input.playerInput.jump())
            ? 0
            : 1;
         return !enabled || isRaycastEntitiesEnabled() || IMinecraft.mc.player.isOnGround() && index == 0 || !isRaycastThroughWallsEnabled();
      } else {
         return false;
      }
   }

   public static boolean attackWithCallbacks(LivingEntity target, Runnable runnable, Runnable inputRunnable, Hand hand) {
      if (target != null && IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         if (runnable != null) {
            runnable.run();
         }

         IMinecraft.mc.interactionManager.attackEntity(IMinecraft.mc.player, target);
         if (hand != null) {
            IMinecraft.mc.player.swingHand(hand);
         }

         raycastSteps = 0;
         rayStep = 10;
         if (inputRunnable != null) {
            inputRunnable.run();
         }

         return true;
      } else {
         return false;
      }
   }
}
