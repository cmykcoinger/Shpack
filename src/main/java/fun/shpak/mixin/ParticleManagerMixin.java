package fun.shpak.mixin;

import fun.shpak.module.render.ParticlesModule;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
   @Inject(method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;I)V", at = @At("HEAD"), cancellable = true)
   private void shpak$hideTotemParticles(Entity entity, ParticleEffect particleEffect, int index, CallbackInfo callbackInfo) {
      if (particleEffect.getType() == ParticleTypes.TOTEM_OF_UNDYING && ParticlesModule.INSTANCE.shouldSpawnParticle()) {
         callbackInfo.cancel();
      }
   }
}
