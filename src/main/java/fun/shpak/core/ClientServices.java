package fun.shpak.core;
import fun.shpak.friend.*;

import fun.shpak.core.Shpak;
import fun.shpak.command.CommandManager;
import fun.shpak.config.ConfigManager;
import fun.shpak.event.EventManager;
import fun.shpak.manager.PlayerPacketStateTracker;
import fun.shpak.friend.FriendStorage;
import fun.shpak.lang.LanguageManager;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.manager.ServerTickRateTracker;
import fun.shpak.macro.MacroManager;
import fun.shpak.rpc.DiscordRPC;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.AutoSwapQueueController;
import fun.shpak.util.math.CombatVectorHelper;
import fun.shpak.manager.rotation.RotationController;
import fun.shpak.util.player.ItemActionExecutor;
import fun.shpak.util.player.InventoryButtonOverlay;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.manager.StaffStorage;
import fun.shpak.util.system.PhrasesManager;
import fun.shpak.util.system.WaypointStorageManager;

public class ClientServices implements IMinecraft {
   public void initializeServices() {
      Shpak client = Shpak.INSTANCE;
      client.languageManager = new LanguageManager();
      client.serverTickRateTracker = new fun.shpak.manager.ServerTickRateTracker();
      EventManager.register(client.serverTickRateTracker);
      client.freeLookController = new fun.shpak.manager.rotation.FreeLookController();
      client.rotationController = new fun.shpak.manager.rotation.RotationController();
      client.playerPacketState = new fun.shpak.manager.PlayerPacketStateTracker();
      EventManager.register(client.playerPacketState);
      EventManager.register(AutoSwapQueueController.INSTANCE);
      EventManager.register(ItemUsageManager.INSTANCE);
      EventManager.register(fun.shpak.util.player.ItemActionExecutor.INSTANCE);
      EventManager.register(CombatVectorHelper.INSTANCE2);
      InventoryButtonOverlay.updateButtonPosition();
      client.friendStorage = new fun.shpak.friend.FriendStorage();
      client.macroManager = new fun.shpak.macro.MacroManager();
      client.staffStorage = new fun.shpak.manager.StaffStorage();
      client.waypointStorage = new WaypointStorageManager();
      fun.shpak.module.api.ModuleRegistry.INSTANCE.initModules();
      client.commandManager = new CommandManager();
      client.configManager = new ConfigManager();
   }

   public void initializeOptionalFeatures() {
      PhrasesManager.loadPhrases();
      Shpak.INSTANCE.discordRPC = new DiscordRPC().initialize();
   }
}
