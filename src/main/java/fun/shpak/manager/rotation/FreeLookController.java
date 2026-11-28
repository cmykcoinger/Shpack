package fun.shpak.manager.rotation;
import fun.shpak.macro.*;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventMotion;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRotation;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.util.IMinecraft;
import net.minecraft.util.math.MathHelper;

public class FreeLookController implements IMinecraft {
   public static boolean freeLookEnabled;
   public static float yaw;
   public static float pitch;
   public static float smoothedYaw;
   public static float smoothedPitch;
   public static float prevYaw;
   public static float prevPitch;
   public static Object trackedPlayer;

   public static float roll;
   public static float previousRoll;
   public static boolean wasAuraActive;

   public FreeLookController() {
      EventManager.register(this);
   }

   public static void setPitch(float inputPitch) {
      pitch = inputPitch;
   }

   public static void setYaw(float inputYaw) {
      yaw = inputYaw;
   }

   public static void setEnabled(boolean enabled) {
      freeLookEnabled = enabled;
   }

   public static boolean isEnabled() {
      return freeLookEnabled;
   }

   public void applyMouseDelta(double amount, double delta) {
      pitch = MathHelper.clamp((float)(pitch + delta * 0.15), -90.0F, 90.0F);
      yaw = (float)(yaw + amount * 0.15);
   }

   @EventHandler
   public void onRotation(EventRotation event) {
      if (freeLookEnabled) {
         event.setYaw(yaw);
         event.setPitch(pitch);
      } else {
         yaw = event.getYaw();
         pitch = event.getPitch();
      }
   }

   public static float getYaw() {
      return yaw;
   }

   public static float getPitch() {
      return pitch;
   }

   public void updateRoll() {
      int index = AttackAuraModule.INSTANCE.isEnabled() && AttackAuraModule.INSTANCE.getTargetEntity() != null ? 1 : 0;
      previousRoll = roll;
      if (wasAuraActive && index == 0) {
         float amount = MathHelper.wrapDegrees(IMinecraft.mc.player.getYaw() - yaw) < 0.0F ? 1.0F : -1.0F;
         roll = previousRoll = amount * 0.0F;
      } else {
         roll *= 0.0F;
         if (Math.abs(roll) < 0.05F) {
            roll = 0.0F;
         }
      }

      wasAuraActive = (((index) & 1) != 0);
   }

   public static float lerpYaw(float progress) {
      return MathHelper.lerp(progress, prevYaw, smoothedYaw);
   }

   public static float lerpPitch(float progress) {
      return MathHelper.lerp(progress, prevPitch, smoothedPitch);
   }

   @EventHandler
   public void onMotion(EventMotion event) {
      if (freeLookEnabled && !event.isCancelled()) {
         this.applyMouseDelta(event.getDeltaX(), event.getDeltaY());
         event.cancel();
      }
   }

   public static float lerpRoll(float progress) {
      return MathHelper.lerp(progress, previousRoll, roll);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null) {
         float computedRepeatInterval = freeLookEnabled ? yaw : IMinecraft.mc.player.getYaw();
         float computedClickInterval = freeLookEnabled ? pitch : IMinecraft.mc.player.getPitch();
         if (IMinecraft.mc.player != trackedPlayer) {
            trackedPlayer = IMinecraft.mc.player;
            smoothedYaw = computedRepeatInterval;
            smoothedPitch = computedClickInterval;
         }

         prevYaw = smoothedYaw;
         prevPitch = smoothedPitch;
         smoothedYaw = smoothedYaw + (computedRepeatInterval - smoothedYaw) * 0.5F;
         smoothedPitch = smoothedPitch + (computedClickInterval - smoothedPitch) * 0.5F;
         this.updateRoll();
      }
   }
}
