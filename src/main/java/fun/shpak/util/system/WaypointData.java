package fun.shpak.util.system;

import com.google.gson.annotations.SerializedName;

public final class WaypointData {

   @SerializedName("name")
   public final String name;
   public final double x;
   public final double y;
   public final double z;
   @SerializedName("dimensionKey")
   public final String dimensionKey;

   public WaypointData(String name, double x, double y, double z, String dimensionKey) {
      this.name = validateName(name);
      validateCoordinate(x);
      validateCoordinate(y);
      validateCoordinate(z);
      this.x = x;
      this.y = y;
      this.z = z;
      this.dimensionKey = dimensionKey;
   }

   public WaypointData(String name, double x, double y, double z) {
      this(name, x, y, z, null);
   }

   public static void validateCoordinate(double amount) {
      if (!Double.isFinite(amount) || Math.abs(amount) > 3.0E7) {
         throw new IllegalArgumentException("Координаты должны быть числами от -30000000 до 30000000.");
      }
   }

   public static String formatCoordinate(double amount) {
      return amount == Math.rint(amount) ? Long.toString((long)amount) : Double.toString(amount);
   }

   public WaypointData withName(String inputName) {
      return new WaypointData(inputName, this.x, this.y, this.z, this.dimensionKey);
   }

   public String getDimensionKey() {
      return this.dimensionKey;
   }

   public String getFormattedCoords() {
      return formatCoordinate(this.x) + ", " + formatCoordinate(this.y) + ", " + formatCoordinate(this.z);
   }

   public static String validateName(String inputText) {
      if (inputText != null && !inputText.isBlank()) {
         if (inputText.codePoints().anyMatch(index -> Character.isISOControl(index) || index == 167)) {
            throw new IllegalArgumentException("Название содержит недопустимые символы.");
         } else {
            String result = inputText.trim().replaceAll("\\s+", " ");
            if (result.codePointCount(0, result.length()) > 48) {
               throw new IllegalArgumentException("Название метки — не длиннее 48 символов.");
            } else {
               return result;
            }
         }
      } else {
         throw new IllegalArgumentException("Название метки не может быть пустым.");
      }
   }

   public String getName() {
      return this.name;
   }

   public double getX() {
      return this.x;
   }

   public double getZ() {
      return this.z;
   }

   public double getY() {
      return this.y;
   }
}
