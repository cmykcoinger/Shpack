package fun.shpak.util.math;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.MouseSensitivityQuantizer;
import lombok.Generated;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.jetbrains.annotations.NotNull;

public final class RaycastUtil implements IMinecraft {

   public static HitResult raycastOutline(double amount, float inputAmount, float firstAmount) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         Vec3d cameraPosVec = IMinecraft.mc.player.getCameraPosVec(1.0F);
         Vec3d position = rotationToDirection(firstAmount, inputAmount);
         Vec3d computedPosition = cameraPosVec.add(position.x * amount, position.y * amount, position.z * amount);
         return IMinecraft.mc.world.raycast(new RaycastContext(cameraPosVec, computedPosition, ShapeType.OUTLINE, FluidHandling.NONE, IMinecraft.mc.player));
      } else {
         return null;
      }
   }

   public static Vec3d getHitResultVec(Entity entity) {
      Vec3d eyePos = IMinecraft.mc.player.getEyePos();
      Box boundingBox = entity.getBoundingBox();
      double amount = 0.1;
      Vec3d hitResultVec = null;
      double computedAmount = Double.MAX_VALUE;

      for (double x = boundingBox.minX; x <= boundingBox.maxX; x += amount) {
         for (double y = boundingBox.minY; y <= boundingBox.maxY; y += amount) {
            for (double z = boundingBox.minZ; z <= boundingBox.maxZ; z += amount) {
               Vec3d position = new Vec3d(x, y, z);
               double firstAmount = eyePos.distanceTo(position);
               if (firstAmount < computedAmount) {
                  computedAmount = firstAmount;
                  hitResultVec = position;
               }
            }
         }
      }

      return hitResultVec;
   }

   public static Rotation calculateRaycastRotation(Vec3d vec3d) {
      return new Rotation(
         (float)MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(vec3d.z, vec3d.x)) - 90.0),
         (float)MathHelper.wrapDegrees(Math.toDegrees(-Math.atan2(vec3d.y, Math.hypot(vec3d.x, vec3d.z))))
      );
   }

   @NotNull
   public static Vec3d rotationToDirection(float amount, float inputAmount) {
      return new Vec3d(
         MathHelper.sin(-inputAmount * (float) (Math.PI / 180.0)) * MathHelper.cos(amount * (float) (Math.PI / 180.0)),
         -MathHelper.sin(amount * (float) (Math.PI / 180.0)),
         MathHelper.cos(-inputAmount * (float) (Math.PI / 180.0)) * MathHelper.cos(amount * (float) (Math.PI / 180.0))
      );
   }

   public static Vec2f getRotationToEntityPosition(Entity entity) {
      return getRotationToPosition(entity.getX(), entity.getY(), entity.getZ());
   }

   public static Vec2f getRotationToVector(Vec3d position) {
      return getRotationToPosition(position.x, position.y, position.z);
   }

   public static Vec2f getRotationToPosition(double amount, double inputAmount, double firstAmount) {
      if (IMinecraft.mc.player == null) {
         return Vec2f.ZERO;
      }

      double x = amount - IMinecraft.mc.player.getX();
      double eyeY = inputAmount - IMinecraft.mc.player.getEyeY();
      double z = firstAmount - IMinecraft.mc.player.getZ();
      double computedAmount = MathHelper.sqrt((float)(x * x + z * z));
      float computedX = (float)(MathHelper.atan2(z, x) * (180.0 / Math.PI) - 90.0);
      float y = (float)(-MathHelper.atan2(eyeY, computedAmount) * (180.0 / Math.PI));
      return new Vec2f(computedX, y);
   }

   public static float[] getRotationForDirection(Direction direction) {
      if (IMinecraft.mc.player == null) {
         return new float[]{0.0F, 0.0F};
      }

      return switch (direction) {
         case DOWN -> new float[]{IMinecraft.mc.player.getYaw(), 90.0F};
         case UP -> new float[]{IMinecraft.mc.player.getYaw(), -90.0F};
         case NORTH -> new float[]{180.0F, IMinecraft.mc.player.getPitch()};
         case SOUTH -> new float[]{0.0F, IMinecraft.mc.player.getPitch()};
         case WEST -> new float[]{90.0F, IMinecraft.mc.player.getPitch()};
         case EAST -> new float[]{-90.0F, IMinecraft.mc.player.getPitch()};
         default -> throw new MatchException(null, null);
      };
   }

   public static float[] quantizeRotation(float[] floatValues) {
      floatValues[0] -= floatValues[0] % fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep();
      floatValues[1] -= floatValues[1] % fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep();
      return new float[]{floatValues[0], floatValues[1]};
   }

   public static float calculateSensitivityPitch(float pitch) {
      return calculateSensitivityYaw(pitch) * fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep();
   }

   public static float calculateRaycastAngle(float fromAngle, float speed, float dist) {
      float amount = MathHelper.wrapDegrees(speed - fromAngle);
      if (Math.abs(amount) < 0.5F) {
         return speed;
      }

      float computedAmount = calculateAimAngle(fromAngle, MathHelper.wrapDegrees(fromAngle + amount * MathHelper.clamp(dist, 0.0F, 1.0F)));
      return Math.abs(MathHelper.wrapDegrees(speed - computedAmount)) < 0.5F ? speed : computedAmount;
   }

   public static float calculateAimAngle(float fromAngle, float toAngle) {
      float step = fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep();
      return step <= 0.0F ? toAngle : fromAngle + (float)Math.ceil((toAngle - fromAngle) / step) * step;
   }

   public static float calculateSensitivityYaw(float angle) {
      return Math.round(angle / fun.shpak.util.math.MouseSensitivityQuantizer.getRotationStep());
   }

   @Generated
   public RaycastUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
