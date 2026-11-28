package fun.shpak.manager.rotation;
import fun.shpak.util.math.*;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventMove;
import fun.shpak.event.EventPostTick;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.util.math.MouseSensitivityQuantizer;
import fun.shpak.util.IMinecraft;
import net.minecraft.util.math.MathHelper;

public class RotationController implements IMinecraft {
   public static fun.shpak.manager.rotation.RotationController INSTANCE;
   public fun.shpak.manager.rotation.RotationController.State state = fun.shpak.manager.rotation.RotationController.State.IDLE;
   public float currentYaw;
   public float currentPitch;
   public float targetYaw;
   public float targetPitch;
   public int priority;
   public int resetDelayTicks;
   public int rotationSteps;
   public Rotation rotation;

   public RotationController() {
      INSTANCE = this;
      EventManager.register(this);
   }

   public boolean isEnabled() {
      return !this.state.equals(fun.shpak.manager.rotation.RotationController.State.IDLE);
   }

   public int getRotationSteps() {
      return this.rotationSteps;
   }

   public int getPriority() {
      return this.priority;
   }

   public fun.shpak.manager.rotation.RotationController setTargetYaw(float inputTargetYaw) {
      this.targetYaw = inputTargetYaw;
      return this;
   }

   public fun.shpak.manager.rotation.RotationController setTargetPitch(float inputTargetPitch) {
      this.targetPitch = inputTargetPitch;
      return this;
   }

   public static double getSpeed(float baseAngle, float forward, float strafe) {
      if (forward < 0.0F) {
         baseAngle += 180.0F;
      }

      float amount = 1.0F;
      if (forward < 0.0F) {
         amount = -0.5F;
      }

      if (forward > 0.0F) {
         amount = 0.5F;
      }

      if (strafe > 0.0F) {
         baseAngle -= 90.0F * amount;
      }

      if (strafe < 0.0F) {
         baseAngle += 90.0F * amount;
      }

      return Math.toRadians(baseAngle);
   }

   public fun.shpak.manager.rotation.RotationController setCurrentYaw(float inputCurrentYaw) {
      this.currentYaw = inputCurrentYaw;
      return this;
   }

   public fun.shpak.manager.rotation.RotationController withResetDelay(int count) {
      this.resetDelayTicks = count;
      return this;
   }

   public fun.shpak.manager.rotation.RotationController.State getState() {
      return this.state;
   }

