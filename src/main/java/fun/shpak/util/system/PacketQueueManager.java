package fun.shpak.util.system;

import fun.shpak.util.IMinecraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.packet.Packet;

public final class PacketQueueManager implements IMinecraft {
   public static final List<Packet<?>> packetList = new ArrayList<>();

   public PacketQueueManager() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static List<Packet<?>> computePacketList() {
      return packetList;
   }

   public static void sendPacket(Packet<?> packet) {
      packetList.add(packet);
      IMinecraft.mc.getNetworkHandler().sendPacket(packet);
   }

   public static void sendImmediately(Packet<?> packet) {
      IMinecraft.mc.getNetworkHandler().sendPacket(packet);
   }
}
