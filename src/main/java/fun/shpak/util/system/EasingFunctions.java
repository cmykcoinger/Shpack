package fun.shpak.util.system;

public final class EasingFunctions {

   public static final double ELASTIC_PHASE = Math.PI * 2.0 / 3.0;
   public static final double ELASTIC_IN_OUT_PHASE = Math.PI * 4.0 / 9.0;
   public static final EasingFunction linear = amount -> amount;
   public static final EasingFunction easeInQuad = powerInInt(2);
   public static final EasingFunction easeOutQuad = powerOutInt(2);
   public static final EasingFunction easeInOutQuad = powerInOut(2.0);
   public static final EasingFunction easeInCubic = powerInInt(3);
   public static final EasingFunction easeOutCubic = powerOutInt(3);
   public static final EasingFunction easeInOutCubic = powerInOut(3.0);
   public static final EasingFunction easeInQuart = powerInInt(4);
   public static final EasingFunction easeOutQuart = powerOutInt(4);
   public static final EasingFunction easeInOutQuart = powerInOut(4.0);
   public static final EasingFunction easeInQuint = powerInInt(5);
   public static final EasingFunction easeOutQuint = powerOutInt(5);
   public static final EasingFunction easeInOutQuint = powerInOut(5.0);
   public static final EasingFunction easeInSine = inputAmount -> 1.0 - Math.cos(inputAmount * Math.PI / 2.0);
   public static final EasingFunction easeOutSine = firstAmount -> Math.sin(firstAmount * Math.PI / 2.0);
   public static final EasingFunction easeInOutSine = secondAmount -> -(Math.cos(Math.PI * secondAmount) - 1.0) / 2.0;
   public static final EasingFunction easeInCirc = thirdAmount -> 1.0 - Math.sqrt(1.0 - Math.pow(thirdAmount, 2.0));
   public static final EasingFunction easeOutCirc = fourthAmount -> Math.sqrt(1.0 - Math.pow(fourthAmount - 1.0, 2.0));
   public static final EasingFunction easeInOutCirc = fifthAmount -> fifthAmount < 0.5
      ? (1.0 - Math.sqrt(1.0 - Math.pow(2.0 * fifthAmount, 2.0))) / 2.0
      : (Math.sqrt(1.0 - Math.pow(-2.0 * fifthAmount + 2.0, 2.0)) + 1.0) / 2.0;
   public static final EasingFunction easeInElastic = sixthAmount -> sixthAmount != 0.0 && sixthAmount != 1.0
      ? Math.pow(-2.0, 10.0 * sixthAmount - 10.0) * Math.sin((sixthAmount * 10.0 - 10.75) * (Math.PI * 2.0 / 3.0))
      : sixthAmount;
   public static final EasingFunction easeOutElastic = seventhAmount -> seventhAmount != 0.0 && seventhAmount != 1.0
      ? Math.pow(2.0, -10.0 * seventhAmount) * Math.sin((seventhAmount * 10.0 - 0.75) * (Math.PI * 2.0 / 3.0)) + 1.0
      : seventhAmount;
   public static final EasingFunction easeInOutElastic = eighthAmount -> {
      if (eighthAmount != 0.0 && eighthAmount != 1.0) {
         return eighthAmount < 0.5
            ? -(Math.pow(2.0, 20.0 * eighthAmount - 10.0) * Math.sin((20.0 * eighthAmount - 11.125) * (Math.PI * 4.0 / 9.0))) / 2.0
            : Math.pow(2.0, -20.0 * eighthAmount + 10.0) * Math.sin((20.0 * eighthAmount - 11.125) * (Math.PI * 4.0 / 9.0)) / 2.0 + 1.0;
      } else {
         return eighthAmount;
      }
   };
   public static final EasingFunction easeInExpo = ninthAmount -> ninthAmount != 0.0 ? Math.pow(2.0, 10.0 * ninthAmount - 10.0) : ninthAmount;
   public static final EasingFunction easeOutExpo = tenthAmount -> tenthAmount != 1.0 ? 1.0 - Math.pow(2.0, -10.0 * tenthAmount) : tenthAmount;
   public static final EasingFunction easeInOutExpo = eleventhAmount -> {
      if (eleventhAmount != 0.0 && eleventhAmount != 1.0) {
         return eleventhAmount < 0.5 ? Math.pow(2.0, 20.0 * eleventhAmount - 10.0) / 2.0 : (2.0 - Math.pow(2.0, -20.0 * eleventhAmount + 10.0)) / 2.0;
      } else {
         return eleventhAmount;
      }
   };
   public static final EasingFunction easeInBack = twelfthAmount -> 2.70158 * Math.pow(twelfthAmount, 3.0) - 1.70158 * Math.pow(twelfthAmount, 2.0);
   public static final EasingFunction easeOutBack = thirteenthAmount -> 1.0 + 2.70158 * Math.pow(thirteenthAmount - 1.0, 3.0) + 1.70158 * Math.pow(thirteenthAmount - 1.0, 2.0);
   public static final EasingFunction easeOutBackAlt = fourteenthAmount -> 1.0 + 2.70158 * Math.pow(fourteenthAmount - 1.0, 3.0) + 1.70158 * Math.pow(fourteenthAmount - 1.0, 2.0);
   public static final EasingFunction easeInOutBack = fifteenthAmount -> fifteenthAmount < 0.5
      ? Math.pow(2.0 * fifteenthAmount, 2.0) * (7.189819 * fifteenthAmount - 2.5949095) / 2.0
      : (Math.pow(2.0 * fifteenthAmount - 2.0, 2.0) * (3.5949095 * (fifteenthAmount * 2.0 - 2.0) + 2.5949095) + 2.0) / 2.0;
   public static final EasingFunction easeOutBounce = sixteenthAmount -> {
      double computedAmount = 7.5625;
      double seventeenthAmount = 2.75;
      if (sixteenthAmount < 1.0 / seventeenthAmount) {
         return computedAmount * Math.pow(sixteenthAmount, 2.0);
      } else if (sixteenthAmount < 2.0 / seventeenthAmount) {
         return computedAmount * Math.pow(sixteenthAmount - 1.5 / seventeenthAmount, 2.0) + 0.75;
      } else {
         return sixteenthAmount < 2.5 / seventeenthAmount ? computedAmount * Math.pow(sixteenthAmount - 2.25 / seventeenthAmount, 2.0) + 0.9375 : computedAmount * Math.pow(sixteenthAmount - 2.625 / seventeenthAmount, 2.0) + 0.984375;
      }
   };
   public static final EasingFunction easeInBounce = eighteenthAmount -> 1.0 - easeOutBounce.ease(1.0 - eighteenthAmount);
   public static final EasingFunction easeInOutBounce = nineteenthAmount -> nineteenthAmount < 0.5
      ? (1.0 - easeOutBounce.ease(1.0 - 2.0 * nineteenthAmount)) / 2.0
      : (1.0 + easeOutBounce.ease(2.0 * nineteenthAmount - 1.0)) / 2.0;

   public EasingFunctions() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static EasingFunction powerOutInt(int index) {
      return powerOut(index);
   }

   public static EasingFunction powerInInt(int index) {
      return powerIn(index);
   }

   public static EasingFunction powerIn(double amount) {
      return inputAmount -> Math.pow(inputAmount, amount);
   }

   public static EasingFunction powerOut(double amount) {
      return inputAmount -> 1.0 - Math.pow(1.0 - inputAmount, amount);
   }

   public static EasingFunction powerInOut(double amount) {
      return inputAmount -> inputAmount < 0.5 ? Math.pow(2.0, amount - 1.0) * Math.pow(inputAmount, amount) : 1.0 - Math.pow(-2.0 * inputAmount + 2.0, amount) / 2.0;
   }
}
