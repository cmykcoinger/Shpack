package fun.shpak.module.combat;
import lombok.Generated;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventGameJoin;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventPreTick;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.mixin.ClientPlayerInteractionManagerInvoker;
import fun.shpak.mixin.IClientPlayerEntity;
import fun.shpak.mixin.IPlayerInteractEntityC2SPacketAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.math.RaycastUtil;
import fun.shpak.util.math.EntityRaycastUtil;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BaseAuraRotationAlgorithm;
import fun.shpak.util.math.BlockRaycastUtil;
import fun.shpak.util.math.CombatVectorHelper;
import fun.shpak.util.math.DirectionRotationUtil;
import fun.shpak.util.math.HumanizedAuraRotation;
import fun.shpak.manager.rotation.RotationController;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.util.system.AuraTargetSelector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.BatEntity;
import net.minecraft.entity.passive.CodEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class AttackAuraModule extends Module {
   public static final AttackAuraModule INSTANCE = new AttackAuraModule();
   public final fun.shpak.setting.SingleModeSetting rotationModeSetting = new fun.shpak.setting.SingleModeSetting("Ротация", "SpookyTime", "SpookyTime");
   public final SliderSetting aimSpeedSlider = new SliderSetting("Дистанция атаки", 3.0F, 3.0F, 6.0F, 0.05F);
   public final fun.shpak.setting.MultiToggleSetting auraTargetMode = new fun.shpak.setting.MultiToggleSetting(
      "Таргеты",
      new BooleanSetting("Игроки", true),
      new BooleanSetting("Голые", true),
      new BooleanSetting("Невидимки", true),
      new BooleanSetting("Мирные", false),
      new BooleanSetting("Мобы", true)
   );

   public final BooleanSetting raycastCheckSetting = new BooleanSetting("Умные криты", true);
   public final BooleanSetting sprintResetSetting = new BooleanSetting("Сброс спринта", true);
   public final BooleanSetting shieldBreakSetting = new BooleanSetting("Не бить когда ешь", true);
   public final fun.shpak.setting.MultiToggleSetting triggersSetting = new fun.shpak.setting.MultiToggleSetting("Триггеры", this.raycastCheckSetting, this.sprintResetSetting, this.shieldBreakSetting);
   public final fun.shpak.setting.SingleModeSetting sortModeSetting = new fun.shpak.setting.SingleModeSetting("Обход через стены", "Обычный", "Обычный", "Выкл");
   public static BooleanSetting hitDelaySetting = new BooleanSetting("Наводка от первого лица", false);
   public final fun.shpak.setting.SingleModeSetting priorityMode = new fun.shpak.setting.SingleModeSetting("Коррекция", "Свободная", "Свободная", "Преследование");
   public final fun.shpak.setting.SingleModeSetting rotationMode = new fun.shpak.setting.SingleModeSetting("Приоритет", "Дистанция", "Дистанция", "Здоровье", "Угол", "Никакой");
   public LivingEntity targetEntity;
   public final AuraTargetSelector targetSelector = new AuraTargetSelector().registerRotationAlgorithm("SpookyTime", new HumanizedAuraRotation());
   public final List<LivingEntity> items = new ArrayList<>();
   public int auraTicks;
   public LivingEntity previousPursuitTarget;
   public double smoothedTargetDeltaX;
   public double smoothedTargetDeltaZ;
   public float targetYawDifference = 0.0F;

   public AttackAuraModule() {
      super("AttackAura", "Автоматически наводиться и бьёт таргета", Category.COMBAT);
      this.addSettings(
         this.rotationModeSetting,
         this.aimSpeedSlider,
         this.auraTargetMode,
         this.triggersSetting,
         this.sortModeSetting,
         hitDelaySetting,
         this.priorityMode,
         this.rotationMode
      );
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.targetEntity = null;
      BlockRaycastUtil.resetRaycast();
      CombatVectorHelper.reset();
      this.auraTicks = 0;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.resetTarget();
   }

   public float getAttackRange() {
      return (float)this.getAttackDistance(null);
   }

   public int getRaycastDistance() {
      return BlockRaycastUtil.getRaycastDistance();
   }

   public boolean isWallBypassEnabled() {
      return !this.sortModeSetting.is("Выкл");
   }

   public double getAttackDistance(LivingEntity target) {
      if (IMinecraft.mc.player == null) {
         return this.aimSpeedSlider.getValue();
      } else {
         return target != null && IMinecraft.mc.player.isGliding() && target.isGliding() ? 5.0 : this.aimSpeedSlider.getValue();
      }
   }

   public void correctTargetRelativeMovement(EventMovementInput movementInput, LivingEntity target) {
      if (IMinecraft.mc.player != null && target != null) {
         float forward = movementInput.getForward();
         float strafe = movementInput.getStrafe();
         if (forward != 0.0F || strafe != 0.0F) {
            double x = IMinecraft.mc.player.getX();
            double z = IMinecraft.mc.player.getZ();
            double computedX = target.getX();
            double computedZ = target.getZ();
            double firstX = target.getX() - target.prevX;
            double firstZ = target.getZ() - target.prevZ;
            double amount = Math.hypot(firstX, firstZ);
            if (amount > 0.03) {
               double angleRadians = Math.toRadians(target.getYaw());
               double computedAmount = Math.min(amount * 2.0, 1.2);
               computedX += -Math.sin(angleRadians) * computedAmount;
               computedZ += Math.cos(angleRadians) * computedAmount;
            }

            double firstAmount = computedX - x;
            double secondAmount = computedZ - z;
            double thirdAmount = Math.hypot(firstAmount, secondAmount);
            double attackDistance = this.getAttackDistance(target);
            float firstTargetYawDifference;
            if (thirdAmount > 0.15) {
               firstTargetYawDifference = (float)Math.toDegrees(Math.atan2(-firstAmount, secondAmount));
               this.targetYawDifference = firstTargetYawDifference;
            } else {
               firstTargetYawDifference = this.targetYawDifference;
            }

            float fourthAmount;
            if (forward > 0.0F) {
               if (strafe != 0.0F) {
                  double fifthAmount = firstAmount * firstZ - secondAmount * firstX;
                  int index = (!(fifthAmount > 0.02) || !(strafe < 0.0F)) && (!(fifthAmount < -0.02) || !(strafe > 0.0F)) ? 0 : 1;
                  float sixthAmount = 45.0F;
                  if (thirdAmount > attackDistance) {
                     float seventhAmount = (float)(thirdAmount - attackDistance);
                     sixthAmount = index != 0 ? Math.max(20.0F, 45.0F - seventhAmount * 16.0F) : Math.max(28.0F, 45.0F - seventhAmount * 10.0F);
                  }

                  fourthAmount = firstTargetYawDifference + (strafe > 0.0F ? -sixthAmount : sixthAmount);
               } else {
                  fourthAmount = firstTargetYawDifference;
               }
            } else if (forward < 0.0F) {
               fourthAmount = strafe != 0.0F ? firstTargetYawDifference + (strafe > 0.0F ? -135.0F : 135.0F) : firstTargetYawDifference + 180.0F;
            } else {
               fourthAmount = firstTargetYawDifference + (strafe > 0.0F ? -90.0F : 90.0F);
            }

            DirectionRotationUtil.fixMovement(movementInput, fourthAmount);
         }
      }
   }

   public boolean isValidTarget(LivingEntity target) {
      if (target != null && target != IMinecraft.mc.player) {
         if (!target.isAlive() || target.getHealth() <= 0.0F) {
            return false;
         }

         if (!(target instanceof ArmorStandEntity) && !(target instanceof IronGolemEntity) && !(target instanceof BatEntity)) {
            if (target instanceof PlayerEntity player) {
               if (!this.auraTargetMode.get("Игроки")) {
                  return false;
               }

               if (this.isNaked(player) && !this.auraTargetMode.get("Голые")) {
                  return false;
               }

               if (player.hasStatusEffect(StatusEffects.INVISIBILITY) && !this.auraTargetMode.get("Невидимки")) {
                  return false;
               }

               if (Shpak.INSTANCE.friendStorage.isFriend(target.getName().getString())) {
                  return false;
               }
            } else if (!(target instanceof PassiveEntity) && !(target instanceof CodEntity)) {
               if (!(target instanceof HostileEntity)) {
                  return false;
               }

               if (!this.auraTargetMode.get("Мобы")) {
                  return false;
               }
            } else if (!this.auraTargetMode.get("Мирные")) {
               return false;
            }

            if (BlockRaycastUtil.getDistanceToEntity(target) > this.getTargetSearchRange()) {
               return false;
            } else {
               return this.isWallBypassEnabled() ? true : EntityRaycastUtil.isEntityVisible(IMinecraft.mc.player.getEyePos(), target, this.getTargetSearchRange());
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @EventHandler
   public void onPreTick(EventPreTick event) {
      if (event.isPre() && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         this.updateTarget();
         if (this.targetEntity != null) {
            BaseAuraRotationAlgorithm rotationAlgorithm = this.getRotationAlgorithm();
            rotationAlgorithm.canAttackTarget = this.canAttackTarget();
            rotationAlgorithm.trackTarget(this.targetEntity);
            this.tryAttack();
         }
      }
   }

   public void handlePursuitMovement(EventMovementInput movementInput, LivingEntity target) {
      if (IMinecraft.mc.player != null && target != null) {
         float forward = movementInput.getForward();
         float strafe = movementInput.getStrafe();
         if (forward != 0.0F || strafe != 0.0F) {
            double computedTargetDistanceSq = target.getX() - target.prevX;
            double computedClosestDistanceSq = target.getZ() - target.prevZ;
            if (target != this.previousPursuitTarget) {
               this.previousPursuitTarget = target;
               this.smoothedTargetDeltaX = computedTargetDistanceSq;
               this.smoothedTargetDeltaZ = computedClosestDistanceSq;
            } else {
               this.smoothedTargetDeltaX = this.smoothedTargetDeltaX + (computedTargetDistanceSq - this.smoothedTargetDeltaX) * 0.5;
               this.smoothedTargetDeltaZ = this.smoothedTargetDeltaZ + (computedClosestDistanceSq - this.smoothedTargetDeltaZ) * 0.5;
            }

            double firstTargetDistanceSq = this.smoothedTargetDeltaX;
            double firstClosestDistanceSq = this.smoothedTargetDeltaZ;
            double amount = Math.hypot(firstTargetDistanceSq, firstClosestDistanceSq);
            double attackDistance = this.getAttackDistance(target);
            double x = target.getX();
            double z = target.getZ();
            double computedZ = Math.hypot(x - IMinecraft.mc.player.getX(), z - IMinecraft.mc.player.getZ()) - attackDistance * 0.75;
            if (amount > 0.03 && computedZ > 0.0) {
               double computedX = Math.max(
                  Math.hypot(IMinecraft.mc.player.getX() - IMinecraft.mc.player.prevX, IMinecraft.mc.player.getZ() - IMinecraft.mc.player.prevZ), 0.22
               );
               double computedAmount = Math.min(amount * Math.min(computedZ / computedX, 12.0), 4.0);
               x += firstTargetDistanceSq / amount * computedAmount;
               z += firstClosestDistanceSq / amount * computedAmount;
            }

            float angleDegrees = (float)MathHelper.wrapDegrees(
               Math.toDegrees(Math.atan2(z - IMinecraft.mc.player.getZ(), x - IMinecraft.mc.player.getX())) - 90.0
            );
            if (forward > 0.0F && strafe != 0.0F) {
               double firstX = x - IMinecraft.mc.player.getX();
               double firstZ = z - IMinecraft.mc.player.getZ();
               double firstAmount = Math.hypot(firstX, firstZ);
               double secondAmount = firstX * firstClosestDistanceSq - firstZ * firstTargetDistanceSq;
               int index = (!(secondAmount > 0.02) || !(strafe < 0.0F)) && (!(secondAmount < -0.02) || !(strafe > 0.0F)) ? 0 : 1;
               float thirdAmount = 45.0F;
               if (firstAmount > attackDistance) {
                  float fourthAmount = (float)(firstAmount - attackDistance);
                  thirdAmount = index != 0 ? Math.max(20.0F, 45.0F - fourthAmount * 16.0F) : Math.max(28.0F, 45.0F - fourthAmount * 10.0F);
               }

               DirectionRotationUtil.fixMovement(movementInput, angleDegrees + (strafe > 0.0F ? -thirdAmount : thirdAmount));
            } else {
               DirectionRotationUtil.applySilentMovement(movementInput, angleDegrees);
            }
         }
      }
   }

   public void tryAttack() {
      if (this.targetEntity != null && IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         if (!ItemUsageManager.isInteractionDelayed()) {
            if (IMinecraft.mc.currentScreen == null
               || IMinecraft.mc.player.currentScreenHandler == null
               || IMinecraft.mc.player.currentScreenHandler.getCursorStack().isEmpty()) {
               double attackDistance = this.getAttackDistance(this.targetEntity);
               boolean wallBypassEnabled = this.isWallBypassEnabled();
               this.processAttack(attackDistance, wallBypassEnabled);
            }
         }
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.SEND && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getPacket() instanceof PlayerInteractEntityC2SPacket playerInteractEntityC2SPacket && this.isAttackPacket(playerInteractEntityC2SPacket)) {
            int entityId = ((IPlayerInteractEntityC2SPacketAccessor)playerInteractEntityC2SPacket).getEntityId();
            if (IMinecraft.mc.world.getEntityById(entityId) instanceof LivingEntity target) {
               if (!IMinecraft.mc.player.isGliding() || !target.isGliding()) {
                  if (!BlockRaycastUtil.isWithinDistance(target, this.getAttackDistance(target))) {
                     event.cancel();
                  }
               }
            }
         }
      }
   }

   public boolean canAttackTarget() {
      if (this.targetEntity != null && IMinecraft.mc.player != null) {
         double attackDistance = this.getAttackDistance(this.targetEntity);
         return CombatVectorHelper.isEnabled(this.targetEntity, attackDistance, this.raycastCheckSetting.get(), this.shieldBreakSetting.get(), 0);
      } else {
         return false;
      }
   }

   @EventHandler
   public void onEntityHit(EventEntityHit event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (event.getTarget() == IMinecraft.mc.player) {
            if (event.getEntity() instanceof LivingEntity firstTargetEntity) {
               if (this.isValidTarget(firstTargetEntity)) {
                  this.targetEntity = firstTargetEntity;
               }
            }
         }
      }
   }

   public float getTargetSearchRange() {
      if (IMinecraft.mc.player.isGliding()) {
         return 50.0F;
      } else {
         return !MaceHelperModule.isOnGround()
               && (IMinecraft.mc.player == null || !IMinecraft.mc.player.getMainHandStack().isOf(Items.MACE) || IMinecraft.mc.player.isOnGround())
            ? 6.0F
            : 20.0F;
      }
   }

   public void processAttack(double amount, boolean inputEnabled) {
      boolean computedEnabled = this.raycastCheckSetting.get();
      boolean firstEnabled = this.shieldBreakSetting.get();
      if (this.canSprintReset() && CombatVectorHelper.isEnabled(this.targetEntity, amount, computedEnabled, firstEnabled, 1)) {
         this.auraTicks = 1;
      }

      if (BlockRaycastUtil.isEnabled(
         IMinecraft.mc.player.getYaw(), IMinecraft.mc.player.getPitch(), amount, this.targetEntity, inputEnabled, this.getRotationAlgorithm().raycast()
      )) {
         if (CombatVectorHelper.isEnabled(this.targetEntity, amount, computedEnabled, firstEnabled, 0)) {
            if (this.canSprintReset()) {
               this.auraTicks = 1;
            } else {
               this.executeAttack();
            }
         }
      }
   }

   public boolean isAttackPacket(PlayerInteractEntityC2SPacket playerInteractEntityC2SPacket) {
      final boolean[] blArray = new boolean[1];
      playerInteractEntityC2SPacket.handle(new Handler() {
         public void interact(Hand hand) {
         }

         public void interactAt(Hand hand, Vec3d position) {
         }

         public void attack() {
            blArray[0] = true;
         }
      });
      return blArray[0];
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         BlockRaycastUtil.initRaycast();
         CombatVectorHelper.resetVectors();
         this.updateTarget();
         if (this.targetEntity != null) {
            BaseAuraRotationAlgorithm rotationAlgorithm = this.getRotationAlgorithm();
            if (IMinecraft.mc.currentScreen != null) {
               rotationAlgorithm.canAttackTarget = this.canAttackTarget();
               rotationAlgorithm.trackTarget(this.targetEntity);
               this.tryAttack();
            } else {
               rotationAlgorithm.trackTarget(this.targetEntity);
            }
         }
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null) {
         if (this.targetEntity != null) {
            if (this.priorityMode.is("Свободная")) {
               DirectionRotationUtil.correctMovementInput(movementInput);
            } else if (this.priorityMode.is("Преследование")) {
               this.handlePursuitMovement(movementInput, this.targetEntity);
            }
         }

         if (this.auraTicks > 0) {
            movementInput.setForward(0.0F);
            movementInput.setStrafe(0.0F);
            this.auraTicks--;
         }
      }
   }

   public float[] getEffectiveAttackAndSearchRanges() {
      return IMinecraft.mc.player != null && IMinecraft.mc.player.isGliding()
         ? new float[]{5.0F, 50.0F}
         : new float[]{(float)this.getAttackDistance(null), this.getTargetSearchRange()};
   }

   @EventHandler
   public void onGameJoin(EventGameJoin event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && this.targetEntity != null) {
         BaseAuraRotationAlgorithm rotationAlgorithm = this.getRotationAlgorithm();
         if (rotationAlgorithm.hasValidTarget()) {
            rotationAlgorithm.canAttackTarget = this.canAttackTarget();
            rotationAlgorithm.trackTarget(this.targetEntity);
         }
      }
   }

   public BaseAuraRotationAlgorithm getRotationAlgorithm() {
      return this.targetSelector.getRotationAlgorithm(this.rotationModeSetting.getCurrentMode());
   }

   public void updateTarget() {
      if (!this.isEnabled()) {
         this.targetEntity = null;
      } else {
         if (this.targetEntity == null || !this.isValidTarget(this.targetEntity)) {
            this.targetEntity = this.selectTarget();
         }
      }
   }

   public boolean canSprintReset() {
      int index = this.shieldBreakSetting.get() && IMinecraft.mc.player.isUsingItem() && IMinecraft.mc.player.getItemUseTimeLeft() > 0 ? 1 : 0;
      int computedIndex = !((IClientPlayerEntity)IMinecraft.mc.player).isLastSprinting() && !IMinecraft.mc.player.isSprinting() ? 0 : 1;
      return this.sprintResetSetting.get()
         && computedIndex != 0
         && !IMinecraft.mc.player.isTouchingWater()
         && !IMinecraft.mc.player.isInLava()
         && !IMinecraft.mc.player.isSwimming()
         && !IMinecraft.mc.player.isOnGround()
         && index == 0;
   }

   public void executeAttack() {
      BlockRaycastUtil.attackWithCallbacks(this.targetEntity, this::sendShardWallPackets, () -> this.getRotationAlgorithm().resetAuraRotation(), Hand.MAIN_HAND);
   }

   public LivingEntity selectTarget() {
      if (!this.isEnabled()) {
         return null;
      }

      this.items.clear();

      for (Entity entity : IMinecraft.mc.world.getEntities()) {
         if (entity instanceof LivingEntity target && this.isValidTarget(target)) {
            this.items.add(target);
         }
      }

      if (this.items.isEmpty()) {
         return null;
      }

      switch (this.rotationMode.getCurrentMode()) {
         case "Дистанция":
            this.items.sort(Comparator.comparingDouble(inputTarget -> inputTarget.getBoundingBox().getCenter().squaredDistanceTo(IMinecraft.mc.player.getEyePos())));
            break;
         case "Здоровье":
            this.items.sort(Comparator.comparingDouble(LivingEntity::getHealth));
            break;
         case "Угол":
            this.items
               .sort(
                  Comparator.comparingDouble(
                     firstTarget -> {
                        Vec2f boundingBox = RaycastUtil.getRotationToVector(firstTarget.getBoundingBox().getCenter());
                        return Math.abs(MathHelper.wrapDegrees(boundingBox.x - IMinecraft.mc.player.getYaw()))
                           + Math.abs(MathHelper.wrapDegrees(boundingBox.y - IMinecraft.mc.player.getPitch()));
                     }
                  )
               );
      }

      return this.items.get(0);
   }

   public boolean isNaked(PlayerEntity player) {
      for (ItemStack itemStack : player.getArmorItems()) {
         if (!itemStack.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public void sendShardWallPackets() {
      if (this.sortModeSetting.is("Shard")) {
         if (this.targetEntity != null
            && IMinecraft.mc.player != null
            && IMinecraft.mc.world != null
            && IMinecraft.mc.getNetworkHandler() != null
            && IMinecraft.mc.interactionManager != null) {
            if (!IMinecraft.mc.player.canSee(this.targetEntity)) {
               Vec3d eyePos = IMinecraft.mc.player.getEyePos();
               Vec3d rotationVec = IMinecraft.mc.player.getRotationVec(1.0F).normalize();
               double attackDistance = Math.max(IMinecraft.mc.player.distanceTo(this.targetEntity), this.getAttackDistance(this.targetEntity) + 2.0);
               double boundingBox = this.targetEntity
                  .getBoundingBox()
                  .raycast(eyePos, eyePos.add(rotationVec.multiply(attackDistance)))
                  .<Double>map(eyePos::distanceTo)
                  .orElse(BlockRaycastUtil.getDistanceToEntity(this.targetEntity));
               ArrayList entries = new ArrayList();

               for (double index = 0.0; index <= boundingBox; index += 0.1) {
                  BlockPos blockPos = BlockPos.ofFloored(eyePos.add(rotationVec.multiply(index)));
                  if (!entries.contains(blockPos)) {
                     entries.add(blockPos);
                     if (!IMinecraft.mc.world.getBlockState(blockPos).isAir()
                        && !IMinecraft.mc.world.getBlockState(blockPos).getCollisionShape(IMinecraft.mc.world, blockPos).isEmpty()) {
                        BlockHitResult blockHit = IMinecraft.mc
                           .world
                           .raycast(
                              new RaycastContext(
                                 eyePos.add(rotationVec.multiply(index - 0.2)),
                                 eyePos.add(rotationVec.multiply(index + 0.2)),
                                 ShapeType.COLLIDER,
                                 FluidHandling.NONE,
                                 IMinecraft.mc.player
                              )
                           );
                        Direction direction = blockHit.getType() == Type.BLOCK ? blockHit.getSide() : Direction.UP;
                        IMinecraft.mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(Action.ABORT_DESTROY_BLOCK, blockPos, Direction.DOWN));
                        ((ClientPlayerInteractionManagerInvoker)IMinecraft.mc.interactionManager)
                           .whylol$sendSequencedPacket(IMinecraft.mc.world, inputIndex -> new PlayerActionC2SPacket(Action.STOP_DESTROY_BLOCK, blockPos, direction, inputIndex));
                     }
                  }
               }
            }
         }
      }
   }

   public void resetTarget() {
      this.targetEntity = null;
      this.targetSelector.resetAll();
      if (fun.shpak.manager.rotation.RotationController.INSTANCE != null && IMinecraft.mc.player != null) {
         fun.shpak.manager.rotation.FreeLookController.setYaw(IMinecraft.mc.player.getYaw());
         fun.shpak.manager.rotation.FreeLookController.setPitch(IMinecraft.mc.player.getPitch());
         fun.shpak.manager.rotation.RotationController.INSTANCE.resetRotation();
      }

      BlockRaycastUtil.resetRaycast();
      CombatVectorHelper.reset();
      this.auraTicks = 0;
      this.targetYawDifference = 0.0F;
      DirectionRotationUtil.resetDirectionRotation();
   }

   public LivingEntity getTargetEntity() {
      return this.targetEntity;
   }
}
