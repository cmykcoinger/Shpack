package fun.shpak.util.render;

import lombok.Generated;

public class ScaledMousePosition {
   public int x;
   public int y;

   public ScaledMousePosition(int inputX, int inputY) {
      this.x = inputX;
      this.y = inputY;
   }

   @Generated
   public int getX() {
      return this.x;
   }

   @Generated
   public int getY() {
      return this.y;
   }
}
