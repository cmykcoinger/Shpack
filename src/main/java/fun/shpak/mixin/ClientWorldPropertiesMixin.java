package fun.shpak.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fun.shpak.module.render.CustomWorldModule;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.world.ClientWorld.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Properties.class)
public class ClientWorldPropertiesMixin {
   @Shadow
   private long timeOfDay;

   @Inject(method = "setTimeOfDay(J)V", at = @At("HEAD"), cancellable = true)
   private void shpak$setTimeOfDay(long timestamp, CallbackInfo callback) {
      CustomWorldModule customWorldModule = ModuleCategoryRegistry.customWorldModule;
      if (customWorldModule != null && customWorldModule.isCustomWeatherEnabled()) {
         this.timeOfDay = customWorldModule.getConfiguredWorldTime();
         callback.cancel();
      }
   }

   @ModifyReturnValue(method = "getTimeOfDay", at = @At("RETURN"))
   private long hookGetTime(long timestamp) {
      CustomWorldModule customWorldModule = ModuleCategoryRegistry.customWorldModule;
      return customWorldModule != null && customWorldModule.isCustomWeatherEnabled() ? customWorldModule.getConfiguredWorldTime() : timestamp;
   }
}
