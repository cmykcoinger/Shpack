package fun.shpak.module.render;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;

public class NoVignetteModule extends Module {
   public static final NoVignetteModule INSTANCE = new NoVignetteModule();

   public NoVignetteModule() {
      super("NoVignette", "Убирает затемнения на краях экрана", Category.RENDER);
   }
}
