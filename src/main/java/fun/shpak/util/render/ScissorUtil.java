package fun.shpak.util.render;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

public class ScissorUtil {
   public static final MinecraftClient CLIENT = MinecraftClient.getInstance();
   public static final Deque<int[]> scissorStack = new ArrayDeque<>();
   public static final Deque<int[]> clippedBoundsStack = new ArrayDeque<>();

   public static void popScissor() {
      Render2D.setupRender();
      if (!scissorStack.isEmpty()) {
         clippedBoundsStack.offerFirst(scissorStack.pop());
      }

      if (scissorStack.isEmpty()) {
         GL11.glDisable(3089);
      } else {
         int[] intValues = scissorStack.peek();
         GL11.glScissor(intValues[0], intValues[1], intValues[2], intValues[3]);
      }
   }

   public static void pushRoundedScissor(float firstAmount, float speed, float dist, float amount, float inputAmount) {
      Render2D.setupRender();
      int count = CLIENT.getWindow().getHeight();
      firstAmount = Render2D.scaleX(firstAmount);
      speed = Render2D.scaleY(speed);
      dist = Render2D.scale(dist);
      amount = Render2D.scale(amount);
      int count2 = (int)(firstAmount * inputAmount);
      int count3 = (int)(count - (speed + amount) * inputAmount);
      int width = (int)(dist * inputAmount);
      int height = (int)(amount * inputAmount);
      if (!scissorStack.isEmpty()) {
         int[] intValues = scissorStack.peek();
         int index = intValues[0];
         int computedIndex = intValues[1];
         int firstIndex = index + intValues[2];
         int secondIndex = computedIndex + intValues[3];
         int thirdIndex = count2 + width;
         int fourthIndex = count3 + height;
         count2 = Math.max(count2, index);
         count3 = Math.max(count3, computedIndex);
         thirdIndex = Math.min(thirdIndex, firstIndex);
         fourthIndex = Math.min(fourthIndex, secondIndex);
         width = Math.max(0, thirdIndex - count2);
         height = Math.max(0, fourthIndex - count3);
      }

      int[] computedIntValues = clippedBoundsStack.pollFirst();
      if (computedIntValues == null) {
         computedIntValues = new int[4];
      }

      computedIntValues[0] = count2;
      computedIntValues[1] = count3;
      computedIntValues[2] = width;
      computedIntValues[3] = height;
      scissorStack.push(computedIntValues);
      GL11.glEnable(3089);
      GL11.glScissor(count2, count3, width, height);
   }

   public static void pushScissor(float x, float y, float width, float height) {
      float window = (float)CLIENT.getWindow().getScaleFactor();
      pushRoundedScissor(x, y, width, height, window);
   }

   public static void disableScissor() {
      Render2D.setupRender();

      while (!scissorStack.isEmpty()) {
         clippedBoundsStack.offerFirst(scissorStack.pop());
      }

      GL11.glDisable(3089);
   }
}
