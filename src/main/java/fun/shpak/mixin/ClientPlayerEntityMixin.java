package fun.shpak.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventPosition;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventSprint;
import fun.shpak.event.EventWindowResize;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.manager.rotation.RotationController;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.event.EventSprintKey;
import fun.shpak.event.PlayerTickEndEvent;
import fun.shpak.util.system.ProtocolVersionHelper;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin extends PlayerEntity implements IMinecraft {
   @Shadow
   @Final
   public ClientPlayNetworkHandler networkHandler;

   public ClientPlayerEntityMixin(World world, BlockPos blockPos, float amount, GameProfile gameProfile) {
      super(world, blockPos, amount, gameProfile);
   }

   @Shadow
   public abstract void closeScreen();

   @Inject(method = "tick()V", at = @At(value = "HEAD", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;tick()V"))
   private void onTick(CallbackInfo callback) {
      if (EventManager.hasListeners(EventPostTick.class)) {
         new EventPostTick().dispatch();
      }
   }

   @Inject(method = "tick()V", at = @At(value = "TAIL", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;tick()V"))
   private void onTickPost(CallbackInfo callback) {
      if (EventManager.hasListeners(fun.shpak.event.PlayerTickEndEvent.class)) {
         new fun.shpak.event.PlayerTickEndEvent().dispatch();
      }

      if (this.shouldSyncRotation()) {
         this.headYaw = this.getYaw();
         this.prevHeadYaw = this.getYaw();
         this.bodyYaw = this.getYaw();
         this.prevBodyYaw = this.getYaw();
      }
   }

   @Unique
   private boolean shouldSyncRotation() {
      return ModuleCategoryRegistry.attackAuraModule.isEnabled() && AttackAuraModule.hitDelaySetting.get() && fun.shpak.manager.rotation.RotationController.INSTANCE.isEnabled();
   }

   @WrapOperation(method = "tickMovement()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/KeyBinding;isPressed()Z", ordinal = 1), require = 1)
   private boolean onSprintKeyPressed(KeyBinding keyBinding, Operation<Boolean> original) {
      if (!ProtocolVersionHelper.isLegacyProtocol() || !this.horizontalCollision && !this.collidedSoftly) {
         EventSprintKey sprintKeyEvent = new EventSprintKey();
         sprintKeyEvent.dispatch();
         return sprintKeyEvent.isCancelled() ? false : original.call(keyBinding);
      } else {
         return false;
      }
   }

   @Redirect(method = "tickMovement()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"), require = 0)
   private boolean onSlowDownRedirect(ClientPlayerEntity player) {
      if (player.isUsingItem()) {
         EventSprint event = new EventSprint();
         event.dispatch();
         return player.isUsingItem() && player.getVehicle() == null && !event.isCancelled();
      } else {
         return player.isUsingItem() && player.getVehicle() == null;
      }
   }

   @Inject(method = "pushOutOfBlocks(DD)V", at = @At("HEAD"), cancellable = true)
   public void pushOutOfBlocks(double amount, double inputAmount, CallbackInfo callbackInfo) {
      if (ModuleCategoryRegistry.noPushModule.isEnabled() && ModuleCategoryRegistry.noPushModule.getNoPushMode().get("Блоки")
         || ModuleCategoryRegistry.freeCamModule != null && ModuleCategoryRegistry.freeCamModule.isEnabled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V", at = @At("HEAD"), cancellable = true)
   private void onMoveHook(MovementType movementType, Vec3d pos, @NotNull CallbackInfo notNullCallbackInfo) {
      EventPosition event = new EventPosition(pos);
      event.dispatch();
      if (event.isCancelled() || !event.getPos().equals(pos)) {
         if (event.isCancelled()) {
            notNullCallbackInfo.cancel();
         } else {
            double x = this.getX();
            double z = this.getZ();
            super.move(movementType, event.getPos());
            float computedX = (float)Math.sqrt(Math.pow(this.getX() - x, 2.0) + Math.pow(this.getZ() - z, 2.0));
            this.updateLimbs(computedX);
            notNullCallbackInfo.cancel();
         }
      }
   }

   @Inject(method = "closeHandledScreen()V", at = @At("HEAD"), cancellable = true)
   private void onCloseHandledScreen(CallbackInfo callback) {
      int syncId = this.currentScreenHandler.syncId;
      EventWindowResize event = new EventWindowResize(syncId);
      event.dispatch();
      if (!event.isCancelled()) {
         this.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(syncId));
      }

      this.closeScreen();
      callback.cancel();
   }

   @Inject(method = "dropSelectedItem(Z)Z", at = @At("HEAD"), cancellable = true)
   private void onDropSelectedItem(boolean enabled, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      if (ModuleCategoryRegistry.lockSlotModule != null && ModuleCategoryRegistry.lockSlotModule.shouldBlockMainHandDrop()) {
         callbackInfoReturnable.setReturnValue(false);
      }
   }
}