   public void resetRotation() {
      this.withState(fun.shpak.manager.rotation.RotationController.State.IDLE);
      this.withPriority(0);
      fun.shpak.manager.rotation.FreeLookController.setEnabled(false);
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null) {
         if (this.getState().equals(fun.shpak.manager.rotation.RotationController.State.AIM) && this.getRotationSteps() > this.getResetDelayTicks()) {
            fun.shpak.manager.rotation.FreeLookController.setYaw(IMinecraft.mc.player.getYaw());
            fun.shpak.manager.rotation.FreeLookController.setPitch(IMinecraft.mc.player.getPitch());
            this.resetRotation();
         }

         this.rotationSteps++;
      }
   }

   public int getResetDelayTicks() {
      return this.resetDelayTicks;
   }

   public fun.shpak.manager.rotation.RotationController setRotationSteps(int count) {
      this.rotationSteps = count;
      return this;
   }

   @EventHandler
   public void onMove(EventMove event) {
      if (this.isEnabled()) {
         correctMovement(event, MathHelper.wrapDegrees(IMinecraft.mc.gameRenderer.getCamera().getYaw()));
      }
   }

   public fun.shpak.manager.rotation.RotationController withPriority(int count) {
      this.priority = count;
      return this;
   }

   public static void applyRotation(Rotation inputRotation, float inputCurrentYaw, float inputCurrentPitch, float inputTargetYaw, float inputTargetPitch, int inputResetDelayTicks, int inputPriority, boolean enabled) {
      fun.shpak.manager.rotation.RotationController instance = INSTANCE;
      if (IMinecraft.mc.player != null) {
         if (instance.getPriority() <= inputPriority) {
            if (instance.getState().equals(fun.shpak.manager.rotation.RotationController.State.IDLE) && !enabled) {
               fun.shpak.manager.rotation.FreeLookController.setEnabled(true);
            }

            instance.setCurrentYaw(inputCurrentYaw);
            instance.setCurrentPitch(inputCurrentPitch);
            instance.setTargetYaw(inputTargetYaw);
            instance.setTargetPitch(inputTargetPitch);
            instance.withResetDelay(inputResetDelayTicks);
            instance.withPriority(inputPriority);
            instance.withState(fun.shpak.manager.rotation.RotationController.State.AIM);
            instance.withRotation(inputRotation);
            instance.isWithinRotationTolerance(inputRotation, inputCurrentYaw, inputCurrentPitch);
         }
      }
   }

   public fun.shpak.manager.rotation.RotationController withState(fun.shpak.manager.rotation.RotationController.State inputState) {
      this.state = inputState;
      return this;
   }

   public fun.shpak.manager.rotation.RotationController setCurrentPitch(float inputCurrentPitch) {
      this.currentPitch = inputCurrentPitch;
      return this;
   }

   public fun.shpak.manager.rotation.RotationController withRotation(Rotation inputRotation) {
      this.rotation = inputRotation;
      return this;
   }

   public static void correctMovement(EventMove movementInput, float baseAngle) {
      float value = movementInput.getForward();
      float strafe = movementInput.getStrafe();
      if (value != 0.0F || strafe != 0.0F) {
         double angleDegrees = MathHelper.wrapDegrees(Math.toDegrees(getSpeed(baseAngle, value, strafe)));
         float forward = 0.0F;
         float computedStrafe = 0.0F;
         float amount = Float.MAX_VALUE;

         for (float computedForward = -1.0F; computedForward <= 1.0F; computedForward++) {
            for (float firstStrafe = -1.0F; firstStrafe <= 1.0F; firstStrafe++) {
               if (computedForward != 0.0F || firstStrafe != 0.0F) {
                  double computedAngleDegrees = MathHelper.wrapDegrees(Math.toDegrees(getSpeed(baseAngle, computedForward, firstStrafe)));
                  float computedAmount = Math.abs(MathHelper.wrapDegrees((float)(angleDegrees - computedAngleDegrees)));
                  if (computedAmount < amount) {
                     amount = computedAmount;
                     forward = computedForward;
                     computedStrafe = firstStrafe;
                  }
               }
            }
         }

         movementInput.setValue(forward);
         movementInput.setStrafe(computedStrafe);
      }
   }

   public boolean isWithinRotationTolerance(Rotation targetRot, float maxDeltaYaw, float maxDeltaPitch) {
      if (IMinecraft.mc.player == null) {
         return false;
      }

      Rotation playerRot = new Rotation(IMinecraft.mc.player);
      float yawDiff = MathHelper.wrapDegrees(targetRot.getYaw() - playerRot.getYaw());
      float pitchDiff = targetRot.getPitch() - playerRot.getPitch();
      float maximum = Math.min(Math.abs(yawDiff), maxDeltaYaw);
      float computedMaximum = Math.min(Math.abs(pitchDiff), maxDeltaPitch);
      float amount = fun.shpak.util.math.MouseSensitivityQuantizer.snapAngle(MathHelper.clamp(yawDiff, -maximum, maximum));
      float computedAmount = fun.shpak.util.math.MouseSensitivityQuantizer.snapAngle(MathHelper.clamp(pitchDiff, -computedMaximum, computedMaximum));
      IMinecraft.mc.player.setYaw(IMinecraft.mc.player.getYaw() + amount);
      IMinecraft.mc.player.setPitch(MathHelper.clamp(IMinecraft.mc.player.getPitch() + computedAmount, -90.0F, 90.0F));
      this.setRotationSteps(0);
      return new Rotation(IMinecraft.mc.player).angularDistanceTo(targetRot) < 1.0F;
   }

   public float getCurrentPitch() {
      return this.currentPitch;
   }

   public Rotation getRotation() {
      return this.rotation;
   }

   public float getTargetYaw() {
      return this.targetYaw;
   }

   public float getTargetPitch() {
      return this.targetPitch;
   }

   public float getCurrentYaw() {
      return this.currentYaw;
   }

   public enum State {
      AIM,
      RESET,
      IDLE;
   }
}
