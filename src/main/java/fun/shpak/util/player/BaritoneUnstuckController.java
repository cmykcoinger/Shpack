package fun.shpak.util.player;
import fun.shpak.util.math.*;

import fun.shpak.util.system.ClientLogger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class BaritoneUnstuckController {

   public static Vec3d cameraPos;
   public static long lastCalculationTime;
   public static int raySteps;
   public static boolean forwardStrafeRight;
   public static boolean inRange;
   public static boolean hasTarget;
   public static boolean backwardStrafeRight;
   public static Vec3d pos;
   public static long retreatStartedAtMillis;

   public static void onServerMessage(String text) {
      if (text != null && text.contains("Извините, но вы не можете сломать блок здесь")) {
         inRange = true;
      }
   }

   public static void tickUnstuckController() {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.player != null && instance.world != null) {
         try {
            Object object = getPrimaryBaritone();
            if (object == null) {
               reset();
               return;
            }

            Object computedObject = getAngle(object, "getPathingBehavior");
            Object firstObject = getAngle(object, "getInputOverrideHandler");
            if (computedObject == null || firstObject == null || !Boolean.TRUE.equals(getAngle(computedObject, "isPathing"))) {
               resetInput(firstObject);
               resetAngleState();
               return;
            }

            long computedLastCalculationTime = System.currentTimeMillis();
            Vec3d computedCameraPos = instance.player.getPos();
            if (cameraPos == null) {
               cameraPos = computedCameraPos;
               lastCalculationTime = computedLastCalculationTime;
            }

            if (inRange && isBreakingBlock(instance, firstObject)) {
               lookAtVec(instance, computedCameraPos);
               inRange = false;
            }

            if (hasTarget) {
               if (!(computedCameraPos.squaredDistanceTo(pos) >= 2500.0) && computedLastCalculationTime - retreatStartedAtMillis < 25000L) {
                  applyBackStrafeJumpInput(instance, firstObject);
                  cameraPos = computedCameraPos;
                  lastCalculationTime = computedLastCalculationTime;
                  return;
               }

               resetMovement(firstObject);
               hasTarget = false;
               cameraPos = computedCameraPos;
               lastCalculationTime = computedLastCalculationTime;
               return;
            }

            if (raySteps > 0) {
               applyForwardStrafeJumpInput(instance, firstObject);
               raySteps--;
               if (raySteps <= 0) {
                  resetMovement(firstObject);
                  cameraPos = instance.player.getPos();
                  lastCalculationTime = computedLastCalculationTime;
               }

               return;
            }

            if (isBreakingBlock(instance, firstObject)) {
               cameraPos = computedCameraPos;
               lastCalculationTime = computedLastCalculationTime;
               return;
            }

            if (!hasMovementInput(firstObject)) {
               cameraPos = computedCameraPos;
               lastCalculationTime = computedLastCalculationTime;
               return;
            }

            if (computedCameraPos.squaredDistanceTo(cameraPos) >= 1.0) {
               cameraPos = computedCameraPos;
               lastCalculationTime = computedLastCalculationTime;
               return;
            }

            if (computedLastCalculationTime - lastCalculationTime < 7000L) {
               return;
            }

            raySteps = 12;
            forwardStrafeRight = isEnabled(instance, forwardStrafeRight, true);
            applyForwardStrafeJumpInput(instance, firstObject);
            cameraPos = computedCameraPos;
            lastCalculationTime = computedLastCalculationTime;
         } catch (Throwable exception) {
            ClientLogger.logException("baritoneAntiStuck", "Антизастревание Baritone сброшено после сбоя", exception);
            reset();
         }
      } else {
         reset();
      }
   }

   public static void reset() {
      raySteps = 0;
      cameraPos = null;
      lastCalculationTime = 0L;
      inRange = false;
      hasTarget = false;
      pos = null;
      retreatStartedAtMillis = 0L;
   }

   public static double getAngleToVec(MinecraftClient minecraftClient, Vec3d vec3d) {
      Box Vec3i = minecraftClient.player.getBoundingBox().offset(vec3d);
      double angleToVec = 0.0;
      if (minecraftClient.world.isSpaceEmpty(minecraftClient.player, Vec3i)) {
         angleToVec++;
      }

      if (minecraftClient.world.isSpaceEmpty(minecraftClient.player, Vec3i.offset(0.0, 1.0, 0.0))) {
         angleToVec += 0.35;
      }

      return angleToVec;
   }

   public static void lookAtVec(MinecraftClient minecraftClient, Vec3d vec3d) {
      hasTarget = true;
      pos = vec3d;
      retreatStartedAtMillis = System.currentTimeMillis();
      backwardStrafeRight = isEnabled(minecraftClient, backwardStrafeRight, false);
   }

   public static void resetInput(Object object) {
      if (raySteps > 0 && object != null) {
         try {
            resetMovement(object);
         } catch (ReflectiveOperationException exception) {
         }
      }

      raySteps = 0;
      if (hasTarget && object != null) {
         try {
            resetMovement(object);
         } catch (ReflectiveOperationException firstException) {
         }
      }

      hasTarget = false;
      inRange = false;
   }

   public static void applyForwardStrafeJumpInput(MinecraftClient minecraftClient, Object object) throws ReflectiveOperationException {
      resetMovement(object);
      setInputState(object, "MOVE_FORWARD", true);
      setInputState(object, forwardStrafeRight ? "MOVE_RIGHT" : "MOVE_LEFT", true);
      if (minecraftClient.player != null && minecraftClient.player.isOnGround()) {
         setInputState(object, "JUMP", true);
      }
   }

   public static Object getPrimaryBaritone() throws ReflectiveOperationException {
      Class type = Class.forName("baritone.api.BaritoneAPI");
      Object object = type.getMethod("getProvider").invoke(null);
      return object == null ? null : object.getClass().getMethod("getPrimaryBaritone").invoke(object);
   }

   public static boolean isBreakingBlock(MinecraftClient minecraftClient, Object object) throws ReflectiveOperationException {
      return minecraftClient.interactionManager != null && minecraftClient.interactionManager.isBreakingBlock() || isInputActive(object, "CLICK_LEFT");
   }

   public static boolean isEnabled(MinecraftClient minecraftClient, boolean result, boolean enabled) {
      if (minecraftClient.player == null) {
         return result;
      }

      double angleRadians = Math.toRadians(minecraftClient.player.getYaw());
      Vec3d position = new Vec3d(-MathHelper.sin((float)angleRadians), 0.0, MathHelper.cos((float)angleRadians));
      Vec3d computedPosition = new Vec3d(position.z, 0.0, -position.x);
      Vec3d firstPosition = computedPosition.multiply(-1.0);
      Vec3d secondPosition = enabled ? position : position.multiply(-1.0);
      double amount = getAngleToVec(minecraftClient, computedPosition.multiply(0.95).add(secondPosition.multiply(0.35)));
      double computedAmount = getAngleToVec(minecraftClient, firstPosition.multiply(0.95).add(secondPosition.multiply(0.35)));
      return amount == computedAmount ? result : computedAmount > amount;
   }

   public static void resetAngleState() {
      cameraPos = null;
      lastCalculationTime = 0L;
   }

   public static boolean isInputActive(Object object, String text) throws ReflectiveOperationException {
      Object computedObject = getBaritoneInput(text);
      Object classValue = object.getClass().getMethod("isInputForcedDown", computedObject.getClass()).invoke(object, computedObject);
      return Boolean.TRUE.equals(classValue);
   }

   public static void setInputState(Object object, String text, boolean inputState) throws ReflectiveOperationException {
      Object computedObject = getBaritoneInput(text);
      object.getClass().getMethod("setInputForceState", computedObject.getClass(), boolean.class).invoke(object, computedObject, inputState);
   }

   public static Object getAngle(Object object, String text) throws ReflectiveOperationException {
      return object.getClass().getMethod(text).invoke(object);
   }

   public static void applyBackStrafeJumpInput(MinecraftClient minecraftClient, Object object) throws ReflectiveOperationException {
      resetMovement(object);
      setInputState(object, "MOVE_BACK", true);
      setInputState(object, backwardStrafeRight ? "MOVE_RIGHT" : "MOVE_LEFT", true);
      if (minecraftClient.player != null && minecraftClient.player.isOnGround()) {
         setInputState(object, "JUMP", true);
      }
   }

   public static boolean hasMovementInput(Object object) throws ReflectiveOperationException {
      return isInputActive(object, "MOVE_FORWARD")
         || isInputActive(object, "MOVE_BACK")
         || isInputActive(object, "MOVE_LEFT")
         || isInputActive(object, "MOVE_RIGHT")
         || isInputActive(object, "JUMP");
   }

   public static void resetMovement(Object object) throws ReflectiveOperationException {
      object.getClass().getMethod("clearAllKeys").invoke(object);
   }

   public static Object getBaritoneInput(String text) throws ReflectiveOperationException {
      Class type = Class.forName("baritone.api.utils.input.Input");
      return Enum.valueOf(type.asSubclass(Enum.class), text);
   }
}
