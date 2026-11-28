package fun.shpak.util.player;
import fun.shpak.util.math.*;

import fun.shpak.util.IMinecraft;
import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.PowderSnowBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.World;

public class PlayerMovementSimulator implements IMinecraft {

   public final PlayerEntity player;
   public final PlayerInput playerInput;
   public float forwardMovement;
   public float sidewaysMovement;
   public Vec3d pos;
   public Vec3d velocity;
   public Box boundingBox;
   public float yaw;
   public float pitch;
   public boolean sprinting;
   public float fallDistance;
   public int jumpingCooldown;
   public boolean isJumping;
   public boolean isGliding;
   public boolean onGround;
   public boolean horizontalCollision;
   public boolean verticalCollision;
   public boolean touchingWater;
   public boolean isSwimming;
   public boolean shouldApplyFluidPush;
   public final Object2DoubleMap<TagKey<Fluid>> fluidHeights;
   public final HashSet<TagKey<Fluid>> touchingFluids;
   public int tickCounter;

   public PlayerMovementSimulator(ClientPlayerEntity clientPlayerEntity, PlayerInput playerInput) {
      this.player = clientPlayerEntity;
      this.playerInput = playerInput != null ? playerInput : PlayerInput.DEFAULT;
      this.pos = clientPlayerEntity.getPos();
      this.velocity = clientPlayerEntity.getVelocity();
      this.boundingBox = clientPlayerEntity.getBoundingBox();
      this.yaw = clientPlayerEntity.getYaw();
      this.pitch = clientPlayerEntity.getPitch();
      this.sprinting = clientPlayerEntity.isSprinting();
      this.fallDistance = clientPlayerEntity.fallDistance;
      this.jumpingCooldown = clientPlayerEntity.jumpingCooldown;
      this.isJumping = this.playerInput.jump();
      this.isGliding = clientPlayerEntity.isGliding();
      this.onGround = clientPlayerEntity.isOnGround();
      this.horizontalCollision = clientPlayerEntity.horizontalCollision;
      this.verticalCollision = clientPlayerEntity.verticalCollision;
      this.touchingWater = clientPlayerEntity.isTouchingWater();
      this.isSwimming = clientPlayerEntity.isSwimming();
      this.shouldApplyFluidPush = clientPlayerEntity.isSubmergedInWater();
      this.fluidHeights = new Object2DoubleArrayMap();
      this.fluidHeights.put(FluidTags.WATER, clientPlayerEntity.getFluidHeight(FluidTags.WATER));
      this.fluidHeights.put(FluidTags.LAVA, clientPlayerEntity.getFluidHeight(FluidTags.LAVA));
      this.touchingFluids = new HashSet<>();
      if (clientPlayerEntity.isSubmergedIn(FluidTags.WATER)) {
         this.touchingFluids.add(FluidTags.WATER);
      }

      if (clientPlayerEntity.isSubmergedIn(FluidTags.LAVA)) {
         this.touchingFluids.add(FluidTags.LAVA);
      }
   }

   public boolean isInLava() {
      return this.fluidHeights.getDouble(FluidTags.LAVA) > 0.0;
   }

   public boolean hasStatusEffect(RegistryEntry<StatusEffect> registryEntry) {
      return this.getStatusEffect(registryEntry) != null;
   }

   public static fun.shpak.util.player.PlayerMovementSimulator simulateLocalPlayer(int ticks) {
      ClientPlayerEntity clientPlayerEntity = IMinecraft.mc.player;
      fun.shpak.util.player.PlayerMovementSimulator sensitivityHelper = new fun.shpak.util.player.PlayerMovementSimulator(clientPlayerEntity, clientPlayerEntity.input != null ? clientPlayerEntity.input.playerInput : null);

      for (int index = 0; index < ticks; index++) {
         sensitivityHelper.tickMovement();
      }

      return sensitivityHelper;
   }

