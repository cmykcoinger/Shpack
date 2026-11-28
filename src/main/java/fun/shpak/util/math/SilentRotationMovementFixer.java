package fun.shpak.util.math;

import java.util.Objects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class SilentRotationMovementFixer {
   public static final MinecraftClient client = MinecraftClient.getInstance();

   public static void applySilentYaw(double amount) {
      if (client.player != null) {
         double computedAmount = client.player.input.movementForward;
         double firstAmount = client.player.input.movementSideways;
         float yaw = client.player.getYaw();
         if (computedAmount == 0.0 && firstAmount == 0.0) {
            client.player.setVelocity(0.0, client.player.getVelocity().y, 0.0);
         } else {
            if (computedAmount != 0.0) {
               if (firstAmount > 0.0) {
                  yaw += computedAmount > 0.0 ? -45 : 45;
               } else if (firstAmount < 0.0) {
                  yaw += computedAmount > 0.0 ? 45 : -45;
               }

               firstAmount = 0.0;
               if (computedAmount > 0.0) {
                  computedAmount = 1.0;
               } else if (computedAmount < 0.0) {
                  computedAmount = -1.0;
               }
            }

            double angleRadians = computedAmount * amount * MathHelper.cos((float)Math.toRadians(yaw + 90.0F)) + firstAmount * amount * MathHelper.sin((float)Math.toRadians(yaw + 90.0F));
            double computedAngleRadians = computedAmount * amount * MathHelper.sin((float)Math.toRadians(yaw + 90.0F)) - firstAmount * amount * MathHelper.cos((float)Math.toRadians(yaw + 90.0F));
            client.player.setVelocity(angleRadians, client.player.getVelocity().y, computedAngleRadians);
         }
      }
   }

   public static double getHorizontalSpeed() {
      if (client.player == null) {
         return 0.0;
      }

      Vec3d vec3d = client.player.getVelocity();
      return Math.sqrt(vec3d.x * vec3d.x + vec3d.z * vec3d.z);
   }

   public static void setMotionFactor(double amount) {
      double[] direction = DirectionRotationUtil.calculateDirection(amount);
      Objects.requireNonNull(client.player).setVelocity(direction[0], client.player.getVelocity().getY(), direction[1]);
   }

   public static void setMovementDeltas(double amount, double delta) {
      double[] direction = DirectionRotationUtil.calculateDirection(amount);
      Objects.requireNonNull(client.player).setVelocity(direction[0], delta, direction[1]);
   }

   public static void resetMovementFixer() {
      applyFriction(getHorizontalSpeed());
   }

   public static void applyFriction(double amount) {
      if (client.player != null) {
         float yaw = client.player.getYaw();
         double computedAmount = client.player.input.movementForward;
         double firstAmount = client.player.input.movementSideways;
         if (computedAmount == 0.0 && firstAmount == 0.0) {
            client.player.setVelocity(0.0, client.player.getVelocity().y, 0.0);
         } else {
            if (computedAmount != 0.0) {
               if (firstAmount > 0.0) {
                  yaw += computedAmount > 0.0 ? -45.0F : 45.0F;
               } else if (firstAmount < 0.0) {
                  yaw += computedAmount > 0.0 ? 45.0F : -45.0F;
               }

               firstAmount = 0.0;
               computedAmount = computedAmount > 0.0 ? 1.0 : -1.0;
            }

            double angleRadians = Math.toRadians(yaw + 90.0F);
            double secondAmount = computedAmount * amount * Math.cos(angleRadians) + firstAmount * amount * Math.sin(angleRadians);
            double thirdAmount = computedAmount * amount * Math.sin(angleRadians) - firstAmount * amount * Math.cos(angleRadians);
            client.player.setVelocity(secondAmount, client.player.getVelocity().y, thirdAmount);
         }
      }
   }

   public static boolean isMoving() {
      return client.player == null ? false : client.player.input.movementForward != 0.0F || client.player.input.movementSideways != 0.0F;
   }
}
