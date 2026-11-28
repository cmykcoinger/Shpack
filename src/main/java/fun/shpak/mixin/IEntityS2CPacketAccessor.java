package fun.shpak.mixin;

import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityS2CPacket.class)
public interface IEntityS2CPacketAccessor {
   @Accessor("id")
   int getEntityId();
}