   public void tickMovement() {
      this.tickCounter++;
      if (!(this.pos.y <= -70.0)) {
         this.forwardMovement = this.playerInput.forward() ? 1.0F : (this.playerInput.backward() ? -1.0F : 0.0F);
         this.sidewaysMovement = this.playerInput.left() ? 1.0F : (this.playerInput.right() ? -1.0F : 0.0F);
         this.updateTouchingWater();
         this.updateSubmergedInWater();
         this.updateSwimming();
         if (this.jumpingCooldown > 0) {
            this.jumpingCooldown--;
         }

         this.isJumping = this.playerInput.jump();
         double x = Math.abs(this.velocity.x) < 0.003 ? 0.0 : this.velocity.x;
         double y = Math.abs(this.velocity.y) < 0.003 ? 0.0 : this.velocity.y;
         double z = Math.abs(this.velocity.z) < 0.003 ? 0.0 : this.velocity.z;
         if (this.onGround) {
            this.isGliding = false;
         }

         this.velocity = new Vec3d(x, y, z);
         if (this.isJumping) {
            double inLava = this.isInLava() ? this.getFluidHeight(FluidTags.LAVA) : this.getFluidHeight(FluidTags.WATER);
            int index = this.isTouchingWater() && inLava > 0.0 ? 1 : 0;
            double aimDistance = this.getStepHeight();
            if (index == 0 || this.onGround && !(inLava > aimDistance)) {
               if (!this.isInLava() || this.onGround && !(inLava > aimDistance)) {
                  if ((this.onGround || index != 0 && inLava <= aimDistance) && this.jumpingCooldown == 0) {
                     this.jump();
                     this.jumpingCooldown = 10;
                  }
               } else {
                  this.applyFluidJump();
               }
            } else {
               this.applyFluidJump();
            }
         }

         float computedX = this.sidewaysMovement * 0.98F;
         float computedZ = this.forwardMovement * 0.98F;
         if (this.hasStatusEffect(StatusEffects.SLOW_FALLING) || this.hasStatusEffect(StatusEffects.LEVITATION)) {
            this.fallDistance = 0.0F;
         }

         this.travel(new Vec3d(computedX, 0.0, computedZ));
      }
   }

   public boolean isInWater() {
      return this.shouldApplyFluidPush && this.isTouchingWater();
   }

   public boolean canClimb() {
      BlockPos blockPos = toBlockPos(this.pos);
      BlockState blockState = this.getBlockState(blockPos);
      return blockState.isIn(BlockTags.CLIMBABLE) ? true : blockState.getBlock() instanceof TrapdoorBlock && this.canClimbTrapdoor(blockPos, blockState);
   }

   public void applyFluidJump() {
      this.velocity = this.velocity.add(0.0, 0.04F, 0.0);
   }

   public void jump() {
      this.velocity = this.velocity.add(0.0, this.getJumpVelocity() - this.velocity.y, 0.0);
      if (this.isSprinting()) {
         float sprintYawRad = (float)Math.toRadians(this.yaw);
         this.velocity = this.velocity.add(-MathHelper.sin(sprintYawRad) * 0.2, 0.0, MathHelper.cos(sprintYawRad) * 0.2);
      }
   }

