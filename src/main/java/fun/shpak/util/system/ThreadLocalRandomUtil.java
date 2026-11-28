package fun.shpak.util.system;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class ThreadLocalRandomUtil extends Random {
   public final ThreadLocalRandom threadRandom = ThreadLocalRandom.current();
   public Random instanceRandom = null;
   public volatile boolean seeded;
   public volatile boolean isInitialized;
   public volatile long seed;

   @Override
   public double nextDouble() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextDouble();
      } else {
         return this.threadRandom.nextDouble();
      }
   }

   @Override
   public int nextInt() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextInt();
      } else {
         return this.threadRandom.nextInt();
      }
   }

   @Override
   public int nextInt(int count) {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextInt(count);
      } else {
         return this.threadRandom.nextInt(count);
      }
   }

   @Override
   public long nextLong() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextLong();
      } else {
         return this.threadRandom.nextLong();
      }
   }

   @Override
   public boolean nextBoolean() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextBoolean();
      } else {
         return this.threadRandom.nextBoolean();
      }
   }

   @Override
   public void setSeed(long inputSeed) {
      this.seed = inputSeed;
      this.seeded = true;
      this.isInitialized = true;
   }

   @Override
   public double nextGaussian() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextGaussian();
      } else {
         return this.threadRandom.nextGaussian();
      }
   }

   @Override
   public void nextBytes(byte[] bytes) {
      if (this.seeded) {
         this.ensureInitialized();
         this.instanceRandom.nextBytes(bytes);
      } else {
         this.threadRandom.nextBytes(bytes);
      }
   }

   @Override
   public float nextFloat() {
      if (this.seeded) {
         this.ensureInitialized();
         return this.instanceRandom.nextFloat();
      } else {
         return this.threadRandom.nextFloat();
      }
   }

   public void ensureInitialized() {
      if (this.instanceRandom == null) {
         this.instanceRandom = new Random(this.seed);
         this.isInitialized = false;
      } else if (this.isInitialized) {
         this.instanceRandom.setSeed(this.seed);
         this.isInitialized = false;
      }
   }

   public static long mixSeed(long inputTimestamp, long timestamp) {
      inputTimestamp *= inputTimestamp * 6364136223846793005L + 1442695040888963407L;
      return inputTimestamp + timestamp;
   }
}
