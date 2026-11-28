package fun.shpak.setting;

import fun.shpak.core.Shpak;
import fun.shpak.util.IMinecraft;
import java.awt.Color;
import java.util.function.Supplier;

public abstract class Setting implements IMinecraft {
   public final String name;
   public Supplier<Boolean> visibility = () -> true;
   public Color color = Color.WHITE;

   public Setting(String inputName) {
      this.name = inputName;
   }

   public Boolean isVisible() {
      return this.visibility.get();
   }

   public String getLocalizedName() {
      return Shpak.INSTANCE.languageManager == null ? this.name : Shpak.INSTANCE.languageManager.translate(this.name);
   }

   public Color getColor() {
      return this.color;
   }

   public String getName() {
      return this.name;
   }
}
