package fun.shpak.util.render;

import com.google.common.collect.Lists;
import java.awt.Rectangle;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import org.lwjgl.opengl.GL30;

public class ScissorStack {
   public static fun.shpak.util.render.ScissorState currentState = new fun.shpak.util.render.ScissorState();
   public static final List<fun.shpak.util.render.ScissorState> stateStack = Lists.newArrayList();

   public static void push() {
      stateStack.add(currentState.copy());
   }

   public static void pop() {
      if (!stateStack.isEmpty()) {
         currentState = stateStack.remove(stateStack.size() - 1);
         if (currentState.enabled) {
            GL30.glEnable(3089);
            GL30.glScissor(currentState.x, currentState.y, currentState.width, currentState.height);
         } else {
            GL30.glDisable(3089);
         }
      }
   }

   public static void disable() {
      GL30.glDisable(3089);
      currentState.enabled = false;
   }

   public static Window getWindow() {
      MinecraftClient instance = MinecraftClient.getInstance();
      return instance == null ? null : instance.getWindow();
   }

   public static double getScaleFactor() {
      Window window = getWindow();
      return window == null ? 1.0 : window.getScaleFactor();
   }

   public static void clipScaledRect(int index, int inputIndex, int firstIndex, int secondIndex) {
      Window window = getWindow();
      if (window != null) {
         double amount = getScaleFactor();
         int computedIndex = (int)(index * amount);
         int thirdIndex = (int)(inputIndex * amount);
         int fourthIndex = (int)(firstIndex * amount);
         int fifthIndex = (int)(secondIndex * amount);
         thirdIndex = window.getHeight() - thirdIndex - fifthIndex;
         clipFramebufferRect(computedIndex, thirdIndex, fourthIndex, fifthIndex);
      }
   }

   public static void clipScaledBounds(double amount, double inputAmount, double firstAmount, double secondAmount) {
      Window window = getWindow();
      if (window != null) {
         double computedAmount = getScaleFactor();
         int index = (int)(amount * computedAmount);
         int computedIndex = (int)(inputAmount * computedAmount);
         int firstIndex = (int)(firstAmount * computedAmount);
         int secondIndex = (int)(secondAmount * computedAmount);
         computedIndex = window.getHeight() - computedIndex - secondIndex;
         clipFramebufferRect(index, computedIndex, firstIndex, secondIndex);
      }
   }

   public static void clipAnimatedBounds(double amount, double inputAmount, double firstAmount, double secondAmount, float thirdAmount) {
      Window window = getWindow();
      if (window != null) {
         double computedAmount = getScaleFactor();
         float fourthAmount = thirdAmount;
         float fifthAmount = (1.0F - fourthAmount) / 2.0F;
         double sixthAmount = amount + firstAmount * fifthAmount;
         double seventhAmount = inputAmount + secondAmount * fifthAmount;
         double eighthAmount = firstAmount * fourthAmount;
         double ninthAmount = secondAmount * fourthAmount;
         sixthAmount = sixthAmount * fourthAmount + (window.getScaledWidth() - eighthAmount) * fifthAmount;
         int index = (int)(sixthAmount * computedAmount);
         int computedIndex = (int)(seventhAmount * computedAmount);
         int firstIndex = (int)(eighthAmount * computedAmount);
         int secondIndex = (int)(ninthAmount * computedAmount);
         computedIndex = window.getHeight() - computedIndex - secondIndex;
         clipFramebufferRect(index, computedIndex, firstIndex, secondIndex);
      }
   }

   public static void clipFramebufferRect(int index, int inputIndex, int firstIndex, int secondIndex) {
      Window window = getWindow();
      if (window != null) {
         Rectangle width = new Rectangle(0, 0, window.getWidth(), window.getHeight());
         Rectangle rectangle;
         if (currentState.enabled) {
            rectangle = new Rectangle(currentState.x, currentState.y, currentState.width, currentState.height);
         } else {
            rectangle = width;
         }

         Rectangle computedRectangle = new Rectangle(index + currentState.offsetX, inputIndex + currentState.offsetY, firstIndex, secondIndex);
         Rectangle firstRectangle = rectangle.intersection(computedRectangle);
         firstRectangle = firstRectangle.intersection(width);
         if (firstRectangle.width < 0) {
            firstRectangle.width = 0;
         }

         if (firstRectangle.height < 0) {
            firstRectangle.height = 0;
         }

         currentState.enabled = true;
         currentState.x = firstRectangle.x;
         currentState.y = firstRectangle.y;
         currentState.width = firstRectangle.width;
         currentState.height = firstRectangle.height;
         GL30.glEnable(3089);
         GL30.glScissor(firstRectangle.x, firstRectangle.y, firstRectangle.width, firstRectangle.height);
      }
   }

   public static void setFramebufferOffset(int offsetX, int offsetY) {
      currentState.offsetX = offsetX;
      currentState.offsetY = offsetY;
   }

   public static void setScaledOffset(int index, int inputIndex) {
      Window window = getWindow();
      if (window != null) {
         int scaledHeight = window.getScaledHeight();
         double amount = getScaleFactor();
         int offsetX = (int)(index * amount);
         int offsetY = (int)(inputIndex * amount);
         offsetY = (int)(scaledHeight * amount) - offsetY;
         setFramebufferOffset(offsetX, offsetY);
      }
   }
}
