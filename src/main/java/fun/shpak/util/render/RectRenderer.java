package fun.shpak.util.render;

import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;

public class RectRenderer extends ShapeRenderer {

   public final int[] vertexIndices = new int[9];

   public RectRenderer() {
      super("rect", "RectData", 64, 224);
   }

   public void drawRoundedRect(float x, float y, float width, float height, int[] colors, float[] radii) {
      this.renderRoundedRect(x, y, width, height, colors, radii, 0.0F);
   }

   public void renderShadow(float amount, float inputAmount, float firstAmount, float secondAmount, int index, float[] floatValues, float thirdAmount, float fourthAmount, float fifthAmount, float sixthAmount) {
      if (!(firstAmount <= 0.0F) && !(secondAmount <= 0.0F) && !(fourthAmount <= 0.0F) && !(fifthAmount <= 0.0F)) {
         MinecraftClient instance = MinecraftClient.getInstance();
         if (instance.getFramebuffer() != null) {
            float computedAmount = Math.max(0.05F, sixthAmount);
            float seventhAmount = Math.max(0.5F, fourthAmount * computedAmount);
            float eighthAmount = inputAmount + Math.max(0.0F, thirdAmount);
            this.appendRectangle(amount - seventhAmount, eighthAmount - seventhAmount, firstAmount + seventhAmount * 2.0F, secondAmount + seventhAmount * 2.0F, amount, eighthAmount, firstAmount, secondAmount, -1.0F, floatValues, fourthAmount, fifthAmount, computedAmount, index);
            this.submitElement();
         }
      }
   }

   public void renderGlowWithAlpha(float amount, float inputAmount, float firstAmount, float secondAmount, int index, float[] floatValues, float thirdAmount, float fourthAmount, float fifthAmount) {
      if (!(firstAmount <= 0.0F) && !(secondAmount <= 0.0F) && !(thirdAmount <= 0.0F) && !(fourthAmount <= 0.0F)) {
         MinecraftClient instance = MinecraftClient.getInstance();
         if (instance.getFramebuffer() != null) {
            for (int computedIndex = 0; computedIndex < 9; computedIndex++) {
               this.vertexIndices[computedIndex] = index;
            }

            float computedAmount = Math.max(0.5F, thirdAmount);
            this.appendRectangle(amount - computedAmount, inputAmount - computedAmount, firstAmount + computedAmount * 2.0F, secondAmount + computedAmount * 2.0F, amount, inputAmount, firstAmount, secondAmount, 0.0F, floatValues, thirdAmount, fourthAmount, fifthAmount, index);
            this.submitElement();
         }
      }
   }

   @Override
   public int getVertexCount() {
      return 0;
   }

