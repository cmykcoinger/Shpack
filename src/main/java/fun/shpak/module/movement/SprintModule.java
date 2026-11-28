package fun.shpak.module.movement;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;

public class SprintModule extends Module {
   public static final SprintModule INSTANCE = new SprintModule();
   public static final MinecraftClient client = MinecraftClient.getInstance();
   public final BooleanSetting keepSprintSetting = new BooleanSetting("Сохранять в воде", false);
   public static boolean sprintingActive;
   public static long sprintTimer = 0L;
   public static int sprintTicks = 0;
   public static boolean sprintPending = false;
   public ClientPlayerEntity prevPlayer;

   public SprintModule() {
      super("Sprint", "Автоматический бег", Category.MOVEMENT);
      this.addSettings(this.keepSprintSetting);
   }

   public static void resetSprint() {
      sprintTicks = 0;
      sprintPending = false;
      sprintTimer = 0L;
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player == null) {
         this.prevPlayer = null;
         resetSprint();
         if (IMinecraft.mc.options != null) {
            IMinecraft.mc.options.sprintKey.setPressed(false);
         }
      } else {
         if (this.prevPlayer != IMinecraft.mc.player) {
            this.prevPlayer = IMinecraft.mc.player;
            resetSprint();
            sprintingActive = true;
         }

         int index = !IMinecraft.mc.player.isTouchingWater() && !IMinecraft.mc.player.isSubmergedInWater() ? 0 : 1;
         int currentTimeMillis = sprintTicks != 0
               || System.currentTimeMillis() < sprintTimer
               || !(IMinecraft.mc.player.input.movementForward > 0.0F)
               || IMinecraft.mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
               || !IMinecraft.mc.player.getAbilities().invulnerable && IMinecraft.mc.player.getHungerManager().getFoodLevel() <= 6
            ? 0
            : 1;
         if (this.keepSprintSetting.get() && index != 0 && IMinecraft.mc.player.isSprinting()) {
            currentTimeMillis = 1;
         }

         IMinecraft.mc.options.sprintKey.setPressed((((currentTimeMillis) & 1) != 0));
         IMinecraft.mc.player.setSprinting((((currentTimeMillis) & 1) != 0));
      }
   }

   public boolean shouldKeepSprint() {
      return this.isEnabled() && this.keepSprintSetting.get();
   }

   public static boolean canSprint() {
      return client.player != null && client.player.isSprinting()
         ? true
         : ModuleCategoryRegistry.sprintModule != null && ModuleCategoryRegistry.sprintModule.isEnabled() && sprintingActive;
   }

   public static boolean isSprintKeyPressed() {
      return sprintingActive;
   }

   public static void stopSprint(long duration) {
      sprintTimer = Math.max(sprintTimer, System.currentTimeMillis() + Math.max(0L, duration));
      sprintingActive = false;
      if (client.options != null) {
         client.options.sprintKey.setPressed(false);
      }

      if (client.player != null) {
         client.player.setSprinting(false);
      }
   }

   public static void setSprinting(boolean enabled) {
      sprintingActive = enabled;
   }

   public static void forceSprint() {
      resetSprint();
      if (client.player != null) {
         if (INSTANCE != null && INSTANCE.isEnabled()) {
            int index = !(client.player.input.movementForward > 0.0F)
                  || client.player.hasStatusEffect(StatusEffects.BLINDNESS)
                  || !client.player.getAbilities().invulnerable && client.player.getHungerManager().getFoodLevel() <= 6
               ? 0
               : 1;
            if (index != 0) {
               if (client.options != null) {
                  client.options.sprintKey.setPressed(true);
               }

               client.player.setSprinting(true);
            }
         }
      }
   }

   public static void updateSprintTimer(long inputSprintTimer) {
      sprintTimer = inputSprintTimer;
   }

   public static long getSprintTimer() {
      return sprintTimer;
   }

   public static void pauseSprint(long duration) {
      sprintPending = sprintPending | canSprint();
      sprintTicks++;
      sprintTimer = Math.max(sprintTimer, System.currentTimeMillis() + Math.max(0L, duration));
      sprintingActive = false;
      if (client.options != null) {
         client.options.sprintKey.setPressed(false);
      }

      if (client.player != null) {
         client.player.setSprinting(false);
      }
   }

   public static void resumeSprint() {
      if (sprintTicks > 0) {
         sprintTicks--;
      }

      if (sprintTicks <= 0) {
         sprintTimer = 0L;
         sprintingActive = sprintPending;
         sprintPending = false;
      }
   }

   @Override
   public void onDisable() {
      resetSprint();
      sprintingActive = false;
      this.prevPlayer = null;
      if (IMinecraft.mc.options != null) {
         IMinecraft.mc.options.sprintKey.setPressed(false);
      }

      if (IMinecraft.mc.player != null) {
         IMinecraft.mc.player.setSprinting(false);
      }

      super.onDisable();
   }

   @Override
   public void onEnable() {
      resetSprint();
      sprintingActive = true;
      super.onEnable();
   }
}
