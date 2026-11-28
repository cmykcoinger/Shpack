package fun.shpak.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface ICameraMixin {
   @Invoker("setRotation")
   void setCustomRotation(float amount, float inputAmount);

   @Invoker("clipToSpace")
   float setClipToSpace(float amount);

   @Invoker("moveBy")
   void setCustomMoveBy(float amount, float inputAmount, float firstAmount);

   @Invoker("setPos")
   void setCustomPos(Vec3d position);
}
