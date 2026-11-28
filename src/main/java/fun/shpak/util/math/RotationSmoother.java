package fun.shpak.util.math;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.math.MathHelper;

public final class RotationSmoother {
   public float yawOffset;
   public float pitchOffset;
   public float targetYawOffset;
   public float targetPitchOffset;
   public int jitterTicks;

   public void reset() {
      this.yawOffset = this.pitchOffset = this.targetYawOffset = this.targetPitchOffset = 0.0F;
      this.jitterTicks = 0;
   }

   public float applyYawJitter(float amount) {
      this.updateJitter();
      return amount + this.yawOffset;
   }

   public float smoothPitchAngle(float pitch) {
      return MathHelper.clamp(pitch + this.pitchOffset, -90.0F, 90.0F);
   }

   public void updateJitter() {
      if (++this.jitterTicks >= 2) {
         this.jitterTicks = 0;
         ThreadLocalRandom random = ThreadLocalRandom.current();
         this.targetYawOffset = random.nextFloat(-20.0F, 20.0F);
         this.targetPitchOffset = random.nextFloat(-10.0F, 10.0F);
      }

      this.yawOffset = MathHelper.lerp(0.6F, this.yawOffset, this.targetYawOffset);
      this.pitchOffset = MathHelper.lerp(0.6F, this.pitchOffset, this.targetPitchOffset);
   }
}