   public void travel(Vec3d vec3d) {
      if (this.isSwimming && !this.player.hasVehicle()) {
         double amount = this.getRotationVector().y;
         double computedAmount = amount < -0.2 ? 0.085 : 0.06;
         BlockPos blockPos = new BlockPos(MathHelper.floor(this.pos.x), MathHelper.floor(this.pos.y + 1.0 - 0.1), MathHelper.floor(this.pos.z));
         if (amount <= 0.0 || this.playerInput.jump() || !this.getWorld().getBlockState(blockPos).getFluidState().isEmpty()) {
            this.velocity = this.velocity.add(0.0, (amount - this.velocity.y) * computedAmount, 0.0);
         }
      }

      double firstAmount = this.velocity.y;
      double secondAmount = 0.08;
      int index = this.velocity.y <= 0.0 ? 1 : 0;
      if (this.velocity.y <= 0.0 && this.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
         secondAmount = 0.01;
         this.fallDistance = 0.0F;
      }

      if (this.isTouchingWater() && this.shouldApplyFluidPush()) {
         double thirdAmount = this.pos.y;
         float fourthAmount = this.isSprinting() ? 0.9F : 0.8F;
         float fifthAmount = 0.02F;
         float attributeValue = (float)this.getAttributeValue(EntityAttributes.WATER_MOVEMENT_EFFICIENCY);
         if (!this.onGround) {
            attributeValue *= 0.5F;
         }

         if (attributeValue > 0.0F) {
            fourthAmount += (0.54600006F - fourthAmount) * attributeValue / 3.0F;
            fifthAmount += (this.getSpeed() - fifthAmount) * attributeValue / 3.0F;
         }

         if (this.hasStatusEffect(StatusEffects.DOLPHINS_GRACE)) {
            fourthAmount = 0.96F;
         }

         this.accelerate(fifthAmount, vec3d);
         this.applyMovement(this.velocity);
         Vec3d computedVelocity = this.velocity;
         if (this.horizontalCollision && this.canClimb()) {
            computedVelocity = new Vec3d(computedVelocity.x, 0.2, computedVelocity.z);
         }

         this.velocity = computedVelocity.multiply(fourthAmount, 0.8, fourthAmount);
         Vec3d firstVelocity = this.player.applyFluidMovingSpeed(secondAmount, (((index) & 1) != 0), this.velocity);
         this.velocity = firstVelocity;
         if (this.horizontalCollision && this.isSpaceFreeOfFluid(firstVelocity.x, firstVelocity.y + 0.6 - this.pos.y + thirdAmount, firstVelocity.z)) {
            this.velocity = new Vec3d(firstVelocity.x, 0.3, firstVelocity.z);
         }
      } else if (this.isInLava() && this.shouldApplyFluidPush()) {
         double sixthAmount = this.pos.y;
         this.accelerate(0.02F, vec3d);
         this.applyMovement(this.velocity);
         if (this.getFluidHeight(FluidTags.LAVA) <= this.getStepHeight()) {
            this.velocity = this.velocity.multiply(0.5, 0.8, 0.5);
            this.velocity = this.player.applyFluidMovingSpeed(secondAmount, (((index) & 1) != 0), this.velocity);
         } else {
            this.velocity = this.velocity.multiply(0.5);
         }

         if (!this.player.hasNoGravity()) {
            this.velocity = this.velocity.add(0.0, -secondAmount / 4.0, 0.0);
         }

         if (this.horizontalCollision && this.isSpaceFreeOfFluid(this.velocity.x, this.velocity.y + 0.6 - this.pos.y + sixthAmount, this.velocity.z)) {
            this.velocity = new Vec3d(this.velocity.x, 0.3, this.velocity.z);
         }
      } else if (this.isGliding) {
         if (this.velocity.y > -0.5) {
            this.fallDistance = 1.0F;
         }

         Vec3d position = this.getRotationVector();
         float seventhAmount = this.pitch * (float) (Math.PI / 180.0);
         double eighthAmount = Math.sqrt(position.x * position.x + position.z * position.z);
         double ninthAmount = this.velocity.horizontalLength();
         double length = position.length();
         float tenthAmount = MathHelper.cos(seventhAmount);
         float eleventhAmount = (float)(tenthAmount * tenthAmount * Math.min(1.0, length / 0.4));
         Vec3d computedPosition = this.velocity.add(0.0, secondAmount * (-1.0 + eleventhAmount * 0.75), 0.0);
         if (computedPosition.y < 0.0 && eighthAmount > 0.0) {
            double twelfthAmount = computedPosition.y * -0.1 * eleventhAmount;
            computedPosition = computedPosition.add(position.x * twelfthAmount / eighthAmount, twelfthAmount, position.z * twelfthAmount / eighthAmount);
         }

         if (seventhAmount < 0.0F && eighthAmount > 0.0) {
            double thirteenthAmount = ninthAmount * -MathHelper.sin(seventhAmount) * 0.04;
            computedPosition = computedPosition.add(-position.x * thirteenthAmount / eighthAmount, thirteenthAmount * 3.2, -position.z * thirteenthAmount / eighthAmount);
         }

         if (eighthAmount > 0.0) {
            computedPosition = computedPosition.add((position.x / eighthAmount * ninthAmount - computedPosition.x) * 0.1, 0.0, (position.z / eighthAmount * ninthAmount - computedPosition.z) * 0.1);
         }

         this.velocity = computedPosition.multiply(0.99, 0.98, 0.99);
         this.applyMovement(this.velocity);
      } else {
         BlockPos targetBlockPos = this.getLandingBlockPos();
         float world = this.getWorld().getBlockState(targetBlockPos).getBlock().getSlipperiness();
         float fourteenthAmount = this.onGround ? world * 0.91F : 0.91F;
         Vec3d value = this.applyGroundMovement(vec3d, world);
         double y = value.y;
         if (this.hasStatusEffect(StatusEffects.LEVITATION)) {
            StatusEffectInstance statusEffect = this.getStatusEffect(StatusEffects.LEVITATION);
            if (statusEffect != null) {
               y += (0.05 * (statusEffect.getAmplifier() + 1) - value.y) * 0.2;
            }
         } else if (this.getWorld().isClient() && !this.getWorld().isChunkLoaded(targetBlockPos)) {
            y = this.pos.y > this.getWorld().getBottomY() ? -0.1 : 0.0;
         } else if (!this.player.hasNoGravity()) {
            y -= secondAmount;
         }

         if (this.player.hasNoDrag()) {
            this.velocity = new Vec3d(value.x, y, value.z);
         } else {
            this.velocity = new Vec3d(value.x * fourteenthAmount, y * 0.98F, value.z * fourteenthAmount);
         }
      }

      if (this.player.getAbilities().flying && !this.player.hasVehicle()) {
         this.velocity = new Vec3d(this.velocity.x, firstAmount * 0.6, this.velocity.z);
         this.fallDistance = 0.0F;
      }
   }

