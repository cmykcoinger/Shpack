package fun.shpak.command.impl;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fun.shpak.command.Command;
import fun.shpak.util.IMinecraft;
import net.minecraft.block.BlockState;
import net.minecraft.command.CommandSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.shape.VoxelShape;

public class VclipCommand extends Command {
   public VclipCommand() {
      super("vclip");
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder) {
      literalArgumentBuilder.then(this.argument("Y", IntegerArgumentType.integer()).executes(commandContext -> {
         if (IMinecraft.mc.player == null) {
            return 1;
         }

         int argument = (Integer)commandContext.getArgument("Y", Integer.class);
         IMinecraft.mc.player.setPosition(IMinecraft.mc.player.getX(), IMinecraft.mc.player.getY() + argument, IMinecraft.mc.player.getZ());
         return 1;
      }));
      literalArgumentBuilder.then(this.literal("up").executes(inputCommandContext -> {
         this.clip(true);
         return 1;
      }));
      literalArgumentBuilder.then(this.literal("down").executes(firstCommandContext -> {
         this.clip(false);
         return 1;
      }));
   }

   public void clip(boolean enabled) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         int blockY = IMinecraft.mc.player.getBlockY();
         int bottomY = IMinecraft.mc.world.getBottomY();
         int index = IMinecraft.mc.world.getTopYInclusive() - 2;
         int computedIndex = enabled ? 1 : -1;
         int firstIndex = enabled ? blockY + 1 : blockY - 1;
         int secondIndex = enabled ? index : bottomY;

         for (int thirdIndex = firstIndex; enabled ? thirdIndex <= secondIndex : thirdIndex >= secondIndex; thirdIndex += computedIndex) {
            if (this.isSafeDestinationY(thirdIndex)) {
               VoxelShape blockState = IMinecraft.mc
                  .world
                  .getBlockState(new BlockPos(IMinecraft.mc.player.getBlockX(), thirdIndex - 1, IMinecraft.mc.player.getBlockZ()))
                  .getCollisionShape(IMinecraft.mc.world, new BlockPos(IMinecraft.mc.player.getBlockX(), thirdIndex - 1, IMinecraft.mc.player.getBlockZ()));
               double empty = blockState.isEmpty() ? 0.0 : blockState.getMax(Axis.Y);
               IMinecraft.mc.player.setPosition(IMinecraft.mc.player.getX(), thirdIndex + empty, IMinecraft.mc.player.getZ());
               return;
            }
         }
      }
   }

   public boolean isSafeDestinationY(int index) {
      BlockPos blockX = new BlockPos(IMinecraft.mc.player.getBlockX(), index - 1, IMinecraft.mc.player.getBlockZ());
      BlockPos blockPos = blockX.up();
      BlockPos computedBlockPos = blockPos.up();
      BlockState blockState = IMinecraft.mc.world.getBlockState(blockX);
      return blockState.getCollisionShape(IMinecraft.mc.world, blockX).isEmpty()
         ? false
         : IMinecraft.mc.world.getBlockState(blockPos).getCollisionShape(IMinecraft.mc.world, blockPos).isEmpty()
            && IMinecraft.mc.world.getBlockState(computedBlockPos).getCollisionShape(IMinecraft.mc.world, computedBlockPos).isEmpty();
   }
}
