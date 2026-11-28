package fun.shpak.mixin;

import com.google.common.base.MoreObjects;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.module.render.FreeLookModule;
import fun.shpak.module.render.HandUtilModule;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.item.HeldItemRenderer.HandRenderType;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
   @Shadow
   private ItemStack mainHand;
   @Shadow
   private float equipProgressMainHand;
   @Shadow
   private float prevEquipProgressMainHand;
   @Shadow
   private float prevEquipProgressOffHand;
   @Shadow
   private float equipProgressOffHand;
   @Shadow
   private ItemStack offHand;

   @Shadow
   protected abstract void renderFirstPersonItem(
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

   @Inject(method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = Shift.AFTER))
   private void onRenderFirstPersonItem(
      AbstractClientPlayerEntity abstractClientPlayerEntity,
      float amount,
      float inputAmount,
      Hand hand,
      float firstAmount,
      ItemStack itemStack,
      float secondAmount,
      MatrixStack matrixStack,
      VertexConsumerProvider vertexConsumerProvider,
      int index,
      CallbackInfo callback
   ) {
      HandUtilModule handUtil = this.getHandUtil();
      if (handUtil != null && handUtil.shouldOverrideHeldItem()) {
         handUtil.applyHandTranslation(matrixStack, hand);
      }
   }

   @Inject(
      method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
      )
   )
   private void shpak$scaleHeldItem(
      AbstractClientPlayerEntity abstractClientPlayerEntity,
      float amount,
      float inputAmount,
      Hand hand,
      float firstAmount,
      ItemStack itemStack,
      float secondAmount,
      MatrixStack matrixStack,
      VertexConsumerProvider vertexConsumerProvider,
      int index,
      CallbackInfo callback
   ) {
      HandUtilModule handUtil = this.getHandUtil();
      if (handUtil != null && handUtil.shouldOverrideHeldItem()) {
         handUtil.applyHandScale(matrixStack, hand);
      }
   }

   @ModifyVariable(method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
   private float shpak$lowerHandOnFreeLook(float amount) {
      return Math.max(amount, FreeLookModule.INSTANCE.getFreelookProgress());
   }

   @Redirect(
      method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;swingArm(FFLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V",
         ordinal = 2
      )
   )
   private void onSwingArm(HeldItemRenderer instance, float amount, float inputAmount, MatrixStack matrixStack, int index, Arm arm) {
      HandUtilModule handUtil = this.getHandUtil();
      if (handUtil != null && handUtil.shouldModifySwing() && !handUtil.handAnimMode.is("Обычный")) {
         MinecraftClient computedInstance = MinecraftClient.getInstance();
         if (computedInstance.player != null && arm == computedInstance.player.getMainArm()) {
            matrixStack.translate(0.0F, -FreeLookModule.INSTANCE.getFreelookProgress() * 0.6F, 0.0F);
            int computedIndex = arm == Arm.RIGHT ? 1 : -1;
            float value = handUtil.offHandYawSlider.getValue();
            float computedAmount = MathHelper.sin(MathHelper.sqrt(amount) * (float) Math.PI);
            switch (handUtil.handAnimMode.getCurrentMode()) {
               case "Мод 1":
                  this.applySwingOffset(matrixStack, computedIndex, amount, value);
                  break;
               case "Мод 2":
                  float firstAmount = (float)Math.sin(amount * (Math.PI / 2) * 2.0);
                  float secondAmount = value / 3.0F;
                  matrixStack.translate(computedIndex * 0.56F, -0.52F, -0.72F);
                  matrixStack.translate(0.0F, 0.0F, secondAmount * -firstAmount);
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(75.0F * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((-75.0F * (value / 4.0F) * firstAmount - 60.0F) * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-75.0F));
                  break;
               case "Мод 3":
                  float thirdAmount = (float)Math.sin(amount * (Math.PI / 2) * 2.0);
                  matrixStack.translate(0.65F * computedIndex, -0.3F, -0.8F);
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90 * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-70 * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-100.0F - 60.0F * value * thirdAmount));
                  break;
               case "Мод 4":
                  matrixStack.translate(computedIndex * 0.56F, -0.32F, -0.72F);
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30 * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(computedAmount * 75.0F * computedIndex * value));
                  matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(computedAmount * -65.0F * value));
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30 * computedIndex));
                  matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-80.0F));
                  matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(35 * computedIndex));
                  break;
               default:
                  this.callSwingArm(instance, amount, inputAmount, matrixStack, index, arm);
            }
         } else {
            this.callSwingArm(instance, amount, inputAmount, matrixStack, index, arm);
         }
      } else {
         this.callSwingArm(instance, amount, inputAmount, matrixStack, index, arm);
      }
   }

   @Overwrite
   public void renderItem(float progress, MatrixStack matrices, Immediate immediate, ClientPlayerEntity player, int index) {
      float handSwingProgress = player.getHandSwingProgress(progress);
      Hand hand = (Hand)MoreObjects.firstNonNull(player.preferredHand, Hand.MAIN_HAND);
      Camera instance = MinecraftClient.getInstance().gameRenderer.getCamera();
      HandRenderType handRenderType = HeldItemRenderer.getHandRenderType(player);
      boolean enabled = fun.shpak.manager.rotation.FreeLookController.isEnabled();
      float pitch = enabled ? instance.getPitch() : player.getPitch(progress);
      float yaw = enabled ? instance.getYaw() : player.getYaw(progress);
      float amount = enabled ? fun.shpak.manager.rotation.FreeLookController.lerpPitch(progress) : MathHelper.lerp(progress, player.lastRenderPitch, player.renderPitch);
      float computedAmount = enabled ? fun.shpak.manager.rotation.FreeLookController.lerpYaw(progress) : MathHelper.lerp(progress, player.lastRenderYaw, player.renderYaw);
      RemovalsModule removalsModule = fun.shpak.module.api.ModuleRegistry.INSTANCE == null ? null : ModuleCategoryRegistry.removalsModule;
      if (removalsModule == null || !removalsModule.isHandBobbingRemoved()) {
         matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((pitch - amount) * 0.1F));
         matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((yaw - computedAmount) * 0.1F));
         matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(fun.shpak.manager.rotation.FreeLookController.lerpRoll(progress)));
      }

      if (handRenderType.renderMainHand) {
         float firstAmount = hand == Hand.MAIN_HAND ? handSwingProgress : 0.0F;
         float secondAmount = 1.0F - MathHelper.lerp(progress, this.prevEquipProgressMainHand, this.equipProgressMainHand);
         this.renderFirstPersonItem(player, progress, pitch, Hand.MAIN_HAND, firstAmount, this.mainHand, secondAmount, matrices, immediate, index);
      }

      if (handRenderType.renderOffHand) {
         float thirdAmount = hand == Hand.OFF_HAND ? handSwingProgress : 0.0F;
         float fourthAmount = 1.0F - MathHelper.lerp(progress, this.prevEquipProgressOffHand, this.equipProgressOffHand);
         this.renderFirstPersonItem(player, progress, pitch, Hand.OFF_HAND, thirdAmount, this.offHand, fourthAmount, matrices, immediate, index);
      }

      immediate.draw();
   }

   private void applySwingOffset(MatrixStack matrixStack, int count, float inputAmount, float speed) {
      float dist = MathHelper.sin(inputAmount * inputAmount * (float) Math.PI);
      matrixStack.translate(0.56F * count, -0.52F, -0.72F);
      matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(count * (45.0F + dist * -20.0F * speed)));
      float amount = MathHelper.sin(MathHelper.sqrt(inputAmount) * (float) Math.PI);
      matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(count * amount * -20.0F * speed));
      matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(amount * -80.0F * speed));
      matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(count * -45.0F));
   }

   private void callSwingArm(HeldItemRenderer instance, float amount, float speed, MatrixStack matrixStack, int count, Arm arm) {
      ((HeldItemRendererInvoker)instance).whylol$callSwingArm(amount, speed, matrixStack, count, arm);
   }

   private HandUtilModule getHandUtil() {
      return fun.shpak.module.api.ModuleRegistry.INSTANCE == null ? null : ModuleCategoryRegistry.handUtilModule;
   }
}
