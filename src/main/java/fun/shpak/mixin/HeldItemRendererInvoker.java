package fun.shpak.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(HeldItemRenderer.class)
public interface HeldItemRendererInvoker {
   @Accessor("mainHand")
   ItemStack whylol$getMainHand();

   @Accessor("offHand")
   ItemStack whylol$getOffHand();

   @Invoker("renderFirstPersonItem")
   void whylol$callRenderFirstPersonItem(
      AbstractClientPlayerEntity abstractClientPlayerEntity,
      float amount,
      float inputAmount,
      Hand hand,
      float firstAmount,
      ItemStack itemStack,
      float secondAmount,
      MatrixStack matrices,
      VertexConsumerProvider vertexConsumerProvider,
      int index
   );

   @Invoker("applyEquipOffset")
   void whylol$applyEquipOffset(MatrixStack matrices, Arm arm, float amount);

   @Invoker("swingArm")
   void whylol$callSwingArm(float amount, float inputAmount, MatrixStack matrices, int index, Arm arm);

   @Invoker("renderArmHoldingItem")
   void whylol$renderArmHoldingItem(MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index, float amount, float inputAmount, Arm arm);

   @Invoker("renderMapInBothHands")
   void whylol$renderMapInBothHands(MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index, float amount, float inputAmount, float firstAmount);

   @Invoker("renderMapInOneHand")
   void whylol$renderMapInOneHand(MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index, float amount, Arm arm, float inputAmount, ItemStack itemStack);

   @Invoker("renderItem")
   void whylol$renderItem(
      LivingEntity target, ItemStack itemStack, ModelTransformationMode modelTransformationMode, boolean enabled, MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index
   );
}
