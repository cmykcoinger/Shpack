package fun.shpak.util.render;

public class ScissorState implements Cloneable {
   public boolean enabled;
   public int offsetX;
   public int offsetY;
   public int x;
   public int y;
   public int width;
   public int height;

   public fun.shpak.util.render.ScissorState copy() {
      try {
         return (fun.shpak.util.render.ScissorState)super.clone();
      } catch (CloneNotSupportedException exception) {
         throw new AssertionError(exception);
      }
   }
   @Override
   public Object clone() throws CloneNotSupportedException {
      return this.copy();
   }
}
