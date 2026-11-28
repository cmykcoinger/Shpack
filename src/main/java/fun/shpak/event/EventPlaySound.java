package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.client.sound.SoundInstance;

public class EventPlaySound extends fun.shpak.event.CancellableEvent {
   public SoundInstance sound;
   public float volume;

   public EventPlaySound(SoundInstance soundInstance, float inputVolume) {
      this.sound = soundInstance;
      this.volume = inputVolume;
   }

   public float getVolume() {
      return this.volume;
   }

   public SoundInstance getSound() {
      return this.sound;
   }

   public void setVolume(float inputVolume) {
      this.volume = inputVolume;
   }

   public EventPlaySound setSound(SoundInstance soundInstance, float inputVolume) {
      this.sound = soundInstance;
      this.volume = inputVolume;
      this.setCancelled(false);
      return this;
   }
}
