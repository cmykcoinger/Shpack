package fun.shpak.module.api;
import fun.shpak.util.*;

import fun.shpak.module.api.Module;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.system.ClientLogger;
import java.util.Comparator;

public class ModuleRegistry {
   public static final fun.shpak.module.api.ModuleRegistry INSTANCE = new fun.shpak.module.api.ModuleRegistry();
   public final ObjectArrayList<Module> modules = new ObjectArrayList();

   public ObjectArrayList<Module> getModules() {
      return this.modules;
   }

   public void initModules() {
      if (!this.modules.isEmpty()) return;
      this.modules.addAll(ModuleCategoryRegistry.MODULES);
      this.modules.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
      ClientLogger.logInfo("Loaded {} modules", this.modules.size());
   }
}