   public Vec3d getRotationVector() {
      float amount = this.pitch * (float) (Math.PI / 180.0);
      float computedAmount = -this.yaw * (float) (Math.PI / 180.0);
      float firstAmount = MathHelper.cos(amount);
      return new Vec3d(MathHelper.sin(computedAmount) * firstAmount, -MathHelper.sin(amount), MathHelper.cos(computedAmount) * firstAmount);
   }

   public void accelerate(float amount, Vec3d vec3d) {
      this.velocity = this.velocity.add(movementInputToVelocity(vec3d, amount, this.yaw));
   }

   public boolean isSprinting() {
      return this.sprinting;
   }

   public void applyMovement(Vec3d position) {
      Vec3d adjustedCameraPos = this.adjustMovementForCollisions(this.adjustMovementForSneaking(position));
      if (adjustedCameraPos.lengthSquared() > 1.0E-7) {
         this.pos = this.pos.add(adjustedCameraPos);
         this.boundingBox = this.player.getDimensions(this.player.getPose()).getBoxAt(this.pos);
      }

      int index = !MathHelper.approximatelyEquals(position.x, adjustedCameraPos.x) ? 1 : 0;
      int computedIndex = !MathHelper.approximatelyEquals(position.z, adjustedCameraPos.z) ? 1 : 0;
      this.horizontalCollision = ((((index == 0 && computedIndex == 0 ? 0 : 1)) & 1) != 0);
      this.verticalCollision = ((((position.y != adjustedCameraPos.y ? 1 : 0)) & 1) != 0);
      this.onGround = ((((this.verticalCollision && position.y < 0.0 ? 1 : 0)) & 1) != 0);
      if (!this.isTouchingWater()) {
         this.updateTouchingWater();
      }

      if (this.onGround) {
         this.fallDistance = 0.0F;
      } else if (position.y < 0.0) {
         this.fallDistance = this.fallDistance - (float)position.y;
      }

      if (this.horizontalCollision || this.verticalCollision) {
         this.velocity = new Vec3d(index != 0 ? 0.0 : this.velocity.x, this.onGround ? 0.0 : this.velocity.y, computedIndex != 0 ? 0.0 : this.velocity.z);
      }
   }

   public BlockPos getLandingBlockPos() {
      return BlockPos.ofFloored(this.pos.x, this.boundingBox.minY - 0.5000001, this.pos.z);
   }

   public BlockState getBlockState(BlockPos blockPos) {
      return this.getWorld().getBlockState(blockPos);
   }

   public Vec3d adjustMovementForSneaking(Vec3d result) {
      if (result.y <= 0.0 && this.canClipAtLedge() && this.playerInput.sneak()) {
         double x = result.x;
         double z = result.z;

         while (x != 0.0 && this.getWorld().isSpaceEmpty(this.player, this.boundingBox.offset(x, -0.5, 0.0))) {
            if (x < 0.05 && x >= -0.05) {
               x = 0.0;
               break;
            }

            x += x > 0.0 ? -0.05 : 0.05;
         }

         while (z != 0.0 && this.getWorld().isSpaceEmpty(this.player, this.boundingBox.offset(0.0, -0.5, z))) {
            if (z < 0.05 && z >= -0.05) {
               z = 0.0;
               break;
            }

            z += z > 0.0 ? -0.05 : 0.05;
         }

         while (x != 0.0 && z != 0.0 && this.getWorld().isSpaceEmpty(this.player, this.boundingBox.offset(x, -0.5, z))) {
            x = x < 0.05 && x >= -0.05 ? 0.0 : (x > 0.0 ? x - 0.05 : x + 0.05);
            if (z < 0.05 && z >= -0.05) {
               z = 0.0;
               break;
            }

            z += z > 0.0 ? -0.05 : 0.05;
         }

         result = new Vec3d(x, result.y, z);
      }

      return result;
   }

