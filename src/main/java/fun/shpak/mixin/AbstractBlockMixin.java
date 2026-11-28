package fun.shpak.mixin;

import fun.shpak.event.EventBlockShape;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.class)
public class AbstractBlockMixin {
   @Inject(method = "getOutlineShape(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/ShapeContext;)Lnet/minecraft/util/shape/VoxelShape;", at = @At("HEAD"), cancellable = true)
   public void getOutlineShape(BlockState blockState, BlockView blockView, BlockPos blockPos, ShapeContext shapeContext, CallbackInfoReturnable<VoxelShape> callback) {
      fun.shpak.event.EventBlockShape eventBlockShape = new fun.shpak.event.EventBlockShape(blockPos);
      eventBlockShape.dispatch();
      if (eventBlockShape.isCancelled()) {
         callback.setReturnValue(VoxelShapes.empty());
      }
   }

   @Inject(method = "getCollisionShape(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/ShapeContext;)Lnet/minecraft/util/shape/VoxelShape;", at = @At("HEAD"), cancellable = true)
   public void getCollisionShape(BlockState blockState, BlockView blockView, BlockPos blockPos, ShapeContext shapeContext, CallbackInfoReturnable<VoxelShape> callback) {
      fun.shpak.event.EventBlockShape eventBlockShape = new fun.shpak.event.EventBlockShape(blockPos);
      eventBlockShape.dispatch();
      if (eventBlockShape.isCancelled()) {
         callback.setReturnValue(VoxelShapes.empty());
      }
   }

   @Inject(method = "getRaycastShape(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/shape/VoxelShape;", at = @At("HEAD"), cancellable = true)
   public void getRaycastShape(BlockState blockState, BlockView blockView, BlockPos blockPos, CallbackInfoReturnable<VoxelShape> callback) {
      fun.shpak.event.EventBlockShape eventBlockShape = new fun.shpak.event.EventBlockShape(blockPos);
      eventBlockShape.dispatch();
      if (eventBlockShape.isCancelled()) {
         callback.setReturnValue(VoxelShapes.empty());
      }
   }
}
