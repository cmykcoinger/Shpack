package fun.shpak.mixin;

import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerMoveC2SPacket.class)
public interface IPlayerMoveC2SPacketAccessor {
   @Accessor("x")
   void setX(double amount);

   @Accessor("y")
   void setY(double amount);

   @Accessor("z")
   void setZ(double amount);

   @Mutable
   @Accessor("horizontalCollision")
   void setHorizontalCollision(boolean horizontalCollision);
}
