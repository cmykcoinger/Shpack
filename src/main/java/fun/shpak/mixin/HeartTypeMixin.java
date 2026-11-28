package fun.shpak.mixin;

import fun.shpak.module.render.RemovalsModule;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.hud.InGameHud$HeartType")
public class HeartTypeMixin {
   private static Object shpak$normal;

   @Inject(method = "fromPlayerState(Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/client/gui/hud/InGameHud$HeartType;", at = @At("RETURN"), cancellable = true)
   private static void shpak$dropWitheredHearts(PlayerEntity player, CallbackInfoReturnable<Object> callback) {
      if (callback.getReturnValue() instanceof Enum enumValue && "WITHERED".equals(enumValue.name())) {
         RemovalsModule removalsModule = RemovalsModule.INSTANCE;
         if (removalsModule != null && removalsModule.isWeatherRemoved()) {
            if (shpak$normal == null) {
               for (Enum shpakNormal : (Enum[])enumValue.getDeclaringClass().getEnumConstants()) {
                  if ("NORMAL".equals(shpakNormal.name())) {
                     shpak$normal = shpakNormal;
                     break;
                  }
               }
            }

            if (shpak$normal != null) {
               callback.setReturnValue(shpak$normal);
            }
         }
      }
   }
}
