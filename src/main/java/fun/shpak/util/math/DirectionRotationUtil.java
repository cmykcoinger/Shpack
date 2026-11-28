package fun.shpak.util.math;

import fun.shpak.event.EventMovementInput;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.util.IMinecraft;
import java.util.Objects;
import net.minecraft.entity.Entity;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class DirectionRotationUtil implements IMinecraft {
   public static int directionIndex = 0;

   public DirectionRotationUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static void setMotionFactorX(double amount) {
      double[] doubleValues = calculateDirection(amount);
      Objects.requireNonNull(IMinecraft.mc.player).setVelocity(doubleValues[0], IMinecraft.mc.player.getVelocity().getY(), doubleValues[1]);
   }

   public static double[] calculateDirection(double amount) {
      if (IMinecraft.mc.player == null) {
         return new double[]{0.0, 0.0};
      }

      float computedAmount = IMinecraft.mc.player.input.movementForward;
      float firstAmount = IMinecraft.mc.player.input.movementSideways;
      float yaw = IMinecraft.mc.player.getYaw();
      if (computedAmount != 0.0F) {
         if (firstAmount > 0.0F) {
            yaw += computedAmount > 0.0F ? -45.0F : 45.0F;
         } else if (firstAmount < 0.0F) {
            yaw += computedAmount > 0.0F ? 45.0F : -45.0F;
         }

         firstAmount = 0.0F;
         computedAmount = computedAmount > 0.0F ? 1.0F : -1.0F;
      }

      double angleRadians = Math.sin(Math.toRadians(yaw + 90.0F));
      double computedAngleRadians = Math.cos(Math.toRadians(yaw + 90.0F));
      double secondAmount = computedAmount * amount * computedAngleRadians + firstAmount * amount * angleRadians;
      double thirdAmount = computedAmount * amount * angleRadians - firstAmount * amount * computedAngleRadians;
      return new double[]{secondAmount, thirdAmount};
   }

   public static PlayerInput applyDirectionalInput(PlayerInput playerInput, double amount, float inputAmount) {
      byte byteValue = (byte)(playerInput.forward() ? 1 : 0);
      byte computedByteValue = (byte)(playerInput.backward() ? 1 : 0);
      byte firstByteValue = (byte)(playerInput.left() ? 1 : 0);
      byte secondByteValue = (byte)(playerInput.right() ? 1 : 0);
      if (amount >= -90.0F + inputAmount && amount <= 90.0F - inputAmount) {
         byteValue = 1;
      } else if (amount < -90.0F - inputAmount || amount > 90.0F + inputAmount) {
         computedByteValue = 1;
      }

      if (amount >= 0.0F + inputAmount && amount <= 180.0F - inputAmount) {
         secondByteValue = 1;
      } else if (amount >= -180.0F + inputAmount && amount <= 0.0F - inputAmount) {
         firstByteValue = 1;
      }

      return new PlayerInput((((byteValue) & 1) != 0), (((computedByteValue) & 1) != 0), (((firstByteValue) & 1) != 0), (((secondByteValue) & 1) != 0), playerInput.jump(), playerInput.sneak(), playerInput.sprint());
   }

   public static double getSpeed(float inputAmount, float speed, float dist) {
      if (speed < 0.0F) {
         inputAmount += 180.0F;
      }

      float amount = 1.0F;
      if (speed < 0.0F) {
         amount = -0.5F;
      }

      if (speed > 0.0F) {
         amount = 0.5F;
      }

      if (dist > 0.0F) {
         inputAmount -= 90.0F * amount;
      }

      if (dist < 0.0F) {
         inputAmount += 90.0F * amount;
      }

      return Math.toRadians(inputAmount);
   }

   public static void setMotionVector(double amount, double delta) {
      double[] doubleValues = calculateDirection(amount);
      Objects.requireNonNull(IMinecraft.mc.player).setVelocity(doubleValues[0], delta, doubleValues[1]);
   }

   public static double calculateDirectionAngle(Vec3d vec3d, float amount) {
      float speed = (float)Math.atan2(-vec3d.x, vec3d.z);
      double angleRadians = Math.toRadians(MathHelper.wrapDegrees(amount));
      return Math.toDegrees(MathHelper.wrapDegrees(speed - angleRadians));
   }

   public static double getEntitySpeed(Entity entity) {
      double x = entity.getX() - entity.prevX;
      double delta = entity.getY() - entity.prevY;
      double z = entity.getZ() - entity.prevZ;
      return Math.sqrt(x * x + z * z + delta * delta);
   }

   public static int directionToQuadrant(float amount) {
      amount = MathHelper.wrapDegrees(amount);
      int computedDirectionIndex = Math.round(amount / 45.0F);
      if (computedDirectionIndex == -4) {
         computedDirectionIndex = 4;
      }

      float computedAmount = directionIndex * 45.0F;
      float firstAmount = Math.abs(MathHelper.wrapDegrees(amount - computedAmount));
      if (firstAmount <= 26.5F) {
         return directionIndex;
      }

      directionIndex = computedDirectionIndex;
      return computedDirectionIndex;
   }

   public static boolean isPlayerMoving() {
      return IMinecraft.mc.player != null && (IMinecraft.mc.player.input.movementForward != 0.0F || IMinecraft.mc.player.input.movementSideways != 0.0F);
   }

   public static PlayerInput adjustPlayerInput(PlayerInput playerInput, double amount) {
      return applyDirectionalInput(playerInput, amount, 20.0F);
   }

   public static void applySilentMovement(EventMovementInput movementInput, float amount) {
      if (IMinecraft.mc.player != null) {
         if (movementInput.getForward() != 0.0F || movementInput.getStrafe() != 0.0F) {
            float angleDegrees = (float)Math.toDegrees(getSpeed(amount, movementInput.getForward(), movementInput.getStrafe()));
            fixMovement(movementInput, angleDegrees);
         }
      }
   }

   public static void fixMovement(EventMovementInput movementInput, float amount) {
      if (IMinecraft.mc.player != null) {
         float forward = movementInput.getForward();
         float strafe = movementInput.getStrafe();
         if (forward == 0.0F && strafe == 0.0F) {
            directionIndex = 0;
         } else {
            float yaw = MathHelper.wrapDegrees(amount - IMinecraft.mc.player.getYaw());
            int index = directionToQuadrant(yaw);
            switch (index) {
               case -4:
               case 4:
                  movementInput.setForward(-1.0F);
                  movementInput.setStrafe(0.0F);
                  break;
               case -3:
                  movementInput.setForward(-1.0F);
                  movementInput.setStrafe(1.0F);
                  break;
               case -2:
                  movementInput.setForward(0.0F);
                  movementInput.setStrafe(1.0F);
                  break;
               case -1:
                  movementInput.setForward(1.0F);
                  movementInput.setStrafe(1.0F);
                  break;
               case 0:
                  movementInput.setForward(1.0F);
                  movementInput.setStrafe(0.0F);
                  break;
               case 1:
                  movementInput.setForward(1.0F);
                  movementInput.setStrafe(-1.0F);
                  break;
               case 2:
                  movementInput.setForward(0.0F);
                  movementInput.setStrafe(-1.0F);
                  break;
               case 3:
                  movementInput.setForward(-1.0F);
                  movementInput.setStrafe(-1.0F);
                  break;
               default:
                  movementInput.setForward(1.0F);
                  movementInput.setStrafe(0.0F);
            }
         }
      }
   }

   public static void correctMovementInput(EventMovementInput movementInput) {
      if (IMinecraft.mc.player != null) {
         if (movementInput.getForward() != 0.0F || movementInput.getStrafe() != 0.0F) {
            float gliding = IMinecraft.mc.player.isGliding() ? IMinecraft.mc.player.getYaw() : fun.shpak.manager.rotation.FreeLookController.getYaw();
            float angleDegrees = (float)Math.toDegrees(getSpeed(gliding, movementInput.getForward(), movementInput.getStrafe()));
            fixMovement(movementInput, angleDegrees);
         }
      }
   }

   public static void resetDirectionRotation() {
      directionIndex = 0;
   }
}
