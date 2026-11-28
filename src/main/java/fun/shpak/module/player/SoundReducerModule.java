package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPlaySound;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.util.Identifier;

public class SoundReducerModule extends Module {
   public static SoundReducerModule INSTANCE = new SoundReducerModule();

   public volatile int soundMask;
   public final fun.shpak.setting.SingleModeSetting soundMode = new fun.shpak.setting.SingleModeSetting("Способ обработки звуков", "Приглушение", "Приглушение", "Отключение");
   public final SliderSetting soundVolumeSetting = new SliderSetting("Громкость звука", 0.5F, 0.0F, 1.0F, 0.01F)
      .visible(() -> this.soundMode.is("Приглушение"));
   public final fun.shpak.setting.MultiToggleSetting soundModeSetting = new fun.shpak.setting.MultiToggleSetting(
      "Выберите звуки",
      new BooleanSetting("Бросание зелий/опыта", true),
      new BooleanSetting("Взрыв Крипера", false),
      new BooleanSetting("Взрыв TNT", false),
      new BooleanSetting("Наковальни", true),
      new BooleanSetting("Выстрел лука", false),
      new BooleanSetting("Крик Гаста", false),
      new BooleanSetting("Шаги скелета", false),
      new BooleanSetting("Звук портала в ад", false),
      new BooleanSetting("Ивента", true),
      new BooleanSetting("Иссушения", true),
      new BooleanSetting("Фантомы", true),
      new BooleanSetting("Трезубца", true),
      new BooleanSetting("Тотема", false),
      new BooleanSetting("Вардена", false),
      new BooleanSetting("Скалк Сенсор", false)
   );

   public SoundReducerModule() {
      super("SoundReducer", "Уменьшает громкость выбранных игровых звуков", Category.PLAYER);
      this.addSettings(this.soundMode, this.soundVolumeSetting, this.soundModeSetting);
   }

   public void updateSoundMask() {
      short computedSoundMask = 0;
      if (this.soundModeSetting.get("Бросание зелий/опыта")) {
         computedSoundMask |= 1;
      }

      if (this.soundModeSetting.get("Взрыв Крипера")) {
         computedSoundMask |= 2;
      }

      if (this.soundModeSetting.get("Взрыв TNT")) {
         computedSoundMask |= 4;
      }

      if (this.soundModeSetting.get("Наковальни")) {
         computedSoundMask |= 8;
      }

      if (this.soundModeSetting.get("Выстрел лука")) {
         computedSoundMask |= 16;
      }

      if (this.soundModeSetting.get("Крик Гаста")) {
         computedSoundMask |= 32;
      }

      if (this.soundModeSetting.get("Шаги скелета")) {
         computedSoundMask |= 64;
      }

      if (this.soundModeSetting.get("Звук портала в ад")) {
         computedSoundMask |= 128;
      }

      if (this.soundModeSetting.get("Ивента")) {
         computedSoundMask |= 256;
      }

      if (this.soundModeSetting.get("Иссушения")) {
         computedSoundMask |= 512;
      }

      if (this.soundModeSetting.get("Фантомы")) {
         computedSoundMask |= 1024;
      }

      if (this.soundModeSetting.get("Трезубца")) {
         computedSoundMask |= 2048;
      }

      if (this.soundModeSetting.get("Тотема")) {
         computedSoundMask |= 4096;
      }

      if (this.soundModeSetting.get("Вардена")) {
         computedSoundMask |= 8192;
      }

      if (this.soundModeSetting.get("Скалк Сенсор")) {
         computedSoundMask |= 16384;
      }

      this.soundMask = computedSoundMask;
   }

   @EventHandler
   public void onPlaySound(EventPlaySound event) {
      SoundInstance sound = event.getSound();
      if (sound != null) {
         Identifier id = sound.getId();
         if (id != null && this.shouldReduceSound(id.getPath())) {
            event.setVolume(this.soundMode.is("Отключение") ? 0.0F : event.getVolume() * this.soundVolumeSetting.getValue());
         }
      }
   }

   public static boolean isExplosionSound(String text) {
      return text.contains("generic") && text.contains("explode");
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      this.updateSoundMask();
   }

   public boolean shouldReduceSound(String text) {
      int computedSoundMask = this.soundMask;
      if (computedSoundMask == 0) {
         return false;
      }

      if ((computedSoundMask & 1) == 0 || !text.contains("splash_potion") && !text.contains("experience_orb") && !text.contains("lingering_potion")) {
         if ((computedSoundMask & 2) == 0 || !text.contains("creeper") && !isExplosionSound(text)) {
            if ((computedSoundMask & 4) == 0 || !text.contains("tnt") && !isExplosionSound(text)) {
               if ((computedSoundMask & 8) != 0 && text.contains("anvil")) {
                  return true;
               }

               if ((computedSoundMask & 16) == 0 || !text.contains("arrow") && !text.contains("bow")) {
                  if ((computedSoundMask & 32) != 0 && text.contains("ghast")) {
                     return true;
                  } else if ((computedSoundMask & 64) != 0 && text.contains("skeleton") && !text.contains("skeleton_horse")) {
                     return true;
                  } else if ((computedSoundMask & 128) != 0 && text.contains("portal")) {
                     return true;
                  } else if ((computedSoundMask & 256) != 0 && text.contains("entity.ender_dragon.ambient")) {
                     return true;
                  } else if ((computedSoundMask & 512) != 0 && text.contains("wither") && !text.contains("wither_skeleton")) {
                     return true;
                  } else if ((computedSoundMask & 1024) != 0 && text.contains("phantom")) {
                     return true;
                  } else if ((computedSoundMask & 2048) != 0 && text.contains("trident")) {
                     return true;
                  } else if ((computedSoundMask & 4096) != 0 && text.contains("totem")) {
                     return true;
                  } else {
                     return (computedSoundMask & 8192) != 0 && text.contains("warden") ? true : (computedSoundMask & 16384) != 0 && text.contains("sculk");
                  }
               } else {
                  return true;
               }
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   @Override
   public void onEnable() {
      this.updateSoundMask();
      super.onEnable();
   }
}