   public void renderRoundedRect(float amount, float inputAmount, float firstAmount, float secondAmount, int[] intValues, float[] floatValues, float thirdAmount) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         this.initVertexColors(intValues);
         this.appendRectangle(amount, inputAmount, firstAmount, secondAmount, amount, inputAmount, firstAmount, secondAmount, thirdAmount, floatValues, 0.0F, 0.0F, 1.0F, 0);
         this.submitElement();
      }
   }

   public void renderGlow(float secondAmount, float speed, float dist, float amount, int count, float[] floatValues, float inputAmount, float firstAmount) {
      this.renderGlowWithAlpha(secondAmount, speed, dist, amount, count, floatValues, inputAmount, firstAmount, 1.0F);
   }

   public void initVertexColors(int[] intValues) {
      if (intValues.length == 1) {
         for (int index = 0; index < 9; index++) {
            this.vertexIndices[index] = intValues[0];
         }
      } else if (intValues.length == 4) {
         this.vertexIndices[0] = intValues[0];
         this.vertexIndices[1] = computeVertexOffset(intValues[0], intValues[1]);
         this.vertexIndices[2] = intValues[1];
         this.vertexIndices[3] = computeVertexOffset(intValues[0], intValues[3]);
         this.vertexIndices[4] = averageCornerColors(intValues[0], intValues[1], intValues[2], intValues[3]);
         this.vertexIndices[5] = computeVertexOffset(intValues[1], intValues[2]);
         this.vertexIndices[6] = intValues[3];
         this.vertexIndices[7] = computeVertexOffset(intValues[3], intValues[2]);
         this.vertexIndices[8] = intValues[2];
      } else if (intValues.length >= 9) {
         System.arraycopy(intValues, 0, this.vertexIndices, 0, 9);
      } else {
         for (int computedIndex = 0; computedIndex < 9; computedIndex++) {
            this.vertexIndices[computedIndex] = intValues[computedIndex % intValues.length];
         }
      }
   }

   public void appendRectangle(
      float tenthAmount,
      float speed,
      float dist,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float[] floatValues,
      float fifthAmount,
      float sixthAmount,
      float seventhAmount,
      int count
   ) {
      ByteBuffer byteBuffer = this.getByteBuffer();
      byteBuffer.putFloat(tenthAmount);
      byteBuffer.putFloat(speed);
      byteBuffer.putFloat(dist);
      byteBuffer.putFloat(amount);
      byteBuffer.putFloat(floatValues[0]);
      byteBuffer.putFloat(floatValues[1]);
      byteBuffer.putFloat(floatValues[2]);
      byteBuffer.putFloat(floatValues[3]);

      for (int index = 0; index < 9; index++) {
         int count2 = this.vertexIndices[index];
         float alpha = (count2 >> 24 & 0xFF) / 255.0F;
         float computedAmount = (count2 >> 16 & 0xFF) / 255.0F;
         float eighthAmount = (count2 >> 8 & 0xFF) / 255.0F;
         float ninthAmount = (count2 & 0xFF) / 255.0F;
         byteBuffer.putFloat(computedAmount);
         byteBuffer.putFloat(eighthAmount);
         byteBuffer.putFloat(ninthAmount);
         byteBuffer.putFloat(alpha);
      }

      byteBuffer.putFloat(inputAmount);
      byteBuffer.putFloat(firstAmount);
      byteBuffer.putFloat(secondAmount);
      byteBuffer.putFloat(thirdAmount);
      byteBuffer.putFloat(fifthAmount);
      byteBuffer.putFloat(sixthAmount);
      byteBuffer.putFloat(Math.max(0.05F, seventhAmount));
      byteBuffer.putFloat(fourthAmount);
      byteBuffer.putFloat((count >> 16 & 0xFF) / 255.0F);
      byteBuffer.putFloat((count >> 8 & 0xFF) / 255.0F);
      byteBuffer.putFloat((count & 0xFF) / 255.0F);
      byteBuffer.putFloat((count >> 24 & 0xFF) / 255.0F);
   }

   public static int averageCornerColors(int count, int count2, int count3, int index) {
      int alpha = (count >>> 24) + (count2 >>> 24) + (count3 >>> 24) + (index >>> 24) >>> 2;
      int computedIndex = (count >> 16 & 0xFF) + (count2 >> 16 & 0xFF) + (count3 >> 16 & 0xFF) + (index >> 16 & 0xFF) >>> 2;
      int firstIndex = (count >> 8 & 0xFF) + (count2 >> 8 & 0xFF) + (count3 >> 8 & 0xFF) + (index >> 8 & 0xFF) >>> 2;
      int secondIndex = (count & 0xFF) + (count2 & 0xFF) + (count3 & 0xFF) + (index & 0xFF) >>> 2;
      return alpha << 24 | computedIndex << 16 | firstIndex << 8 | secondIndex;
   }

   public static int computeVertexOffset(int count, int count2) {
      int count3 = (count & 16711935) + (count2 & 16711935) >>> 1;
      int index = (count >>> 8 & 16711935) + (count2 >>> 8 & 16711935) >>> 1;
      return count3 & 16711935 | (index & 16711935) << 8;
   }
}
