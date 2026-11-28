package fun.shpak.util.math;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.ThreadLocalRandomUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class RandomVectorMath implements IMinecraft {
   public static ThreadLocalRandomUtil RANDOM_UTIL = new ThreadLocalRandomUtil();

   public static float randomBetween(float inputT, float speed) {
      return lerpNumber(speed, inputT, new SecureRandom().nextFloat());
   }

   public static double clampDouble(double inputAmount, double delta, double amount) {
      return Math.max(inputAmount, Math.min(delta, amount));
   }

   public static <T extends Number> T lerpNumber(T object, T inputT, double amount) {
      double computedAmount = object.doubleValue();
      double firstAmount = inputT.doubleValue();
      double secondAmount = computedAmount + amount * (firstAmount - computedAmount);

      return (T)(switch (object) {
         case Integer integer -> (Number)Integer.valueOf((int)Math.round(secondAmount));
         case Double doubleValue -> (Number)Double.valueOf(secondAmount);
         case Float floatValue -> (Number)Float.valueOf((float)secondAmount);
         case Long longValue -> (Number)Long.valueOf(Math.round(secondAmount));
         case Short shortValue -> (Number)Short.valueOf((short)Math.round(secondAmount));
         case Byte byteValue -> (Number)Byte.valueOf((byte)Math.round(secondAmount));
         default -> throw new IllegalArgumentException("Unsupported type: " + object.getClass().getSimpleName());
      });
   }

   public static float lerp(float amount, float speed, float dist) {
      return amount + (speed - amount) * dist;
   }

   public static Vec3d getInterpolatedEntityPos(Entity entity, float progress) {
      double x = MathHelper.lerp(progress, entity.prevX, entity.getX());
      double delta = MathHelper.lerp(progress, entity.prevY, entity.getY());
      double z = MathHelper.lerp(progress, entity.prevZ, entity.getZ());
      return new Vec3d(x, delta, z);
   }

   public static double hypotSquared(double inputAmount, double delta) {
      double amount = Math.round(inputAmount / delta) * delta;
      BigDecimal bigDecimal = new BigDecimal(amount);
      bigDecimal = bigDecimal.setScale(2, RoundingMode.HALF_UP);
      return bigDecimal.doubleValue();
   }

   public static float atan2Deg(double amount, double inputAmount) {
      return amount > inputAmount ? (float)(RANDOM_UTIL.nextFloat() * (amount - inputAmount) + inputAmount) : (float)(RANDOM_UTIL.nextFloat() * (inputAmount - amount) + amount);
   }

   public static double hypot2D(double amount, double delta) {
      return ThreadLocalRandom.current().nextDouble() * (delta - amount) + amount;
   }

   public static float randomAngle() {
      if (IMinecraft.mc.player == null) {
         return 0.0F;
      }

      double x = IMinecraft.mc.player.getX() - IMinecraft.mc.player.prevX;
      double delta = IMinecraft.mc.player.getY() - IMinecraft.mc.player.prevY;
      double z = IMinecraft.mc.player.getZ() - IMinecraft.mc.player.prevZ;
      double amount = Math.sqrt(x * x + delta * delta + z * z);
      float computedAmount = 1.0F;
      float speed = (float)(amount * computedAmount * 20.0);
      return Math.round(speed * 10.0F) / 10.0F;
   }

   public static float stepAngleTowards(float amount, float inputAmount, float firstAmount) {
      return amount <= inputAmount ? inputAmount : Math.min(amount, firstAmount);
   }

   public static float wrapDegreesFloat(double amount, double delta) {
      return (float)(amount + (delta - amount) * Math.random());
   }

   public static float normalizeDegrees(float amount) {
      return Math.round(amount * 10.0F) / 10.0F;
   }

   public static Vec3d interpolateVector(Vec3d vec3d, Vec3d position, float amount) {
      return new Vec3d(
         reverseLerp(vec3d.getX(), position.getX(), amount), reverseLerp(vec3d.getY(), position.getY(), amount), reverseLerp(vec3d.getZ(), position.getZ(), amount)
      );
   }

   public static float clampFloat(float amount, float speed, float dist) {
      return amount + (speed - amount) * stepAngleTowards(dist, 0.0F, 1.0F);
   }

   public static double calculateHorizontalDistanceToEntity(Entity entity) {
      double amount = 1.5;
      if (entity == null) {
         return 1.5;
      }

      double computedAmount = randomAngle();
      double firstAmount = 0.00342;
      double secondAmount = computedAmount * 0.00342;
      return 1.5 + secondAmount;
   }

   public static float lerpAngle(float amount, float inputAmount) {
      SecureRandom secureRandom = new SecureRandom();
      double computedAmount = secureRandom.nextDouble();
      double firstAmount = secureRandom.nextDouble();
      double secondAmount = secureRandom.nextGaussian() * 0.02F;
      double thirdAmount = Math.pow(computedAmount, 1.0 + secureRandom.nextDouble() * 0.7);
      double fourthAmount = (firstAmount * 0.8 + 0.1) * (Math.log1p(computedAmount * 3.0) * 0.5 + 0.5);
      return (float)(amount + (inputAmount - amount) * thirdAmount * fourthAmount + secondAmount);
   }

   public static double calculateDistanceToEntity(Entity entity) {
      double x = entity.getX() - entity.prevX;
      double delta = entity.getY() - entity.prevY;
      double z = entity.getZ() - entity.prevZ;
      double amount = Math.sqrt(x * x + delta * delta + z * z);
      return amount * 20.0;
   }

   public static double calculateAngleOffset(float baseAngle, double forward, double strafe) {
      if (forward < 0.0) {
         baseAngle += 180.0F;
      }

      float factor = 1.0F;
      if (forward < 0.0) {
         factor = -0.5F;
      } else if (forward > 0.0) {
         factor = 0.5F;
      }

      if (strafe > 0.0) {
         baseAngle -= 90.0F * factor;
      }

      if (strafe < 0.0) {
         baseAngle += 90.0F * factor;
      }

      return Math.toRadians(baseAngle);
   }

   public static boolean containsPoint(double thirdAmount, double delta, double amount, double inputAmount, double firstAmount, double secondAmount) {
      return firstAmount >= thirdAmount && secondAmount >= delta && firstAmount < thirdAmount + amount && secondAmount < delta + inputAmount;
   }

   public static double reverseLerp(double inputAmount, double delta, double amount) {
      return delta + (inputAmount - delta) * amount;
   }
}
