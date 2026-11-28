package fun.shpak.util.math;

import fun.shpak.util.IMinecraft;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class Rotation implements IMinecraft {
   public float yaw;
   public float pitch;

   public Rotation() {
   }

   public Rotation(float yaw, float pitch) {
      this.yaw = yaw;
      this.pitch = pitch;
   }

   public Rotation(Entity entity) {
      this.yaw = entity.getYaw();
      this.pitch = entity.getPitch();
   }

   @Override
   public boolean equals(Object object) {
      if (object == this) {
         return true;
      } else if (!(object instanceof Rotation rotation)) {
         return false;
      } else if (!rotation.canEqual(this)) {
         return false;
      } else {
         return Float.compare(this.getYaw(), rotation.getYaw()) != 0 ? false : Float.compare(this.getPitch(), rotation.getPitch()) == 0;
      }
   }

   @Override
   public String toString() {
      return "Rotation(yaw=" + this.getYaw() + ", pitch=" + this.getPitch() + ")";
   }

   @Override
   public int hashCode() {
      byte byteValue = 59;
      int index = 1;
      index = index * 59 + Float.floatToIntBits(this.getYaw());
      return index * 59 + Float.floatToIntBits(this.getPitch());
   }

   public final Vec3d getDirectionVector() {
      float amount = this.pitch * (float) (Math.PI / 180.0);
      float computedAmount = -this.yaw * (float) (Math.PI / 180.0);
      float firstAmount = MathHelper.cos(computedAmount);
      float secondAmount = MathHelper.sin(computedAmount);
      float thirdAmount = MathHelper.cos(amount);
      float fourthAmount = MathHelper.sin(amount);
      return new Vec3d(secondAmount * thirdAmount, -fourthAmount, firstAmount * thirdAmount);
   }

   public float getPitch() {
      return this.pitch;
   }

   public float getYaw() {
      return this.yaw;
   }

   public void setPitch(float inputPitch) {
      this.pitch = inputPitch;
   }

   public boolean canEqual(Object object) {
      return object instanceof Rotation;
   }

   public float angularDistanceTo(Rotation rotation) {
      float yawDelta = MathHelper.wrapDegrees(rotation.getYaw() - this.yaw);
      float pitchDelta = rotation.getPitch() - this.pitch;
      return (float)Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta));
   }

   public static Rotation calculateRotationBetween(PlayerEntity playerEntity, Entity entity) {
      Vec3d vec3d = playerEntity.getCameraPosVec(0.0F);
      Vec3d pos = entity.getPos().add(0.0, entity.getHeight() * 0.5, 0.0);
      double firstAmount = pos.x - vec3d.x;
      double delta = pos.y - vec3d.y;
      double amount = pos.z - vec3d.z;
      double computedAmount = Math.sqrt(firstAmount * firstAmount + amount * amount);
      float yawAngle = (float)Math.toDegrees(Math.atan2(amount, firstAmount)) - 90.0F;
      float pitchAngle = (float)(-Math.toDegrees(Math.atan2(delta, computedAmount)));
      return new Rotation(yawAngle, pitchAngle);
   }

   public void setYaw(float inputYaw) {
      this.yaw = inputYaw;
   }

   public double getAngleDifference(Rotation rotation) {
      double computedYaw = MathHelper.wrapDegrees(rotation.getYaw() - this.yaw);
      double delta = MathHelper.wrapDegrees(rotation.getPitch() - this.pitch);
      return Math.hypot(computedYaw, delta);
   }

   public static Vector2f getPlayerRotationVec() {
      return new Vector2f(getPlayerYaw(), getPlayerPitch());
   }

   public static float getPlayerYaw() {
      return MathHelper.wrapDegrees(IMinecraft.mc.gameRenderer.getCamera().getYaw() + (IMinecraft.mc.gameRenderer.getCamera().isThirdPerson() ? 180 : 0));
   }

   public static float getPlayerPitch() {
      return (IMinecraft.mc.gameRenderer.getCamera().isThirdPerson() ? -1 : 1) * IMinecraft.mc.gameRenderer.getCamera().getPitch();
   }
}
