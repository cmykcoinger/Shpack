package fun.shpak.mixin;

import fun.shpak.event.EventEntityHit;
import fun.shpak.event.EventItemUse;
import fun.shpak.event.EventManager;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
   @Inject(method = "interactItem(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;)Lnet/minecraft/util/ActionResult;", at = @At("HEAD"))
   private void shpak$captureItemUse(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> callback) {
      if (EventManager.hasListeners(EventItemUse.class)) {
         new EventItemUse(player.getStackInHand(hand).copy()).dispatch();
      }
   }

   @Inject(method = "interactBlock(Lnet/minecraft/client/network/ClientPlayerEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/util/hit/BlockHitResult;)Lnet/minecraft/util/ActionResult;", at = @At("HEAD"))
   private void shpak$captureBlockUse(ClientPlayerEntity player, Hand hand, BlockHitResult blockHit, CallbackInfoReturnable<ActionResult> callback) {
      if (EventManager.hasListeners(EventItemUse.class)) {
         new EventItemUse(player.getStackInHand(hand).copy()).dispatch();
      }
   }

   @Inject(method = "attackEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
   public void attackEntity(PlayerEntity playerEntity, Entity entity, CallbackInfo callbackInfo) {
      try {
         if (playerEntity != null && entity != null) {
            EventEntityHit event = new EventEntityHit(playerEntity, entity);
            EventManager.call(event);
            if (event.isCancelled()) {
               callbackInfo.cancel();
            }
         }
      } catch (Exception exception) {
      }
   }
}
