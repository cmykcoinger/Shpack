package fun.shpak.manager;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.network.packet.c2s.common.CommonPongC2SPacket;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.common.ResourcePackStatusC2SPacket;
import net.minecraft.network.packet.c2s.common.ResourcePackStatusC2SPacket.Status;
import net.minecraft.network.packet.c2s.play.TeleportConfirmC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.OnGroundOnly;
import net.minecraft.network.packet.s2c.common.CommonPingS2CPacket;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.network.packet.s2c.common.KeepAliveS2CPacket;
import net.minecraft.network.packet.s2c.common.ResourcePackSendS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import java.util.Set;
import java.util.HashSet;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import io.netty.channel.ChannelHandler;
import java.lang.reflect.AnnotatedElement;
import net.minecraft.client.gui.screen.Screen;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.world.gen.heightprovider.TrapezoidHeightProvider;

import fun.shpak.mixin.IMinecraftClientAccessor;
import fun.shpak.manager.BotSessionManager.BotEntry;
import fun.shpak.util.system.ClientLogger;
import io.netty.channel.Channel;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.ServerInfo.ServerType;
import net.minecraft.client.session.Session;
import net.minecraft.client.session.Session.AccountType;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.Full;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class BotSessionManager {
   public static final List<fun.shpak.manager.BotSessionManager.BotEntry> bots = new CopyOnWriteArrayList<>();
   public static volatile boolean chatForwardingEnabled;
   public static volatile boolean connectionInProgress;

   public static void clearConnectionInProgress() {
      connectionInProgress = false;
   }

   public static void handleEntityPositionSync(ClientPlayerEntity player, EntityPositionSyncS2CPacket entityPositionSyncS2CPacket) {
      if (player != null && entityPositionSyncS2CPacket != null && entityPositionSyncS2CPacket.id() == player.getId() && entityPositionSyncS2CPacket.values() != null) {
         Vec3d position = entityPositionSyncS2CPacket.values().position();
         if (position != null) {
            float yaw = entityPositionSyncS2CPacket.values().yaw();
            float pitch = MathHelper.clamp(entityPositionSyncS2CPacket.values().pitch(), -90.0F, 90.0F);
            player.refreshPositionAndAngles(position.x, position.y, position.z, yaw, pitch);
            player.setYaw(yaw);
            player.setPitch(pitch);
            if (entityPositionSyncS2CPacket.values().deltaMovement() != null) {
               player.setVelocity(entityPositionSyncS2CPacket.values().deltaMovement());
            }

            player.setOnGround(entityPositionSyncS2CPacket.onGround());
         }
      }
   }

   public static boolean namesMatch(String text, String name) {
      return text != null && name != null && text.equalsIgnoreCase(name);
   }

   public static Object invokeNoArgMethod(Object object, String text) {
      if (object != null && text != null && !text.isBlank()) {
         try {
            Method classValue = object.getClass().getMethod(text);
            classValue.setAccessible(true);
            return classValue.invoke(object);
         } catch (Exception exception) {
            try {
               Method computedClassValue = object.getClass().getMethod("get" + Character.toUpperCase(text.charAt(0)) + text.substring(1));
               computedClassValue.setAccessible(true);
               return computedClassValue.invoke(object);
            } catch (Exception firstException) {
               try {
                  RecordComponent[] firstClassValue = object.getClass().getRecordComponents();
                  if (firstClassValue != null) {
                     for (RecordComponent recordComponent : firstClassValue) {
                        if (text.equals(recordComponent.getName())) {
                           return recordComponent.getAccessor().invoke(object);
                        }
                     }
                  }
               } catch (Exception secondException) {
               }

               try {
                  for (Field field : object.getClass().getDeclaredFields()) {
                     if (text.equalsIgnoreCase(field.getName())) {
                        field.setAccessible(true);
                        return field.get(object);
                     }
                  }
               } catch (Exception thirdException) {
               }

               ClientLogger.logError("Поле '" + text + "' не прочитано у пакета " + object.getClass().getSimpleName());
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static double readPacketCoordinate(Object object, String text, double amount) {
      return invokeNoArgMethod(object, text) instanceof Number number ? number.doubleValue() : amount;
   }

   public static void connectBotToServer(MinecraftClient minecraftClient, fun.shpak.manager.BotSessionManager.BotEntry botEntry, Session session, ServerInfo serverInfo) {
      try {
         connectionInProgress = false;
         if (botEntry != null && isBotEntryValid(botEntry)) {
            bots.remove(botEntry);
            return;
         }

         IMinecraftClientAccessor iminecraftClientAccessor = (IMinecraftClientAccessor)minecraftClient;
         iminecraftClientAccessor.setSession(session);
         setClientField(minecraftClient, ServerInfo.class, serverInfo);
      } catch (Exception exception) {
         ClientLogger.logWarn("Исходная сессия не восстановлена после сбоя подключения бота", exception);
      }
   }

   public static boolean hasPacketFlag(Object object, String text) {
      if (object instanceof Iterable iterable && text != null) {
         for (Object firstObject : iterable) {
            if (firstObject instanceof Enum enumValue && text.equals(enumValue.name())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void updateBots() {
      bots.removeIf(botEntry -> !isValidBot(botEntry));
   }

   public static boolean isConnectionInProgress() {
      return connectionInProgress;
   }

   public static boolean isChatForwardingEnabled() {
      return chatForwardingEnabled;
   }

   public static int disconnectBotsByName(String name, Text text) {
      if (name != null && !name.isBlank()) {
         int value = 0;

         for (fun.shpak.manager.BotSessionManager.BotEntry botEntry : new ArrayList<>(bots)) {
            if (namesMatch(botEntry.botName(), name)) {
               bots.remove(botEntry);
               value++;

               try {
                  if (botEntry.networkConnection() != null) {
                     botEntry.networkConnection().disconnect(text);
                  }
               } catch (Exception exception) {
                  ClientLogger.logError("Бот " + botEntry.botName() + " не отключён штатно", exception);
               }
            }
         }

         return value;
      } else {
         return 0;
      }
   }

   public static boolean hasSession(String name) {
      if (name != null && !name.isBlank()) {
         updateBots();
         MinecraftClient instance = MinecraftClient.getInstance();
         return instance.player != null && instance.world != null && name.equalsIgnoreCase(getCurrentUsername())
            ? true
            : bots.stream().filter(botEntry -> namesMatch(botEntry.botName(), name)).findFirst().map(inputBotEntry -> {
               if (!isValidBot(inputBotEntry)) {
                  bots.remove(inputBotEntry);
                  return false;
               }

               fun.shpak.manager.BotSessionManager.BotEntry computedBotEntry = getActiveBotEntry();
               if (!isBotEntryValid(inputBotEntry)) {
                  if (computedBotEntry != null && isBotEntryValid(computedBotEntry)) {
                     bots.remove(computedBotEntry);
                  }

                  return false;
               } else {
                  bots.remove(inputBotEntry);
                  return true;
               }
            }).orElse(false);
      } else {
         return false;
      }
   }

   public static List<String> getSessionNames(boolean enabled) {
      updateBots();
      LinkedHashSet linkedHashSet = new LinkedHashSet();
      if (enabled) {
         String text = getCurrentUsername();
         if (!text.isBlank()) {
            linkedHashSet.add(text);
         }
      }

      for (fun.shpak.manager.BotSessionManager.BotEntry botEntry : bots) {
         if (botEntry.botName() != null && !botEntry.botName().isBlank()) {
            linkedHashSet.add(botEntry.botName());
         }
      }

      return new ArrayList<>(linkedHashSet);
   }

   public static String getCurrentUsername() {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      return minecraftClient.getSession() == null ? "" : minecraftClient.getSession().getUsername();
   }

   public static boolean restoreSession(String text) {
      updateBots();
      String blank = text != null && !text.isBlank()
         ? text
         : (bots.isEmpty() ? "" : bots.get(bots.size() - 1).botName());
      return !blank.isBlank() && hasSession(blank);
   }

   public static List<fun.shpak.manager.BotSessionManager.BotEntry> getBots() {
      updateBots();
      return new ArrayList<>(bots);
   }

   public static boolean removeBotByName(String text) {
      return text != null && !text.isBlank() ? disconnectBotsByName(text, Text.literal("Removed")) > 0 : false;
   }

   public static void createBotConnection(String text, String inputText) {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getSession() != null && text != null && !text.isBlank() && inputText != null && !inputText.isBlank()) {
         Session session = instance.getSession();
         ServerInfo currentServerEntry = instance.getCurrentServerEntry();
         updateBots();
         disconnectBotsByName(text, Text.literal("Replaced"));
         fun.shpak.manager.BotSessionManager.BotEntry botEntry = getActiveBotEntry();
         ((IMinecraftClientAccessor)instance).setSession(createCustomSession(instance.getSession(), text));
         connectionInProgress = true;
         instance.execute(
            () -> {
               try {
                  ConnectScreen.connect(
                     new MultiplayerScreen(new TitleScreen()), instance, ServerAddress.parse(inputText), new ServerInfo(inputText, inputText, ServerType.OTHER), false, null
                  );
               } catch (Exception exception) {
                  ClientLogger.logWarn("Подключение бота не состоялось, сессия восстановлена", exception);
                  connectionInProgress = false;
                  connectBotToServer(instance, botEntry, session, currentServerEntry);
               }
            }
         );
      }
   }

   public static boolean restoreLastBotSession() {
      return restoreSession(null);
   }

   public static boolean toggleChatForwarding() {
      chatForwardingEnabled = ((((!chatForwardingEnabled ? 1 : 0)) & 1) != 0);
      return chatForwardingEnabled;
   }

   public static void sendChatToBots(String text) {
      for (fun.shpak.manager.BotSessionManager.BotEntry botEntry : bots) {
         if (isValidBot(botEntry)) {
            if (text.startsWith("/")) {
               botEntry.networkHandler().sendChatCommand(text.substring(1));
            } else {
               botEntry.networkHandler().sendChatMessage(text);
            }
         }
      }
   }

   public static boolean findBotPlayer(String inputName, String name) {
      updateBots();
      return bots.stream().filter(botEntry -> namesMatch(botEntry.botName(), inputName)).findFirst().map(inputBotEntry -> {
         if (!isValidBot(inputBotEntry)) {
            bots.remove(inputBotEntry);
            return false;
         }

         if (name.startsWith("/")) {
            inputBotEntry.networkHandler().sendChatCommand(name.substring(1));
         } else {
            inputBotEntry.networkHandler().sendChatMessage(name);
         }

         return true;
      }).orElse(false);
   }

   public static ServerInfo createCustomServerInfo(String text, String inputText) {
      String computedText = inputText == null ? "" : inputText;
      String firstText = text != null && !text.isBlank() ? text : computedText;
      return new ServerInfo(firstText, computedText, ServerType.OTHER);
   }

   public static void installBotPacketFilter(ClientPlayNetworkHandler networkHandler, String botName, ClientPlayerEntity player) {
      Channel connection = getConnectionChannel(networkHandler.getConnection());
      if (connection != null) {
         if (connection.pipeline().get("bot_filter") != null) {
            connection.pipeline().remove("bot_filter");
         }

         if (connection.pipeline().get("packet_handler") != null) {
            connection.pipeline().addBefore("packet_handler", "bot_filter", new fun.shpak.manager.BotSessionManager.BotChannelHandler(networkHandler, player, botName));
         }
      }
   }

   public static fun.shpak.manager.BotSessionManager.BotEntry getActiveBotEntry() {
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.getNetworkHandler() != null && instance.world != null && instance.player != null) {
         ClientPlayNetworkHandler networkHandler = instance.getNetworkHandler();
         installBotPacketFilter(networkHandler, instance.getSession().getUsername(), instance.player);
         fun.shpak.manager.BotSessionManager.BotEntry activeBotEntry = new fun.shpak.manager.BotSessionManager.BotEntry(
            instance.getSession().getUsername(),
            instance.getCurrentServerEntry() != null ? instance.getCurrentServerEntry().address : "",
            networkHandler.getConnection(),
            networkHandler,
            instance.world,
            instance.player,
            instance.interactionManager,
            instance.getSession(),
            instance.getCurrentServerEntry()
         );
         updateBotEntry(activeBotEntry);
         switchClientSession(instance);
         return activeBotEntry;
      } else {
         return null;
      }
   }

   public static Channel getConnectionChannel(ClientConnection clientConnection) {
      try {
         for (Field field : ClientConnection.class.getDeclaredFields()) {
            if (Channel.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               return (Channel)field.get(clientConnection);
            }
         }
      } catch (Exception exception) {
         ClientLogger.logError("Канал соединения не найден, пакеты бота не перехватываются", exception);
      }

      return null;
   }

   public static boolean isChatLikePacketName(String text) {
      return text.contains("Chat") || text.contains("Message") || text.contains("Title") || text.contains("Overlay");
   }

   public static void updateBotEntry(fun.shpak.manager.BotSessionManager.BotEntry botEntry) {
      disconnectBotsByName(botEntry.botName(), Text.literal("Replaced"));
      bots.add(botEntry);
   }

   public static void handlePlayerPositionLook(ClientPlayerEntity player, PlayerPositionLookS2CPacket playerPositionLookS2CPacket) {
      if (player != null && playerPositionLookS2CPacket != null) {
         double x = readPacketCoordinate(playerPositionLookS2CPacket, "x", player.getX());
         double y = readPacketCoordinate(playerPositionLookS2CPacket, "y", player.getY());
         double z = readPacketCoordinate(playerPositionLookS2CPacket, "z", player.getZ());
         float yaw = (float)readPacketCoordinate(playerPositionLookS2CPacket, "yaw", player.getYaw());
         float value = (float)readPacketCoordinate(playerPositionLookS2CPacket, "pitch", player.getPitch());
         Object object = invokeNoArgMethod(playerPositionLookS2CPacket, "change");
         if (object == null) {
            object = invokeNoArgMethod(playerPositionLookS2CPacket, "flags");
         }

         if (hasPacketFlag(object, "X")) {
            x += player.getX();
         }

         if (hasPacketFlag(object, "Y")) {
            y += player.getY();
         }

         if (hasPacketFlag(object, "Z")) {
            z += player.getZ();
         }

         if (hasPacketFlag(object, "Y_ROT")) {
            yaw += player.getYaw();
         }

         if (hasPacketFlag(object, "X_ROT")) {
            value += player.getPitch();
         }

         value = MathHelper.clamp(value, -90.0F, 90.0F);
         player.refreshPositionAndAngles(x, y, z, yaw, value);
         player.setYaw(yaw);
         player.setPitch(value);
      }
   }

   public static void switchClientSession(MinecraftClient minecraftClient) {
      IMinecraftClientAccessor iMinecraftClientAccessor = (IMinecraftClientAccessor)minecraftClient;
      setClientField(minecraftClient, ClientPlayNetworkHandler.class, null);
      iMinecraftClientAccessor.setItemUseCooldown(0);
      minecraftClient.world = null;
      minecraftClient.player = null;
      minecraftClient.cameraEntity = null;
      minecraftClient.interactionManager = null;
      if (minecraftClient.worldRenderer != null) {
         minecraftClient.worldRenderer.setWorld(null);
      }
   }

   public static boolean isValidBot(fun.shpak.manager.BotSessionManager.BotEntry botEntry) {
      if (botEntry == null || botEntry.botName() == null || botEntry.botName().isBlank()) {
         return false;
      }

      if (botEntry.networkConnection() != null && botEntry.networkHandler() != null && botEntry.world() != null && botEntry.botPlayer() != null) {
         if (botEntry.botPlayer().networkHandler != botEntry.networkHandler()) {
            return false;
         }

         Channel channel = getConnectionChannel(botEntry.networkConnection());
         return channel == null || channel.isOpen();
      } else {
         return false;
      }
   }

   public static boolean isBotEntryValid(fun.shpak.manager.BotSessionManager.BotEntry botEntry) {
      if (!isValidBot(botEntry)) {
         return false;
      }

      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      IMinecraftClientAccessor iMinecraftClientAccessor = (IMinecraftClientAccessor)minecraftClient;
      Channel channel = getConnectionChannel(botEntry.networkConnection());
      if (channel != null && channel.pipeline().get("bot_filter") != null) {
         channel.pipeline().remove("bot_filter");
      }

      try {
         setClientField(minecraftClient, ClientPlayNetworkHandler.class, botEntry.networkHandler());
         iMinecraftClientAccessor.setSession(botEntry.session() != null ? botEntry.session() : createCustomSession(minecraftClient.getSession(), botEntry.botName()));
         setClientField(
            minecraftClient, ServerInfo.class, botEntry.serverInfo() != null ? botEntry.serverInfo() : createCustomServerInfo(botEntry.botName(), botEntry.serverAddress())
         );
         iMinecraftClientAccessor.setItemUseCooldown(0);
         minecraftClient.world = botEntry.world();
         minecraftClient.player = botEntry.botPlayer();
         minecraftClient.cameraEntity = botEntry.botPlayer();
         minecraftClient.interactionManager = botEntry.interactionManager();
         if (minecraftClient.worldRenderer != null) {
            minecraftClient.worldRenderer.setWorld(botEntry.world());
         }

         botEntry.networkHandler()
            .sendPacket(
               new Full(
                  botEntry.botPlayer().getX(),
                  botEntry.botPlayer().getY(),
                  botEntry.botPlayer().getZ(),
                  botEntry.botPlayer().getYaw(),
                  botEntry.botPlayer().getPitch(),
                  botEntry.botPlayer().isOnGround(),
                  botEntry.botPlayer().horizontalCollision
               )
            );
         minecraftClient.setScreen(null);
         return true;
      } catch (Exception exception) {
         ClientLogger.logError("Переключение на бота не удалось", exception);
         return false;
      }
   }

   public static Session createCustomSession(Session session, String text) {
      try {
         Constructor declaredConstructor = Session.class.getDeclaredConstructor(String.class, UUID.class, String.class, Optional.class, Optional.class, AccountType.class);
         declaredConstructor.setAccessible(true);
         return (Session)declaredConstructor.newInstance(
            text, UUID.randomUUID(), session == null ? "" : session.getAccessToken(), Optional.empty(), Optional.empty(), AccountType.MOJANG
         );
      } catch (Exception exception) {
         throw new RuntimeException(exception);
      }
   }

   public static void setBotsSprinting(boolean aimSolverActive) {
      for (fun.shpak.manager.BotSessionManager.BotEntry botEntry : bots) {
         if (isValidBot(botEntry)) {
            if (aimSolverActive) {
               botEntry.networkHandler().sendPacket(new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, botEntry.botPlayer().getYaw(), botEntry.botPlayer().getPitch()));
            } else {
               botEntry.networkHandler().sendPacket(new HandSwingC2SPacket(Hand.MAIN_HAND));
            }
         }
      }
   }

   public static void setClientField(MinecraftClient client, Class<?> type, Object object) {
      try {
         for (Field field : MinecraftClient.class.getDeclaredFields()) {
            if (field.getType() == type) {
               field.setAccessible(true);
               field.set(client, object);
               return;
            }
         }
      } catch (Exception exception) {
         ClientLogger.logError("Поле " + type.getSimpleName() + " в MinecraftClient не подменено", exception);
      }
   }

    public static final class BotEntry {
      public final String botName;
      public final String serverAddress;
      public final ClientConnection networkConnection;
      public final ClientPlayNetworkHandler networkHandler;
      public final ClientWorld world;
      public final ClientPlayerEntity botPlayer;
      public final ClientPlayerInteractionManager interactionManager;
      public final Session session;
      public final ServerInfo serverInfo;

      public BotEntry(
         String inputBotName,
         String text,
         ClientConnection inputNetworkConnection,
         ClientPlayNetworkHandler inputNetworkHandler,
         ClientWorld world,
         ClientPlayerEntity inputBotPlayer,
         ClientPlayerInteractionManager inputInteractionManager,
         Session session,
         ServerInfo serverInfo
      ) {
         this.botName = inputBotName;
         this.serverAddress = text;
         this.networkConnection = inputNetworkConnection;
         this.networkHandler = inputNetworkHandler;
         this.world = world;
         this.botPlayer = inputBotPlayer;
         this.interactionManager = inputInteractionManager;
         this.session = session;
         this.serverInfo = serverInfo;
      }

      public String botName() {
         return this.botName;
      }

      public String serverAddress() {
         return this.serverAddress;
      }

      public ClientConnection networkConnection() {
         return this.networkConnection;
      }

      public ClientPlayNetworkHandler networkHandler() {
         return this.networkHandler;
      }

      public ClientWorld world() {
         return this.world;
      }

      public ClientPlayerEntity botPlayer() {
         return this.botPlayer;
      }

      public ClientPlayerInteractionManager interactionManager() {
         return this.interactionManager;
      }

      public Session session() {
         return this.session;
      }

      public ServerInfo serverInfo() {
         return this.serverInfo;
      }
   }

    public static class BotChannelHandler extends ChannelInboundHandlerAdapter {
        private final ClientPlayNetworkHandler networkHandler;
        private final ClientPlayerEntity player;
        private final String botName;

        public BotChannelHandler(ClientPlayNetworkHandler networkHandler, ClientPlayerEntity player, String botName) {
            this.networkHandler = networkHandler;
            this.player = player;
            this.botName = botName;
        }

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
            if (msg instanceof Packet<?> packet) {
                if (packet instanceof PlayerPositionLookS2CPacket posLook) {
                    fun.shpak.manager.BotSessionManager.handlePlayerPositionLook(this.player, posLook);
                } else if (packet instanceof EntityPositionSyncS2CPacket posSync) {
                    fun.shpak.manager.BotSessionManager.handleEntityPositionSync(this.player, posSync);
                }
                if (chatForwardingEnabled && fun.shpak.manager.BotSessionManager.isChatLikePacketName(packet.getClass().getSimpleName())) {
                    return;
                }
            }
            super.channelRead(ctx, msg);
        }
    }
}
