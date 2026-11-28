package fun.shpak.util.render;

import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;

public class OutlineRenderer extends ShapeRenderer {

   public OutlineRenderer() {
      super("outline", "OutlineData", 64, 208);
   }

   public void renderGradientOutline(float amount, float inputAmount, float firstAmount, float secondAmount, int[] intValues, float[] floatValues, float[] inputFloatValues, float thirdAmount) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getFramebuffer() != null) {
         ByteBuffer byteBuffer = this.getByteBuffer();
         byteBuffer.putFloat(amount);
         byteBuffer.putFloat(inputAmount);
         byteBuffer.putFloat(firstAmount);
         byteBuffer.putFloat(secondAmount);
         byteBuffer.putFloat(inputFloatValues[0]);
         byteBuffer.putFloat(inputFloatValues[1]);
         byteBuffer.putFloat(inputFloatValues[2]);
         byteBuffer.putFloat(inputFloatValues[3]);

         for (int index = 0; index < 8; index++) {
            int computedIndex = index < intValues.length ? intValues[index] : intValues[intValues.length - 1];
            float alpha = (computedIndex >> 24 & 0xFF) / 255.0F;
            float computedAmount = (computedIndex >> 16 & 0xFF) / 255.0F;
            float fourthAmount = (computedIndex >> 8 & 0xFF) / 255.0F;
            float fifthAmount = (computedIndex & 0xFF) / 255.0F;
            byteBuffer.putFloat(computedAmount);
            byteBuffer.putFloat(fourthAmount);
            byteBuffer.putFloat(fifthAmount);
            byteBuffer.putFloat(alpha);
         }

         for (int firstIndex = 0; firstIndex < 8; firstIndex++) {
            float sixthAmount = firstIndex < floatValues.length ? floatValues[firstIndex] : floatValues[floatValues.length - 1];
            byteBuffer.putFloat(sixthAmount);
         }

         byteBuffer.putFloat(thirdAmount);
         byteBuffer.putFloat(0.0F);
         byteBuffer.putFloat(0.0F);
         byteBuffer.putFloat(0.0F);
         this.submitElement();
      }
   }

   @Override
   public int getVertexCount() {
      return 1;
   }
}
