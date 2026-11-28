package fun.shpak.util.math;
import fun.shpak.util.system.*;

public class RectangleHitTest {
   public static boolean containsIntegerMouse(float inputAmount, float speed, float dist, float amount, int count, int count2) {
      return count >= inputAmount && count2 >= speed && count < inputAmount + dist && count2 < speed + amount;
   }

   public static boolean isPointInsideRect(int count, int count2, int count3, int index, int inputIndex, int firstIndex) {
      return count >= count3 && count <= count3 + inputIndex && count2 >= index && count2 <= index + firstIndex;
   }

   public static boolean isMouseOverFloatRect(double firstAmount, double delta, float inputAmount, float speed, float dist, float amount) {
      return firstAmount >= inputAmount && firstAmount <= inputAmount + dist && delta >= speed && delta <= speed + amount;
   }

   public static boolean isCoordsInsideBounds(float inputAmount, float speed, float dist, float amount, double firstAmount, double delta) {
      return firstAmount >= inputAmount && delta >= speed && firstAmount < inputAmount + dist && delta < speed + amount;
   }

   public static boolean isMouseOverIntRect(double amount, double delta, int count, int count2, int count3, int index) {
      return amount >= count && amount <= count + count3 && delta >= count2 && delta <= count2 + index;
   }

   public static boolean isPointInsideDoubleRect(double thirdAmount, double delta, double amount, double inputAmount, double firstAmount, double secondAmount) {
      return thirdAmount > amount && thirdAmount < amount + firstAmount && delta > inputAmount && delta < inputAmount + secondAmount;
   }
}
