package fun.shpak.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPlayerEntity.class)
public interface IClientPlayerEntity {
   @Accessor("lastX")
   double getLastReportedX();

   @Accessor("lastBaseY")
   double getLastReportedY();

   @Accessor("lastZ")
   double getLastReportedZ();

   @Accessor("lastYaw")
   float getLastReportedYaw();

   @Accessor("lastPitch")
   float getLastReportedPitch();

   @Accessor("lastSprinting")
   boolean isLastSprinting();

   @Accessor("lastSprinting")
   void setLastSprinting(boolean lastSprinting);
}
