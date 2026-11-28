package fun.shpak.util.math;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ModuleCategoryRegistry;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.CobwebBlock;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.MaceItem;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class CombatVectorHelper implements IMinecraft {
   public static final CombatVectorHelper INSTANCE2 = new CombatVectorHelper();

   public int targetTicks;
   public float attackCooldownThreshold = getSpeed();
   public float targetDistance;
   public int vectorStepCount;
   public int maxVectorSteps = randomPredictionTicks();
   public long lastCombatTick = -1L;
   public final boolean[] groundedHistory = new boolean[8];
   public int hitResultIndex;
   public int raycastType;
   public final fun.shpak.util.player.PlayerMovementSimulator[] vectorUtilNdArray = new fun.shpak.util.player.PlayerMovementSimulator[4];
   public long lastPlayerPredictionTick = -1L;
   public Vec3d pos;
   public Vec3d pos2;
   public long lastTargetPredictionTick = -1L;
   public Vec3d pos3;
   public Vec3d pos4;
   public int targetEntityIndex = -1;
   public float predictedTargetDistance;

   public static int randomPredictionTicks() {
      return ThreadLocalRandom.current().nextInt(6, 11);
   }

   public static boolean isPlayerCombatReady(ClientPlayerEntity player) {
      if (!(player.getMainHandStack().getItem() instanceof MaceItem)) {
         return false;
      } else {
         return !player.isGliding() && !player.hasVehicle() && !player.getAbilities().flying
            ? ModuleCategoryRegistry.airStuckModule == null || !ModuleCategoryRegistry.airStuckModule.isInAir()
            : false;
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.SEND) {
         if (event.getPacket() instanceof HandSwingC2SPacket || event.getPacket() instanceof UpdateSelectedSlotC2SPacket) {
            AttackAuraModule attackAuraModule = AttackAuraModule.INSTANCE;
            if (attackAuraModule != null && attackAuraModule.isEnabled() && attackAuraModule.getTargetEntity() != null) {
               this.targetTicks = 10;
               if (event.getPacket() instanceof HandSwingC2SPacket) {
                  this.attackCooldownThreshold = getSpeed();
                  this.updateTargetVector();
               }
            }
         }
      }
   }

   public boolean isPredictedAttackReady(ClientPlayerEntity player, int index, boolean enabled) {
      boolean computedEnabled = isPlayerCombatReady(player);
      if (!computedEnabled) {
         if (!(player.getAttackCooldownProgress(index + 0.5F) >= this.attackCooldownThreshold) || this.targetTicks - index > 0) {
            return false;
         }

         if (!enabled) {
            return true;
         }

         fun.shpak.util.player.PlayerMovementSimulator value = this.getPredictedPlayer(index);
         return value.onGround && !value.playerInput.jump() ? true : this.isSlotValidForCombat(player, index);
      } else {
         return player.getAttackCooldownProgress(index + 0.5F) > 0.1F && this.hasSlotItem(index);
      }
   }

   public static boolean isActive(UseAction useAction) {
      return useAction == UseAction.EAT || useAction == UseAction.DRINK || useAction == UseAction.CROSSBOW || useAction == UseAction.SPEAR || useAction == UseAction.BOW;
   }

   public boolean checkRaycastHit(int index) {
      return index >= this.raycastType ? IMinecraft.mc.player.verticalCollision : this.groundedHistory[Math.floorMod(this.hitResultIndex - index, 8)];
   }

   public static float getSpeed() {
      return 0.89F + ThreadLocalRandom.current().nextFloat() * 0.050000012F;
   }

   public static float randomAttackOffset() {
      return 0.1F + ThreadLocalRandom.current().nextFloat() * 0.080000006F;
   }

   public void updateTargetVector() {
      if (this.targetDistance > 0.0F) {
         this.targetDistance = 0.0F;
         this.vectorStepCount = 0;
         this.maxVectorSteps = randomPredictionTicks();
      } else {
         this.vectorStepCount++;
      }

      if (this.vectorStepCount == this.maxVectorSteps - 1) {
         this.targetDistance = randomAttackOffset();
      }
   }

   public boolean isSlotValidForCombat(ClientPlayerEntity player, int index) {
      if (ModuleCategoryRegistry.airStuckModule != null && ModuleCategoryRegistry.airStuckModule.isInAir()) {
         return true;
      }

      if (!player.isGliding() && !player.hasVehicle()) {
         fun.shpak.util.player.PlayerMovementSimulator value = this.getPredictedPlayer(index);
         if (value.hasStatusEffect(StatusEffects.LEVITATION)
            || value.hasStatusEffect(StatusEffects.BLINDNESS)
            || value.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
            return true;
         }

         if (!isBoxIntersectingCombatRange(value.boundingBox) && !value.isInWater() && !value.isInLava() && !value.canClimb() && !player.getAbilities().flying) {
            boolean enabled = this.getPredictedPlayer(index + 1).onGround;
            boolean computedEnabled = this.getPredictedPlayer(index + 2).onGround;
            if (this.targetDistance > 0.0F && !value.onGround && value.fallDistance < this.targetDistance && !enabled && !computedEnabled) {
               return false;
            }

            int computedIndex = value.fallDistance > 1.0F && enabled ? 1 : 0;
            int firstIndex = !this.checkRaycastHit(4) && !this.checkRaycastHit(5) && !this.checkRaycastHit(6) && !this.checkRaycastHit(7) ? 0 : 1;
            return !value.onGround
               && !(value.fallDistance <= 0.0F)
               && (!(value.velocity.y < -0.3) || !computedEnabled || firstIndex == 0)
               && (value.fallDistance != (float)value.velocity.y || !enabled)
               && computedIndex == 0;
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public boolean hasSlotItem(int count) {
      this.syncCombatVectors();
      if (this.targetEntityIndex >= 0 && this.predictedTargetDistance > 1.1F) {
         return count == this.targetEntityIndex;
      }

      fun.shpak.util.player.PlayerMovementSimulator value = this.getPredictedPlayer(count);
      return !value.onGround && value.fallDistance > 0.0F && value.velocity.y < 0.0;
   }

   public fun.shpak.util.player.PlayerMovementSimulator getPredictedPlayer(int ticks) {
      long computedTimer2 = IMinecraft.mc.world.getTime();
      Vec3d computedPos = IMinecraft.mc.player.getPos();
      Vec3d computedPos2 = IMinecraft.mc.player.getVelocity();
      if (computedTimer2 != this.lastPlayerPredictionTick || !computedPos.equals(this.pos) || !computedPos2.equals(this.pos2)) {
         Arrays.fill(this.vectorUtilNdArray, null);
         this.lastPlayerPredictionTick = computedTimer2;
         this.pos = computedPos;
         this.pos2 = computedPos2;
      }

      if (ticks >= 4) {
         return fun.shpak.util.player.PlayerMovementSimulator.simulateLocalPlayer(ticks);
      }

      fun.shpak.util.player.PlayerMovementSimulator value = this.vectorUtilNdArray[ticks];
      if (value == null) {
         value = fun.shpak.util.player.PlayerMovementSimulator.simulateLocalPlayer(ticks);
         this.vectorUtilNdArray[ticks] = value;
      }

      return value;
   }

   public static boolean isBoxIntersectingCombatRange(Box boundingBox) {
      for (BlockPos blockPos : BlockPos.iterate(BlockPos.ofFloored(boundingBox.minX, boundingBox.minY, boundingBox.minZ), BlockPos.ofFloored(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ))) {
         if (IMinecraft.mc.world.getBlockState(blockPos).getBlock() instanceof CobwebBlock) {
            return true;
         }
      }

      return false;
   }

   public void syncCombatVectors() {
      long computedTimer3 = IMinecraft.mc.world.getTime();
      Vec3d computedPos3 = IMinecraft.mc.player.getPos();
      Vec3d computedPos4 = IMinecraft.mc.player.getVelocity();
      if (computedTimer3 != this.lastTargetPredictionTick || !computedPos3.equals(this.pos3) || !computedPos4.equals(this.pos4)) {
         this.lastTargetPredictionTick = computedTimer3;
         this.pos3 = computedPos3;
         this.pos4 = computedPos4;
         this.targetEntityIndex = -1;
         this.predictedTargetDistance = 0.0F;
         fun.shpak.util.player.PlayerMovementSimulator sensitivityHelper = fun.shpak.util.player.PlayerMovementSimulator.simulateLocalPlayer(0);
         int index = !sensitivityHelper.onGround ? 1 : 0;
         float computedPosX = sensitivityHelper.fallDistance;

         for (int computedIndex = 1; computedIndex <= 20; computedIndex++) {
            sensitivityHelper.tickMovement();
            if (!sensitivityHelper.onGround) {
               index = 1;
               computedPosX = sensitivityHelper.fallDistance;
            } else {
               if (index != 0) {
                  this.targetEntityIndex = computedIndex - 1;
                  this.predictedTargetDistance = computedPosX;
                  return;
               }

               if (computedIndex >= 4) {
                  return;
               }
            }
         }
      }
   }

   public static boolean isEnabled(LivingEntity target, double amount, boolean enabled, boolean inputEnabled, int index) {
      ClientPlayerEntity player = IMinecraft.mc.player;
      if (player != null && IMinecraft.mc.world != null && target != null && target.isAlive()) {
         if (IMinecraft.mc.currentScreen instanceof GenericContainerScreen) {
            return false;
         }

         if (player.isUsingItem() && isActive(player.getActiveItem().getUseAction())) {
            if (player.getActiveHand() == Hand.MAIN_HAND) {
               return false;
            }

            if (player.getActiveHand() == Hand.OFF_HAND && inputEnabled) {
               return false;
            }
         }

         if (!BlockRaycastUtil.isWithinDistance(target, amount)) {
            return false;
         }

         for (int computedIndex = 0; computedIndex <= index; computedIndex++) {
            if (INSTANCE2.isPredictedAttackReady(player, computedIndex, enabled)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void resetVectors() {
      CombatVectorHelper instance2 = INSTANCE2;
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         long computedTimer = IMinecraft.mc.world.getTime();
         if (computedTimer != instance2.lastCombatTick) {
            instance2.lastCombatTick = computedTimer;
            if (instance2.targetTicks > 0) {
               instance2.targetTicks--;
            }

            instance2.hitResultIndex = (instance2.hitResultIndex + 1) % 8;
            instance2.groundedHistory[instance2.hitResultIndex] = IMinecraft.mc.player.verticalCollision;
            if (instance2.raycastType < 8) {
               instance2.raycastType++;
            }
         }
      }
   }

   public static void reset() {
      CombatVectorHelper instance2 = INSTANCE2;
      instance2.targetTicks = 0;
      instance2.lastCombatTick = -1L;
      instance2.raycastType = 0;
      instance2.lastPlayerPredictionTick = -1L;
      instance2.lastTargetPredictionTick = -1L;
      instance2.targetDistance = 0.0F;
      instance2.vectorStepCount = 0;
      instance2.maxVectorSteps = randomPredictionTicks();
   }
}