   public boolean canClipAtLedge() {
      return this.onGround || this.fallDistance < 0.5 && !this.getWorld().isSpaceEmpty(this.player, this.boundingBox.offset(0.0, this.fallDistance - 0.5, 0.0));
   }

   public float getJumpVelocityMultiplier() {
      Block block = this.getBlockState(toBlockPos(this.pos)).getBlock();
      float blockJumpMultiplier = block.getJumpVelocityMultiplier();
      float groundJumpMultiplier = this.getBlockState(this.getLandingBlockPos()).getBlock().getJumpVelocityMultiplier();
      return blockJumpMultiplier == 1.0F ? groundJumpMultiplier : blockJumpMultiplier;
   }

   public Vec3d applyGroundMovement(Vec3d vec3d, float slipperiness) {
      this.accelerate(this.getMovementAcceleration(slipperiness), vec3d);
      this.velocity = this.applyClimbingSpeed(this.velocity);
      this.applyMovement(this.velocity);
      Vec3d computedVelocity = this.velocity;
      BlockState blockState = this.getBlockState(toBlockPos(this.pos));
      if ((this.horizontalCollision || this.isJumping)
         && (this.canClimb() || blockState.isOf(Blocks.POWDER_SNOW) && PowderSnowBlock.canWalkOnPowderSnow(this.player))) {
         computedVelocity = new Vec3d(computedVelocity.x, 0.2, computedVelocity.z);
      }

      return computedVelocity;
   }

   public boolean shouldApplyFluidPush() {
      return !this.player.getAbilities().flying;
   }

   public static Vec3d movementInputToVelocity(Vec3d position, float amount, float inputAmount) {
      double computedAmount = position.lengthSquared();
      if (computedAmount < 1.0E-7) {
         return Vec3d.ZERO;
      }

      Vec3d computedPosition = (computedAmount > 1.0 ? position.normalize() : position).multiply(amount);
      float firstAmount = MathHelper.sin(inputAmount * (float) (Math.PI / 180.0));
      float secondAmount = MathHelper.cos(inputAmount * (float) (Math.PI / 180.0));
      return new Vec3d(computedPosition.x * secondAmount - computedPosition.z * firstAmount, computedPosition.y, computedPosition.z * secondAmount + computedPosition.x * firstAmount);
   }

   public boolean canClimbTrapdoor(BlockPos blockPos, BlockState blockState) {
      if (!(Boolean)blockState.get(TrapdoorBlock.OPEN)) {
         return false;
      }

      BlockState blockState3 = this.getWorld().getBlockState(blockPos.down());
      return blockState3.isOf(Blocks.LADDER) && ((Direction)blockState3.get(LadderBlock.FACING)).equals(blockState.get(TrapdoorBlock.FACING));
   }

   public double getFluidHeight(TagKey<Fluid> tagKey) {
      return this.fluidHeights.getDouble(tagKey);
   }

   public boolean isSpaceFreeOfFluid(double inputAmount, double delta, double amount) {
      Box Vec3i = this.boundingBox.offset(inputAmount, delta, amount);
      return this.getWorld().isSpaceEmpty(this.player, Vec3i) && !this.getWorld().containsFluid(Vec3i);
   }

   public Vec3d applyClimbingSpeed(Vec3d eyesPos) {
      if (!this.canClimb()) {
         return eyesPos;
      }

      this.fallDistance = 0.0F;
      double x = MathHelper.clamp(eyesPos.x, -0.15F, 0.15F);
      double z = MathHelper.clamp(eyesPos.z, -0.15F, 0.15F);
      double y = Math.max(eyesPos.y, -0.15F);
      if (y < 0.0 && !this.getBlockState(toBlockPos(this.pos)).isOf(Blocks.SCAFFOLDING) && this.player.isHoldingOntoLadder()) {
         y = 0.0;
      }

      return new Vec3d(x, y, z);
   }

