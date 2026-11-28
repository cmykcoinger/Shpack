package fun.shpak.mixin;

import fun.shpak.module.render.HandUtilModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(method = "getHandSwingDuration()I", at = @At("HEAD"), cancellable = true)
   private void onGetHandSwingDuration(CallbackInfoReturnable<Integer> callback) {
      if ((Object)this == MinecraftClient.getInstance().player) {
         if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
            HandUtilModule handUtilModule = ModuleCategoryRegistry.handUtilModule;
            if (handUtilModule != null && handUtilModule.shouldModifySwing()) {
               callback.setReturnValue(handUtilModule.getSwingDuration());
            }
         }
      }
   }
}
