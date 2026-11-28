package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.TrajectoriesModule.EntityHitResultHolder;
import fun.shpak.module.render.TrajectoriesModule.TrajectoryPath;
import fun.shpak.module.render.TrajectoriesModule.ProjectileSpec;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ArmorEvaluationUtil;
import fun.shpak.util.render.TextRenderHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Matrix4f;

public class TrajectoriesModule extends Module {
   public static final TrajectoriesModule trajectoriesModule = new TrajectoriesModule();

   public final SliderSetting lineWidthSetting = new SliderSetting("Ширина линии", 2.2F, 0.5F, 5.0F, 0.1F);
   public final Set<Integer> trackedProjectileIds = new HashSet<>();

   public TrajectoriesModule() {
      super("Trajectories", "Показывает траекторию предмета в руке", Category.RENDER);
      this.addSettings(this.lineWidthSetting);
   }

   public boolean isTrackingProjectile(Entity entity) {
      return this.isEnabled() && entity != null && this.trackedProjectileIds.contains(entity.getId());
   }

   @Override
   public void onDisable() {
      this.trackedProjectileIds.clear();
      super.onDisable();
   }

   @EventHandler(priority = 200)
   public void onRender3D(EventRender3D event) {
      this.trackedProjectileIds.clear();
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         ItemStack itemStack = this.getHeldProjectile();
         if (!itemStack.isEmpty()) {
            fun.shpak.module.render.TrajectoriesModule.ProjectileSpec projectileSpec = this.getProjectileProperties(itemStack);
            if (projectileSpec != null) {
               float tickDelta = event.getTickDelta();
               Vec3d lerpedPos = IMinecraft.mc.player.getLerpedPos(tickDelta).add(0.0, IMinecraft.mc.player.getStandingEyeHeight() - 0.1, 0.0);
               float pitch = IMinecraft.mc.player.getPitch(tickDelta);
               float yaw = IMinecraft.mc.player.getYaw(tickDelta);
               ArrayList<fun.shpak.module.render.TrajectoriesModule.TrajectoryPath> entries = new ArrayList<>();

               for (float amount : this.getMultishotYawOffsets(itemStack)) {
                  fun.shpak.module.render.TrajectoriesModule.TrajectoryPath trajectoryPath = this.simulateTrajectory(IMinecraft.mc.player, projectileSpec, lerpedPos, this.calculateInitialVelocity(IMinecraft.mc.player, projectileSpec, pitch, yaw + amount));
                  if (trajectoryPath.points().length >= 2) {
                     entries.add(trajectoryPath);
                     if (trajectoryPath.entityHit() != null && trajectoryPath.entityHit().isAlive()) {
                        this.trackedProjectileIds.add(trajectoryPath.entityHit().getId());
                     }
                  }
               }

               if (!entries.isEmpty()) {
                  Camera camera = event.getCamera();
                  Vec3d pos = camera.getPos();
                  MatrixStack matrices = event.getMatrices();
                  int rainbowColor = TextRenderHelper.getRainbowColor();
                  RenderSystem.enableBlend();
                  RenderSystem.defaultBlendFunc();
                  RenderSystem.disableCull();
                  RenderSystem.enableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
                  RenderSystem.lineWidth(this.lineWidthSetting.getNumberValue().floatValue());
                  matrices.push();
                  matrices.translate(-pos.x, -pos.y, -pos.z);
                  Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
                  int index = EntityESPModule.INSTANCE != null && EntityESPModule.INSTANCE.isEspEnabled() ? 1 : 0;

                  for (fun.shpak.module.render.TrajectoriesModule.TrajectoryPath firstTrajectoryPath : entries) {
                     this.renderTrajectoryPath(positionMatrix, this.drawTrajectorySegments(firstTrajectoryPath.points()), TextRenderHelper.blendColors(rainbowColor, 190));
                     if (firstTrajectoryPath.entityHit() != null && firstTrajectoryPath.entityHit().isAlive()) {
                        if (index == 0) {
                           this.renderTargetBox(positionMatrix, firstTrajectoryPath.entityHit(), TextRenderHelper.blendQuadColors(255, 70, 70, 210));
                        }
                     } else if (firstTrajectoryPath.blockHit() != null) {
                        this.drawHitFace(positionMatrix, firstTrajectoryPath.blockHit().getPos(), firstTrajectoryPath.blockHit().getSide(), TextRenderHelper.blendColors(rainbowColor, 230));
                     }
                  }

                  matrices.pop();
                  RenderSystem.depthMask(true);
                  RenderSystem.enableCull();
                  RenderSystem.disableBlend();
                  RenderSystem.defaultBlendFunc();
               }
            }
         }
      }
   }

   public ItemStack getHeldProjectile() {
      ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
      if (!mainHandStack.isEmpty() && this.getProjectileProperties(mainHandStack) != null) {
         return mainHandStack;
      }

      ItemStack offHandStack = IMinecraft.mc.player.getOffHandStack();
      return !offHandStack.isEmpty() && this.getProjectileProperties(offHandStack) != null ? offHandStack : ItemStack.EMPTY;
   }

   public fun.shpak.module.render.TrajectoriesModule.ProjectileSpec getProjectileProperties(ItemStack itemStack) {
      Item item = itemStack.getItem();
      if (item == Items.ENDER_PEARL || item == Items.SNOWBALL || item == Items.EGG) {
         return fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.thrown(1.5F, 0.0F, 0.03);
      }

      if (item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
         return fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.thrown(0.5F, -20.0F, 0.05);
      }

      if (item == Items.EXPERIENCE_BOTTLE) {
         return fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.thrown(0.7F, -20.0F, 0.07);
      }

      if (item instanceof BowItem) {
         float amount = 1.0F;
         if (IMinecraft.mc.player.isUsingItem() && IMinecraft.mc.player.getActiveItem() == itemStack) {
            amount = BowItem.getPullProgress(IMinecraft.mc.player.getItemUseTime());
         }

         return amount < 0.1F ? null : fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.arrow(amount * 3.0F, 0.6F, true);
      } else if (item instanceof CrossbowItem) {
         return CrossbowItem.isCharged(itemStack) ? fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.arrow(3.15F, 0.6F, false) : null;
      } else {
         return item instanceof TridentItem ? fun.shpak.module.render.TrajectoriesModule.ProjectileSpec.arrow(2.5F, 0.99F, true) : null;
      }
   }

   public float[] getMultishotYawOffsets(ItemStack itemStack) {
      return itemStack.getItem() instanceof CrossbowItem && ArmorEvaluationUtil.getEnchantmentLevel(itemStack, Enchantments.MULTISHOT) > 0
         ? new float[]{-10.0F, 0.0F, 10.0F}
         : new float[]{0.0F};
   }

   public Vec3d calculateInitialVelocity(PlayerEntity player, fun.shpak.module.render.TrajectoriesModule.ProjectileSpec projectileSpec, float amount, float inputAmount) {
      float computedAmount = amount * (float) (Math.PI / 180.0);
      float firstAmount = inputAmount * (float) (Math.PI / 180.0);
      float x = -MathHelper.sin(firstAmount) * MathHelper.cos(computedAmount);
      float y = -MathHelper.sin((amount + projectileSpec.roll()) * (float) (Math.PI / 180.0));
      float z = MathHelper.cos(firstAmount) * MathHelper.cos(computedAmount);
      Vec3d result = new Vec3d(x, y, z).normalize().multiply(projectileSpec.speed());
      if (!projectileSpec.inheritsMotion()) {
         return result;
      }

      Vec3d velocity = player.getVelocity();
      return result.add(velocity.x, player.isOnGround() ? 0.0 : velocity.y, velocity.z);
   }

   public fun.shpak.module.render.TrajectoriesModule.TrajectoryPath simulateTrajectory(PlayerEntity player, fun.shpak.module.render.TrajectoriesModule.ProjectileSpec projectileSpec, Vec3d position, Vec3d inputPosition) {
      ArrayList<Vec3d> entries = new ArrayList<>();
      entries.add(position);
      Vec3d minX = position;
      Vec3d computedPosition = inputPosition;

      for (int index = 0; index < 300; index++) {
         if (!projectileSpec.arrowPhysics()) {
            computedPosition = computedPosition.subtract(0.0, projectileSpec.gravity(), 0.0);
            computedPosition = computedPosition.multiply(this.isInWater(minX) ? projectileSpec.waterDrag() : 0.99);
         }

         Vec3d firstPosition = minX.add(computedPosition);
         BlockHitResult blockHit = IMinecraft.mc.world.raycast(new RaycastContext(minX, firstPosition, ShapeType.COLLIDER, FluidHandling.NONE, player));
         Vec3d minY = blockHit.getType() == Type.BLOCK ? blockHit.getPos() : firstPosition;
         fun.shpak.module.render.TrajectoriesModule.EntityHitResultHolder entityHitResultHolder = this.findEntityCollision(minX, minY, computedPosition, player);
         if (entityHitResultHolder != null) {
            entries.add(entityHitResultHolder.hitPos());
            return new fun.shpak.module.render.TrajectoriesModule.TrajectoryPath(entries.toArray(Vec3d[]::new), null, entityHitResultHolder.entity());
         }

         if (blockHit.getType() == Type.BLOCK) {
            entries.add(blockHit.getPos());
            return new fun.shpak.module.render.TrajectoriesModule.TrajectoryPath(entries.toArray(Vec3d[]::new), blockHit, null);
         }

         minX = firstPosition;
         entries.add(minX);
         if (projectileSpec.arrowPhysics()) {
            computedPosition = computedPosition.multiply(this.isInWater(minX) ? projectileSpec.waterDrag() : 0.99);
            computedPosition = computedPosition.subtract(0.0, projectileSpec.gravity(), 0.0);
         }

         if (minX.y <= IMinecraft.mc.world.getBottomY()) {
            break;
         }
      }

      return new fun.shpak.module.render.TrajectoriesModule.TrajectoryPath(entries.toArray(Vec3d[]::new), null, null);
   }

   public boolean isInWater(Vec3d vec3d) {
      return IMinecraft.mc.world.getFluidState(BlockPos.ofFloored(vec3d)).isIn(FluidTags.WATER);
   }

   public fun.shpak.module.render.TrajectoriesModule.EntityHitResultHolder findEntityCollision(Vec3d minX, Vec3d minY, Vec3d position, Entity entity) {
      Box boundingBox = new Box(minX, minY).stretch(position).expand(1.0);
      Entity computedEntity = null;
      Vec3d hitPos = null;
      double amount = Double.MAX_VALUE;

      for (Entity firstEntity : IMinecraft.mc.world.getOtherEntities(entity, boundingBox, inputEntity -> inputEntity != null && inputEntity.isAlive() && inputEntity.canHit())) {
         Optional computedBoundingBox = firstEntity.getBoundingBox().expand(0.3).raycast(minX, minY);
         if (!computedBoundingBox.isEmpty()) {
            double computedAmount = minX.squaredDistanceTo((Vec3d)computedBoundingBox.get());
            if (computedAmount < amount) {
               amount = computedAmount;
               computedEntity = firstEntity;
               hitPos = (Vec3d)computedBoundingBox.get();
            }
         }
      }

      return computedEntity == null ? null : new fun.shpak.module.render.TrajectoriesModule.EntityHitResultHolder(computedEntity, hitPos);
   }

   public Vec3d[] drawTrajectorySegments(Vec3d[] positionArray) {
      Vec3d position = positionArray[0];

      for (int index = 1; index < positionArray.length; index++) {
         if (!(positionArray[index].distanceTo(position) < 2.0)) {
            Vec3d computedPosition = positionArray[index - 1];
            double amount = computedPosition.distanceTo(position);
            double computedAmount = positionArray[index].distanceTo(position);
            double firstAmount = computedAmount - amount > 1.0E-6 ? (2.0 - amount) / (computedAmount - amount) : 0.0;
            Vec3d[] result = new Vec3d[positionArray.length - index + 1];
            result[0] = computedPosition.lerp(positionArray[index], Math.max(0.0, firstAmount));
            System.arraycopy(positionArray, index, result, 1, positionArray.length - index);
            return result;
         }
      }

      return new Vec3d[0];
   }

   public void renderTrajectoryPath(Matrix4f projectionMatrix, Vec3d[] positionArray, int index) {
      if (positionArray.length >= 2) {
         int computedIndex = index >> 16 & 0xFF;
         int firstIndex = index >> 8 & 0xFF;
         int secondIndex = index & 0xFF;
         int alpha = index >> 24 & 0xFF;
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

         for (int thirdIndex = 0; thirdIndex < positionArray.length - 1; thirdIndex++) {
            Vec3d position = positionArray[thirdIndex];
            Vec3d computedPosition = positionArray[thirdIndex + 1];
            instance.vertex(projectionMatrix, (float)position.x, (float)position.y, (float)position.z).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(projectionMatrix, (float)computedPosition.x, (float)computedPosition.y, (float)computedPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
         }

         BufferRenderer.drawWithGlobalProgram(instance.end());
      }
   }

   public void drawHitFace(Matrix4f projectionMatrix, Vec3d position, Direction direction, int index) {
      Vec3d vector = Vec3d.of(direction.getVector()).normalize();
      Vec3d computedPosition = direction != Direction.UP && direction != Direction.DOWN ? vector.crossProduct(new Vec3d(0.0, 1.0, 0.0)).normalize() : new Vec3d(1.0, 0.0, 0.0);
      Vec3d firstPosition = vector.crossProduct(computedPosition).normalize();
      Vec3d secondPosition = position.add(vector.multiply(0.004));
      double amount = 0.35;
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      int alpha = index >> 24 & 0xFF;
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      byte byteValue = 48;
      Vec3d thirdPosition = null;

      for (int thirdIndex = 0; thirdIndex <= byteValue; thirdIndex++) {
         double computedAmount = (Math.PI * 2) * thirdIndex / byteValue;
         Vec3d fourthPosition = secondPosition.add(computedPosition.multiply(Math.cos(computedAmount) * amount)).add(firstPosition.multiply(Math.sin(computedAmount) * amount));
         if (thirdPosition != null) {
            instance.vertex(projectionMatrix, (float)thirdPosition.x, (float)thirdPosition.y, (float)thirdPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
            instance.vertex(projectionMatrix, (float)fourthPosition.x, (float)fourthPosition.y, (float)fourthPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
         }

         thirdPosition = fourthPosition;
      }

      Vec3d fifthPosition = secondPosition.add(computedPosition.multiply(-amount));
      Vec3d sixthPosition = secondPosition.add(computedPosition.multiply(amount));
      Vec3d seventhPosition = secondPosition.add(firstPosition.multiply(-amount));
      Vec3d eighthPosition = secondPosition.add(firstPosition.multiply(amount));
      instance.vertex(projectionMatrix, (float)fifthPosition.x, (float)fifthPosition.y, (float)fifthPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
      instance.vertex(projectionMatrix, (float)sixthPosition.x, (float)sixthPosition.y, (float)sixthPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
      instance.vertex(projectionMatrix, (float)seventhPosition.x, (float)seventhPosition.y, (float)seventhPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
      instance.vertex(projectionMatrix, (float)eighthPosition.x, (float)eighthPosition.y, (float)eighthPosition.z).color(computedIndex, firstIndex, secondIndex, alpha);
      BufferRenderer.drawWithGlobalProgram(instance.end());
   }

   public void renderTargetBox(Matrix4f matrix4f, Entity entity, int count) {
      Box box3 = entity.getBoundingBox();
      int red = count >> 16 & 0xFF;
      int green = count >> 8 & 0xFF;
      int blue = count & 0xFF;
      int alpha = count >> 24 & 0xFF;
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      this.drawFilledBox(bufferBuilder, matrix4f, box3, red, green, blue, alpha);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public void drawFilledBox(BufferBuilder bufferBuilder, Matrix4f matrix4f, Box box3, int red, int green, int blue, int alpha) {
      float minX = (float)box3.minX;
      float minY = (float)box3.minY;
      float minZ = (float)box3.minZ;
      float maxX = (float)box3.maxX;
      float maxY = (float)box3.maxY;
      float maxZ = (float)box3.maxZ;
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, minY, minZ, maxX, minY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, minY, minZ, maxX, minY, maxZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, minY, maxZ, minX, minY, maxZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, minY, maxZ, minX, minY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, maxY, minZ, maxX, maxY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, maxY, minZ, maxX, maxY, maxZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, maxY, maxZ, minX, maxY, maxZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, maxY, maxZ, minX, maxY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, minY, minZ, minX, maxY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, minY, minZ, maxX, maxY, minZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, maxX, minY, maxZ, maxX, maxY, maxZ, red, green, blue, alpha);
      this.renderTrajectoryLine(bufferBuilder, matrix4f, minX, minY, maxZ, minX, maxY, maxZ, red, green, blue, alpha);
   }

   public void renderTrajectoryLine(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, float x1, float y1, float z1, float x2, float y2, float z2, int red, int green, int blue, int alpha
   ) {
      bufferBuilder.vertex(matrix4f, x1, y1, z1).color(red, green, blue, alpha);
      bufferBuilder.vertex(matrix4f, x2, y2, z2).color(red, green, blue, alpha);
   }

public record EntityHitResultHolder(Entity entity, Vec3d hitPos) {
}

public record TrajectoryPath(Vec3d[] points, BlockHitResult blockHit, Entity entityHit) {
}

public record ProjectileSpec(float speed, float roll, double gravity, double waterDrag, boolean arrowPhysics, boolean inheritsMotion) {

   public static ProjectileSpec thrown(float amount, float inputRoll, double inputGravity) {
      return new ProjectileSpec(amount, inputRoll, inputGravity, 0.8, false, true);
   }

   public static ProjectileSpec arrow(float amount, float inputWaterDrag, boolean inputInheritsMotion) {
      return new ProjectileSpec(amount, 0.0F, 0.05, inputWaterDrag, true, inputInheritsMotion);
   }
}
}