   public float getAirMovementSpeed() {
      return this.playerInput.sprint() ? 0.026F : 0.02F;
   }

   public float getMovementAcceleration(float amount) {
      return this.onGround ? this.getSpeed() * (0.21600002F / (amount * amount * amount)) : this.getAirMovementSpeed();
   }

   public boolean isTouchingWater() {
      return this.touchingWater;
   }

   public float getSpeed() {
      return (float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED);
   }

   public double getAttributeValue(RegistryEntry<EntityAttribute> registryEntry) {
      return this.player.getAttributes().getValue(registryEntry);
   }

   public void updateSubmergedInWater() {
      this.shouldApplyFluidPush = this.touchingFluids.contains(FluidTags.WATER);
      this.touchingFluids.clear();
      double amount = this.getEyeY() - 0.11111111F;
      if (!(
         this.player.getVehicle() instanceof AbstractBoatEntity abstractBoatEntity
            && !abstractBoatEntity.isSubmergedInWater()
            && abstractBoatEntity.getBoundingBox().maxY >= amount
            && abstractBoatEntity.getBoundingBox().minY <= amount
      )) {
         BlockPos blockPos = BlockPos.ofFloored(this.pos.x, amount, this.pos.z);
         FluidState world = this.getWorld().getFluidState(blockPos);
         if (blockPos.getY() + world.getHeight(this.getWorld(), blockPos) > amount) {
            world.streamTags().forEach(this.touchingFluids::add);
         }
      }
   }

   public Vec3d adjustMovementForCollisions(Vec3d position) {
      Box computedBoundingBox = new Box(-0.3, 0.0, -0.3, 0.3, 1.8, 0.3).offset(this.pos);
      List entries = Collections.emptyList();
      Vec3d adjustedCameraPos = position.lengthSquared() == 0.0 ? position : Entity.adjustMovementForCollisions(this.player, position, computedBoundingBox, this.getWorld(), entries);
      int index = position.x != adjustedCameraPos.x ? 1 : 0;
      int computedIndex = position.y != adjustedCameraPos.y ? 1 : 0;
      int firstIndex = position.z != adjustedCameraPos.z ? 1 : 0;
      int secondIndex = !this.onGround && (computedIndex == 0 || !(position.y < 0.0)) ? 0 : 1;
      float y = this.player.getStepHeight();
      if (y > 0.0F && secondIndex != 0 && (index != 0 || firstIndex != 0)) {
         Vec3d world = Entity.adjustMovementForCollisions(this.player, new Vec3d(position.x, y, position.z), computedBoundingBox, this.getWorld(), entries);
         Vec3d computedWorld = Entity.adjustMovementForCollisions(this.player, new Vec3d(0.0, y, 0.0), computedBoundingBox.stretch(position.x, 0.0, position.z), this.getWorld(), entries);
         Vec3d firstWorld = Entity.adjustMovementForCollisions(this.player, new Vec3d(position.x, 0.0, position.z), computedBoundingBox.offset(computedWorld), this.getWorld(), entries).add(computedWorld);
         if (computedWorld.y < y && firstWorld.horizontalLengthSquared() > world.horizontalLengthSquared()) {
            world = firstWorld;
         }

         if (world.horizontalLengthSquared() > adjustedCameraPos.horizontalLengthSquared()) {
            return world.add(Entity.adjustMovementForCollisions(this.player, new Vec3d(0.0, -world.y + position.y, 0.0), computedBoundingBox.offset(world), this.getWorld(), entries));
         }
      }

      return adjustedCameraPos;
   }

   public static BlockPos toBlockPos(Vec3d vec3d) {
      return new BlockPos(MathHelper.floor(vec3d.x), MathHelper.floor(vec3d.y), MathHelper.floor(vec3d.z));
   }

   public double getStepHeight() {
      return this.player.getStandingEyeHeight() < 0.4 ? 0.0 : 0.4;
   }

   public StatusEffectInstance getStatusEffect(RegistryEntry<StatusEffect> registryEntry) {
      StatusEffectInstance statusEffect = this.player.getStatusEffect(registryEntry);
      return statusEffect != null && statusEffect.getDuration() >= this.tickCounter ? statusEffect : null;
   }

   public float getJumpVelocity() {
      return 0.42F * this.getJumpVelocityMultiplier() + this.getJumpBoostVelocity();
   }

