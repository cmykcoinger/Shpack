package fun.shpak.module.combat;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventPreTick;
import fun.shpak.mixin.ClientPlayerInteractionManagerInvoker;
import fun.shpak.mixin.IClientPlayerEntity;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BlockRaycastUtil;
import fun.shpak.util.player.ItemUsageManager;
import java.util.ArrayList;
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
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class TriggerBotModule extends Module {
   public static final TriggerBotModule INSTANCE = new TriggerBotModule();
   public final SliderSetting distanceSlider = new SliderSetting("Дистанция атаки", 3.0F, 2.0F, 6.0F, 0.05F);
   public final fun.shpak.setting.SingleModeSetting triggerPriorityMode = new fun.shpak.setting.SingleModeSetting("Обход через стены", "Обычный", "Обычный", "Выкл");
   public final BooleanSetting teamCheckSetting = new BooleanSetting("Умные криты", true);
   public final BooleanSetting weaponCheckSetting = new BooleanSetting("Сброс спринта", true);
   public final BooleanSetting weaponOnlySetting = new BooleanSetting("Не бить когда ешь", true);
   public final BooleanSetting critOnlySetting = new BooleanSetting("Только меч", false);
   public final BooleanSetting shieldCheckSetting = new BooleanSetting("Не бить в инвентаре", true);
   public final fun.shpak.setting.MultiToggleSetting triggersSetting = new fun.shpak.setting.MultiToggleSetting(
      "Триггеры", this.teamCheckSetting, this.weaponCheckSetting, this.weaponOnlySetting, this.critOnlySetting, this.shieldCheckSetting
   );
   public final fun.shpak.setting.MultiToggleSetting triggerMode = new fun.shpak.setting.MultiToggleSetting(
      "Таргеты",
      new BooleanSetting("Игроки", true),
      new BooleanSetting("Голые", true),
      new BooleanSetting("Невидимки", true),
      new BooleanSetting("Мирные", false),
      new BooleanSetting("Мобы", true)
   );
   public LivingEntity targetEntity;
   public int triggerCooldown;

   public TriggerBotModule() {
      super("TriggerBot", "Автоматически атакует цель под прицелом без ротации с системой критов", Category.COMBAT);
      this.addSettings(this.distanceSlider, this.triggerPriorityMode, this.triggersSetting, this.triggerMode);
   }

   public boolean isAllowedEntityType(LivingEntity target) {
      if (target != null && target != IMinecraft.mc.player) {
         if (!target.isAlive() || target.getHealth() <= 0.0F) {
            return false;
         }

         if (!(target instanceof ArmorStandEntity) && !(target instanceof IronGolemEntity) && !(target instanceof BatEntity)) {
            if (target instanceof PlayerEntity player) {
               if (!this.triggerMode.get("Игроки")) {
                  return false;
               }

               if (this.isValidTarget(player) && !this.triggerMode.get("Голые")) {
                  return false;
               }

               if (player.hasStatusEffect(StatusEffects.INVISIBILITY) && !this.triggerMode.get("Невидимки")) {
                  return false;
               }

               if (Shpak.INSTANCE.friendStorage.isFriend(target.getName().getString())) {
                  return false;
               }
            } else if (!(target instanceof PassiveEntity) && !(target instanceof CodEntity)) {
               if (!(target instanceof HostileEntity)) {
                  return false;
               }

               if (!this.triggerMode.get("Мобы")) {
                  return false;
               }
            } else if (!this.triggerMode.get("Мирные")) {
               return false;
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean isValidTarget(PlayerEntity player) {
      for (ItemStack itemStack : player.getArmorItems()) {
         if (!itemStack.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.triggerCooldown = 0;
      this.targetEntity = null;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.triggerCooldown = 0;
      this.targetEntity = null;
   }

   @EventHandler
   public void onPreTick(EventPreTick event) {
      if (event.isPre() && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         this.targetEntity = this.getTargetUnderCrosshair();
         if (this.targetEntity != null) {
            this.attackTarget(this.targetEntity);
         }
      }
   }

   public boolean isWallBypassEnabled() {
      return !this.triggerPriorityMode.is("Выкл");
   }

   public LivingEntity updateAndGetTarget() {
      if (this.isEnabled() && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         this.targetEntity = this.getTargetUnderCrosshair();
         return this.targetEntity;
      } else {
         this.targetEntity = null;
         return null;
      }
   }

   public double getDistance(LivingEntity target) {
      if (IMinecraft.mc.player == null) {
         return this.distanceSlider.getValue();
      } else {
         return target != null && IMinecraft.mc.player.isGliding() && target.isGliding() ? 5.0 : this.distanceSlider.getValue();
      }
   }

   public void attackTarget(LivingEntity target) {
      if (target != null && IMinecraft.mc.player != null && IMinecraft.mc.interactionManager != null) {
         if (!ItemUsageManager.isInteractionDelayed()) {
            if (!this.shieldCheckSetting.get() || IMinecraft.mc.currentScreen == null) {
               if (IMinecraft.mc.currentScreen == null
                  || IMinecraft.mc.player.currentScreenHandler == null
                  || IMinecraft.mc.player.currentScreenHandler.getCursorStack().isEmpty()) {
                  if (!this.critOnlySetting.get() || IMinecraft.mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) {
                     double distance = this.getDistance(target);
                     int index = this.weaponOnlySetting.get() && IMinecraft.mc.player.isUsingItem() && IMinecraft.mc.player.getItemUseTimeLeft() > 0 ? 1 : 0;
                     int computedIndex = !((IClientPlayerEntity)IMinecraft.mc.player).isLastSprinting() && !IMinecraft.mc.player.isSprinting() ? 0 : 1;
                     if (this.weaponCheckSetting.get()
                        && computedIndex != 0
                        && IMinecraft.mc.currentScreen == null
                        && !IMinecraft.mc.player.isTouchingWater()
                        && !IMinecraft.mc.player.isInLava()
                        && !IMinecraft.mc.player.isSwimming()
                        && index == 0
                        && BlockRaycastUtil.isWithinDistance(target, distance)
                        && BlockRaycastUtil.isAttackCooldownReady()
                        && BlockRaycastUtil.isRaycastValid()) {
                        this.triggerCooldown = 1;
                     }

                     if (BlockRaycastUtil.canHitEntityAtRange(target, distance, this.teamCheckSetting.get(), this.weaponOnlySetting.get())) {
                        if (this.weaponCheckSetting.get()
                           && computedIndex != 0
                           && IMinecraft.mc.currentScreen == null
                           && !IMinecraft.mc.player.isTouchingWater()
                           && !IMinecraft.mc.player.isInLava()
                           && !IMinecraft.mc.player.isSwimming()
                           && !IMinecraft.mc.player.isOnGround()
                           && index == 0) {
                           this.triggerCooldown = 1;
                           if (((IClientPlayerEntity)IMinecraft.mc.player).isLastSprinting() || IMinecraft.mc.player.isSprinting()) {
                              return;
                           }
                        }

                        BlockRaycastUtil.attackWithCallbacks(target, this::sendShardWallPackets, null, Hand.MAIN_HAND);
                     }
                  }
               }
            }
         }
      }
   }

   public LivingEntity getTargetUnderCrosshair() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         double value = this.distanceSlider.getValue();
         if (IMinecraft.mc.crosshairTarget instanceof EntityHitResult entityHit
            && entityHit.getEntity() instanceof LivingEntity targetUnderCrosshair
            && this.isAllowedEntityType(targetUnderCrosshair)
            && BlockRaycastUtil.isWithinDistance(targetUnderCrosshair, this.getDistance(targetUnderCrosshair))) {
            return targetUnderCrosshair;
         } else {
            LivingEntity computedTargetUnderCrosshair = null;
            double amount = value * value;

            for (Entity entity : IMinecraft.mc.world.getEntities()) {
               if (entity instanceof LivingEntity firstEntity && this.isAllowedEntityType(firstEntity)) {
                  double distance = this.getDistance(firstEntity);
                  if (BlockRaycastUtil.isWithinDistance(firstEntity, distance)
                     && BlockRaycastUtil.raycastEntityHit(
                        IMinecraft.mc.player.getYaw(), IMinecraft.mc.player.getPitch(), distance, firstEntity, this.isWallBypassEnabled()
                     )) {
                     double computedAmount = firstEntity.squaredDistanceTo(IMinecraft.mc.player);
                     if (computedAmount < amount) {
                        amount = computedAmount;
                        computedTargetUnderCrosshair = firstEntity;
                     }
                  }
               }
            }

            return computedTargetUnderCrosshair;
         }
      } else {
         return null;
      }
   }

   @EventHandler
   public void onMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null) {
         if (this.triggerCooldown > 0) {
            movementInput.setForward(0.0F);
            movementInput.setStrafe(0.0F);
            this.triggerCooldown--;
         }
      }
   }

   public void sendShardWallPackets() {
      if (this.triggerPriorityMode.is("Shard")) {
         if (this.targetEntity != null
            && IMinecraft.mc.player != null
            && IMinecraft.mc.world != null
            && IMinecraft.mc.getNetworkHandler() != null
            && IMinecraft.mc.interactionManager != null) {
            if (!IMinecraft.mc.player.canSee(this.targetEntity)) {
               Vec3d eyePos = IMinecraft.mc.player.getEyePos();
               Vec3d rotationVec = IMinecraft.mc.player.getRotationVec(1.0F).normalize();
               double distance = Math.max(IMinecraft.mc.player.distanceTo(this.targetEntity), this.getDistance(this.targetEntity) + 2.0);
               double boundingBox = this.targetEntity
                  .getBoundingBox()
                  .raycast(eyePos, eyePos.add(rotationVec.multiply(distance)))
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

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         BlockRaycastUtil.initRaycast();
         this.targetEntity = this.getTargetUnderCrosshair();
      } else {
         this.targetEntity = null;
      }
   }
}
