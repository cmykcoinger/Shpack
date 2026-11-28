package fun.shpak.util.math;

import fun.shpak.util.IMinecraft;
import java.util.Optional;
import lombok.Generated;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class EntityRaycastUtil implements IMinecraft {
   public static final double[] BOX_SAMPLE_FRACTIONS = new double[]{0.0, 0.125, 0.25, 0.375, 0.5, 0.625, 0.75, 0.875, 1.0};

   public static boolean isEntityVisible(Vec3d vec3d, LivingEntity target, double amount) {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         Box boundingBox = target.getBoundingBox();
         int index = BOX_SAMPLE_FRACTIONS.length - 1;
         double computedAmount = amount * amount;

         for (int computedIndex = 0; computedIndex <= index; computedIndex++) {
            for (int firstIndex = 0; firstIndex <= index; firstIndex++) {
               for (int secondIndex = 0; secondIndex <= index; secondIndex++) {
                  if (computedIndex <= 0 || computedIndex >= index || firstIndex <= 0 || firstIndex >= index || secondIndex <= 0 || secondIndex >= index) {
                     Vec3d position = new Vec3d(
                        MathHelper.lerp(BOX_SAMPLE_FRACTIONS[computedIndex], boundingBox.minX, boundingBox.maxX),
                        MathHelper.lerp(BOX_SAMPLE_FRACTIONS[firstIndex], boundingBox.minY, boundingBox.maxY),
                        MathHelper.lerp(BOX_SAMPLE_FRACTIONS[secondIndex], boundingBox.minZ, boundingBox.maxZ)
                     );
                     double firstAmount = vec3d.squaredDistanceTo(position);
                     if (!(firstAmount > computedAmount)) {
                        Vec3d computedPosition = position.add(vec3d.subtract(position).multiply(0.05 / Math.sqrt(firstAmount)));
                        if (getDistance(vec3d, computedPosition).getType() == Type.MISS) {
                           return true;
                        }
                     }
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean canRaycastEntity(Vec3d vec3d, float amount, float inputAmount, double firstAmount, Entity entity, boolean enabled) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && entity != null) {
         Vec3d position = vec3d.add(Vec3d.fromPolar(inputAmount, amount).multiply(firstAmount));
         Box boundingBox = entity.getBoundingBox();
         Optional optionalResult = boundingBox.contains(vec3d) ? Optional.of(vec3d) : boundingBox.raycast(vec3d, position);
         return optionalResult.isEmpty() ? false : enabled || getDistance(vec3d, (Vec3d)optionalResult.get()).getType() == Type.MISS;
      } else {
         return false;
      }
   }

   public static HitResult getDistance(Vec3d vec3d, Vec3d position) {
      return IMinecraft.mc.world.raycast(new RaycastContext(vec3d, position, ShapeType.OUTLINE, FluidHandling.NONE, IMinecraft.mc.player));
   }

   @Generated
   public EntityRaycastUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
