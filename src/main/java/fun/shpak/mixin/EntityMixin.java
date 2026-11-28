package fun.shpak.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import fun.shpak.module.movement.NoPushModule;
import fun.shpak.module.render.SeeInvisiblesModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IMinecraft {
   @ModifyExpressionValue(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isControlledByPlayer()Z"))
   private boolean fixFallDistanceCalculation(boolean enabled) {
      return (Object)this == IMinecraft.mc.player ? false : enabled;
   }

   @Inject(method = "pushAwayFrom(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
   public void pushAwayFrom(CallbackInfo callback) {
      if ((Object)this == IMinecraft.mc.player && fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         NoPushModule noPushModule = ModuleCategoryRegistry.noPushModule;
         if (noPushModule != null && noPushModule.isEnabled() && noPushModule.getNoPushMode().get("Игроки")) {
            callback.cancel();
         }
      }
   }

   @Inject(method = "isPushedByFluids()Z", at = @At("RETURN"), cancellable = true)
   public void isPushedByFluids(CallbackInfoReturnable<Boolean> callback) {
      if ((Object)this == IMinecraft.mc.player && fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         NoPushModule noPushModule = ModuleCategoryRegistry.noPushModule;
         if (noPushModule != null && noPushModule.isEnabled() && noPushModule.getNoPushMode().get("Вода")) {
            callback.setReturnValue(false);
         }
      }
   }

   @Inject(method = "isInvisibleTo(Lnet/minecraft/entity/player/PlayerEntity;)Z", at = @At("HEAD"), cancellable = true)
   private void shpak$allowSeeInvisibles(PlayerEntity player, CallbackInfoReturnable<Boolean> callback) {
      if ((Object)this instanceof PlayerEntity playerEntity && fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         SeeInvisiblesModule seeInvisiblesModule = ModuleCategoryRegistry.seeInvisiblesModule;
         if (seeInvisiblesModule != null && seeInvisiblesModule.isVisible(playerEntity)) {
            callback.setReturnValue(false);
         }
      }
   }
}
