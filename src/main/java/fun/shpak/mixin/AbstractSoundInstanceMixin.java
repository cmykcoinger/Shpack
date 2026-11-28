package fun.shpak.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventPlaySound;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSoundInstance.class)
public abstract class AbstractSoundInstanceMixin {
   @Unique
   private static final ThreadLocal<EventPlaySound> shpak$soundEvent = ThreadLocal.withInitial(() -> new EventPlaySound(null, 0.0F));

   @ModifyReturnValue(method = "getVolume", at = @At("RETURN"))
   private float shpak$handleSoundVolume(float volume) {
      if (!EventManager.hasListeners(EventPlaySound.class)) {
         return volume;
      }

      EventPlaySound event = shpak$soundEvent.get().setSound((SoundInstance)this, volume);
      float speed = volume;

      try {
         EventManager.call(event);
         speed = event.getVolume();
      } catch (Exception exception) {
      } finally {
         event.setSound(null, 0.0F);
      }

      return speed;
   }
}
