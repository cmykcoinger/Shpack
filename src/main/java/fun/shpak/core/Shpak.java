package fun.shpak.core;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.lwjgl.glfw.GLFW;

import fun.shpak.command.CommandManager;
import fun.shpak.config.ConfigManager;
import fun.shpak.manager.PlayerPacketStateTracker;
import fun.shpak.core.ClientServices;
import fun.shpak.friend.FriendStorage;
import fun.shpak.lang.LanguageManager;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.manager.ServerTickRateTracker;
import fun.shpak.module.api.Module;
import fun.shpak.macro.MacroManager;
import fun.shpak.rpc.DiscordRPC;
import fun.shpak.util.IMinecraft;
import fun.shpak.manager.rotation.RotationController;
import fun.shpak.util.render.DraggableElement;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.manager.StaffStorage;
import fun.shpak.util.system.InterfaceElementRegistry;
import fun.shpak.core.UserProfile;
import fun.shpak.util.system.WaypointStorageManager;
import java.io.File;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;

public enum Shpak implements ModInitializer, IMinecraft {
   INSTANCE;

   public static double lastFrameTime = 0.0;
   public static double deltaTime = 0.0;
   public fun.shpak.core.ClientServices clientServices;
   public fun.shpak.manager.ServerTickRateTracker serverTickRateTracker;
   public fun.shpak.manager.PlayerPacketStateTracker playerPacketState;
   public fun.shpak.manager.rotation.RotationController rotationController;
   public fun.shpak.manager.rotation.FreeLookController freeLookController;
   public CommandManager commandManager;
   public LanguageManager languageManager;
   public ConfigManager configManager;
   public fun.shpak.friend.FriendStorage friendStorage;
   public fun.shpak.macro.MacroManager macroManager;
   public fun.shpak.manager.StaffStorage staffStorage;
   public WaypointStorageManager waypointStorage;
   public DiscordRPC discordRPC;
   public fun.shpak.core.UserProfile userProfile;
   public File mainDir;
   public File configsDir;
   public File abitemsDir;

   public void onInitialize() {
      this.userProfile = fun.shpak.core.UserProfile.fromMinecraftSession();
      this.clientServices = new fun.shpak.core.ClientServices();
      this.initializeClient();
      WorldRenderEvents.START.register(Shpak::updateFrameTiming);
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> this.shutdown());
      ClientLogger.logInfo("cracked by t.me/readysrs initialized: {} modules, standalone Java initialization", fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().size());
   }

   public void createDirs(File... fileArray) {
      for (File file : fileArray) {
         file.mkdirs();
      }
   }

   public void shutdown() {
      try {
         if (this.configManager != null) if (this.configManager != null) this.configManager.saveConfig();
      } catch (Exception exception) {
         ClientLogger.logWarn("Конфиг не сохранён при выходе из игры", exception);
      }

      if (this.discordRPC != null) {
         this.discordRPC.shutdown();
      }
   }

   public void setUserProfile(fun.shpak.core.UserProfile inputUserProfile) {
      this.userProfile = inputUserProfile == null ? fun.shpak.core.UserProfile.fromMinecraftSession() : inputUserProfile;
   }

   private void initializeClient() {
      this.mainDir = FabricLoader.getInstance().getGameDir().resolve("shpak").toFile();
      this.configsDir = new File(this.mainDir, "configs");
      this.abitemsDir = new File(this.mainDir, "abitems");
      this.createDirs(this.mainDir, this.configsDir, this.abitemsDir);
      this.clientServices.initializeServices();
      this.clientServices.initializeOptionalFeatures();
   }

   public static DraggableElement registerComponent(Module module, String inputName, float inputX, float speed) {
      InterfaceElementRegistry.draggableElementMap.put(inputName, new DraggableElement(module, inputName, inputX, speed));
      return InterfaceElementRegistry.draggableElementMap.get(inputName);
   }

   public fun.shpak.core.UserProfile getUserProfile() {
      return this.userProfile;
   }

   // Restored complete synthetic method from recovered dump bytecode.
   public static void updateFrameTiming(WorldRenderContext worldRenderContext) {
      double computedLastFrameTime = GLFW.glfwGetTime();
      deltaTime = computedLastFrameTime - lastFrameTime;
      lastFrameTime = computedLastFrameTime;
      deltaTime = IMinecraft.mc.isPaused() ? 0.0 : Math.min(0.05, deltaTime);
   }
}
