package fun.shpak.module.movement;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPosition;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.PacketQueueManager;
import net.minecraft.block.BlockState;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

public class AirStuckModule extends Module {
   public static final AirStuckModule INSTANCE = new AirStuckModule();
   public final BooleanSetting waitForMaceSetting = new BooleanSetting("Ждать с булавой", true);
   public Vec3d stuckPos = Vec3d.ZERO;
   public float stuckYaw = Float.NaN;
   public float stuckPitch = Float.NaN;
   public boolean stuckActive;

   public AirStuckModule() {
      super("AirStuck", "Зависает в воздухе", Category.MOVEMENT);
      this.addSettings(this.waitForMaceSetting);
   }

   @Override
   public void onDisable() {
      this.stuckActive = false;
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.stuckActive = false;
      super.onEnable();
   }

   public boolean isInAir() {
      return this.isEnabled() && this.stuckActive;
   }

   @EventHandler
   public void onPosition(EventPosition event) {
      if (IMinecraft.mc.player != null) {
         if (!this.stuckActive) {
            double amount = IMinecraft.mc.player.getVelocity().y;
            double computedAmount = event.getPos().y;
            int index = (amount < -0.05 || computedAmount < -0.05) && !IMinecraft.mc.player.isOnGround() ? 1 : 0;
            if (index != 0 && this.waitForMaceSetting.get() && this.holdingMace()) {
               Double groundY = this.findGroundY();
               if (groundY != null) {
                  double y = groundY + 0.07;
                  double firstAmount = IMinecraft.mc.player.getBoundingBox().minY;
                  double secondAmount = firstAmount + Math.min(amount, computedAmount);
                  if (firstAmount <= y && firstAmount > groundY + 0.05) {
                     this.setStuckPos(IMinecraft.mc.player.getPos());
                  } else if (secondAmount <= y && firstAmount > y) {
                     this.setStuckPos(new Vec3d(IMinecraft.mc.player.getX(), y, IMinecraft.mc.player.getZ()));
                  }
               } else if (IMinecraft.mc.player.getY() < IMinecraft.mc.world.getBottomY() + 10) {
                  this.setStuckPos(IMinecraft.mc.player.getPos());
               }
            } else if (index != 0 && IMinecraft.mc.player.fallDistance > 0.0F) {
               this.setStuckPos(IMinecraft.mc.player.getPos());
            }
         }

         if (this.stuckActive) {
            event.setPos(Vec3d.ZERO);
            IMinecraft.mc.player.setPosition(this.stuckPos.x, this.stuckPos.y, this.stuckPos.z);
            IMinecraft.mc.player.setVelocity(Vec3d.ZERO);
         }
      }
   }

   public boolean holdingMace() {
      return IMinecraft.mc.player.getMainHandStack().isOf(Items.MACE) || IMinecraft.mc.player.getOffHandStack().isOf(Items.MACE);
   }

   public Double findGroundY() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         Box boundingBox = IMinecraft.mc.player.getBoundingBox();
         int index = MathHelper.floor(boundingBox.minX);
         int computedIndex = MathHelper.floor(boundingBox.maxX);
         int firstIndex = MathHelper.floor(boundingBox.minZ);
         int secondIndex = MathHelper.floor(boundingBox.maxZ);
         int thirdIndex = MathHelper.floor(boundingBox.minY);
         int bottomY = Math.max(IMinecraft.mc.world.getBottomY(), thirdIndex - 64);
         double groundY = -Double.MAX_VALUE;
         byte byteValue = 0;

         for (int y = thirdIndex; y >= bottomY; y--) {
            for (int x = index; x <= computedIndex; x++) {
               for (int z = firstIndex; z <= secondIndex; z++) {
                  BlockPos blockPos = new BlockPos(x, y, z);
                  BlockState blockState = IMinecraft.mc.world.getBlockState(blockPos);
                  if (!blockState.isAir()) {
                     VoxelShape collisionShape = blockState.getCollisionShape(IMinecraft.mc.world, blockPos);
                     if (!collisionShape.isEmpty()) {
                        for (Box firstBoundingBox : collisionShape.getBoundingBoxes()) {
                           double computedX = blockPos.getX() + firstBoundingBox.minX;
                           double firstX = blockPos.getX() + firstBoundingBox.maxX;
                           double computedZ = blockPos.getZ() + firstBoundingBox.minZ;
                           double firstZ = blockPos.getZ() + firstBoundingBox.maxZ;
                           double computedY = blockPos.getY() + firstBoundingBox.maxY;
                           if (firstX > boundingBox.minX && computedX < boundingBox.maxX && firstZ > boundingBox.minZ && computedZ < boundingBox.maxZ && computedY <= boundingBox.minY + 0.05 && computedY > groundY) {
                              groundY = computedY;
                              byteValue = 1;
                           }
                        }
                     }
                  }
               }
            }

            if (byteValue != 0) {
               return groundY;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (this.stuckActive && IMinecraft.mc.player != null && event.getDirection() == EventPacket.Direction.SEND) {
         if (event.getPacket() instanceof PlayerMoveC2SPacket) {
            event.cancel();
         } else if (event.getPacket() instanceof PlayerInteractEntityC2SPacket
            && (IMinecraft.mc.player.getYaw() != this.stuckYaw || IMinecraft.mc.player.getPitch() != this.stuckPitch)) {
            this.stuckYaw = IMinecraft.mc.player.getYaw();
            this.stuckPitch = IMinecraft.mc.player.getPitch();
            PacketQueueManager.sendPacket(
               new LookAndOnGround(this.stuckYaw, this.stuckPitch, IMinecraft.mc.player.isOnGround(), IMinecraft.mc.player.horizontalCollision)
            );
         }
      }
   }

   public void setStuckPos(Vec3d vec3d) {
      this.stuckPos = vec3d;
      this.stuckYaw = this.stuckPitch = Float.NaN;
      this.stuckActive = true;
   }
}