   public void updateTouchingWater() {
      if (this.player.getVehicle() instanceof AbstractBoatEntity boat && !boat.isSubmergedInWater()) {
         this.touchingWater = false;
      } else if (!this.isPlayerInFluid(FluidTags.WATER, 0.014)) {
         this.touchingWater = false;
      } else {
         this.fallDistance = 0.0F;
         this.touchingWater = true;
      }
   }

   public World getWorld() {
      return this.player.getWorld();
   }

   public void updateSwimming() {
      if (this.isSwimming) {
         this.isSwimming = ((((this.isSprinting() && this.isTouchingWater() && !this.player.hasVehicle() ? 1 : 0)) & 1) != 0);
      } else {
         this.isSwimming = ((((this.isSprinting()
               && this.isInWater()
               && !this.player.hasVehicle()
               && this.getWorld().getFluidState(toBlockPos(this.pos)).isIn(FluidTags.WATER)
            ? 1
            : 0)) & 1) != 0);
      }
   }

   public boolean isPlayerInFluid(TagKey<Fluid> tagKey, double amount) {
      if (this.isRegionUnloaded()) {
         return false;
      }

      Box computedBoundingBox = this.boundingBox.contract(0.001);
      int index = MathHelper.floor(computedBoundingBox.minX);
      int computedIndex = MathHelper.ceil(computedBoundingBox.maxX);
      int firstIndex = MathHelper.floor(computedBoundingBox.minY);
      int secondIndex = MathHelper.ceil(computedBoundingBox.maxY);
      int thirdIndex = MathHelper.floor(computedBoundingBox.minZ);
      int fourthIndex = MathHelper.ceil(computedBoundingBox.maxZ);
      double computedAmount = 0.0;
      byte byteValue = 0;
      Vec3d position = Vec3d.ZERO;
      int fifthIndex = 0;
      Mutable mutable = new Mutable();

      for (int sixthIndex = index; sixthIndex < computedIndex; sixthIndex++) {
         for (int seventhIndex = firstIndex; seventhIndex < secondIndex; seventhIndex++) {
            for (int eighthIndex = thirdIndex; eighthIndex < fourthIndex; eighthIndex++) {
               mutable.set(sixthIndex, seventhIndex, eighthIndex);
               FluidState world = this.getWorld().getFluidState(mutable);
               if (world.isIn(tagKey)) {
                  double height = seventhIndex + world.getHeight(this.getWorld(), mutable);
                  if (!(height < computedBoundingBox.minY)) {
                     byteValue = 1;
                     computedAmount = Math.max(height - computedBoundingBox.minY, computedAmount);
                     Vec3d computedVelocity = world.getVelocity(this.getWorld(), mutable);
                     if (computedAmount < 0.4) {
                        computedVelocity = computedVelocity.multiply(computedAmount);
                     }

                     position = position.add(computedVelocity);
                     fifthIndex++;
                  }
               }
            }
         }
      }

      if (position.length() > 0.0) {
         if (fifthIndex > 0) {
            position = position.multiply(1.0 / fifthIndex);
         }

         Vec3d computedPosition = position.multiply(amount);
         if (Math.abs(this.velocity.x) < 0.003 && Math.abs(this.velocity.z) < 0.003 && computedPosition.length() < 0.0045) {
            computedPosition = computedPosition.normalize().multiply(0.0045);
         }

         this.velocity = this.velocity.add(computedPosition);
      }

      this.fluidHeights.put(tagKey, computedAmount);
      return (((byteValue) & 1) != 0);
   }

   public boolean isRegionUnloaded() {
      Box Vec3i = this.boundingBox.expand(1.0);
      return !this.getWorld().isRegionLoaded(MathHelper.floor(Vec3i.minX), MathHelper.floor(Vec3i.minZ), MathHelper.ceil(Vec3i.maxX), MathHelper.ceil(Vec3i.maxZ));
   }

   public float getJumpBoostVelocity() {
      StatusEffectInstance statusEffectInstance = this.getStatusEffect(StatusEffects.JUMP_BOOST);
      return statusEffectInstance != null ? 0.1F * (statusEffectInstance.getAmplifier() + 1) : 0.0F;
   }

   public double getEyeY() {
      return this.pos.y + this.player.getStandingEyeHeight();
   }
}
