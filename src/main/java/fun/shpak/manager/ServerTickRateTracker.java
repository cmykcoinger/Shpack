package fun.shpak.manager;
import fun.shpak.manager.rotation.*;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.util.math.MathHelper;

public class ServerTickRateTracker {
   public float averageTps = 20.0F;
   public float tpsDeviation = 0.0F;
   public long lastTimePacketNanos;
   public long lastTimePacketMillis;
   public final float[] samples = new float[20];
   public int sampleCount = 0;

   public float[] getSamples() {
      return this.samples;
   }

   public long getLastTimePacketNanos() {
      return this.lastTimePacketNanos;
   }

   public double roundToTenth(double amount) {
      return Math.round(amount * 10.0) / 10.0;
   }

   public void sampleTimePacket() {
      long computedLastRotationTime = System.nanoTime();
      this.lastTimePacketMillis = System.currentTimeMillis();
      if (this.lastTimePacketNanos == 0L) {
         this.lastTimePacketNanos = computedLastRotationTime;
      } else {
         long timestamp = computedLastRotationTime - this.lastTimePacketNanos;
         this.lastTimePacketNanos = computedLastRotationTime;
         if (timestamp > 0L) {
            float maximum = 20.0F;
            float value = maximum * (1.0E9F / (float)timestamp);
            float amount = MathHelper.clamp(value, 0.0F, maximum);
            this.samples[this.sampleCount % 20] = amount;
            this.sampleCount++;
            int index = Math.min(this.sampleCount, 20);
            float computedAmount = 0.0F;

            for (int computedIndex = 0; computedIndex < index; computedIndex++) {
               float firstAmount = this.samples[computedIndex];
               computedAmount += firstAmount;
            }

            this.averageTps = (float)this.roundToTenth(computedAmount / index);
            this.tpsDeviation = this.averageTps - maximum;
         }
      }
   }

   public float getCurrentTps() {
      if (this.lastTimePacketMillis == 0L) {
         return this.averageTps;
      }

      MinecraftClient instance = MinecraftClient.getInstance();
      return instance != null && instance.getNetworkHandler() != null && System.currentTimeMillis() - this.lastTimePacketMillis <= 3500L ? this.averageTps : 20.0F;
   }

   public int getSampleCount() {
      return this.sampleCount;
   }

   public float getTpsDeviation() {
      return this.tpsDeviation;
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE && event.getPacket() instanceof WorldTimeUpdateS2CPacket) {
         this.sampleTimePacket();
      }
   }

   public long getLastTimePacketMillis() {
      return this.lastTimePacketMillis;
   }
}
