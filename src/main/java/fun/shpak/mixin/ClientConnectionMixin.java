package fun.shpak.mixin;

import fun.shpak.event.EventManager;
import fun.shpak.event.EventPacket;
import fun.shpak.util.system.PacketQueueManager;
import io.netty.channel.ChannelHandlerContext;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {
   @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
   public void channelRead0(ChannelHandlerContext channelHandlerContext, Packet<?> packet, CallbackInfo callbackInfo) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      EventPacket event = new EventPacket(packet, EventPacket.Direction.RECEIVE);
      EventManager.call(event);
      if (event.isCancelled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
   public void send(Packet<?> packet, CallbackInfo callback) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      if (PacketQueueManager.computePacketList().contains(packet)) {
         PacketQueueManager.computePacketList().remove(packet);
      } else {
         EventPacket event = new EventPacket(packet, EventPacket.Direction.SEND);
         EventManager.call(event);
         if (event.isCancelled()) {
            callback.cancel();
         }
      }
   }
}
