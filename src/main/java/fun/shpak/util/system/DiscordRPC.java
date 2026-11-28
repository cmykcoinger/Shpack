package fun.shpak.util.system;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Windows Discord IPC, without JNA or a bundled native library. */
public final class DiscordRPC {
   public static final DiscordRPC INSTANCE = new DiscordRPC();
   private final Object writeLock = new Object();
   private volatile RandomAccessFile connection;
   private volatile String applicationId;
   private volatile boolean ready;
   private volatile long retryAfter;

   public synchronized void Discord_Initialize(String applicationId, DiscordEventHandlers handlers, boolean autoRegister, String steamId) {
      Discord_Shutdown();
      if (applicationId == null || !applicationId.matches("[0-9]{17,20}")) {
         throw new IllegalArgumentException("A Discord application ID is required for Rich Presence");
      }
      this.applicationId = applicationId;
      Discord_UpdateConnection();
   }

   public synchronized void Discord_UpdateConnection() {
      if (applicationId == null || connection != null || System.nanoTime() < retryAfter) return;
      retryAfter = System.nanoTime() + 15_000_000_000L;
      if (!System.getProperty("os.name").startsWith("Windows")) return;
      for (int index = 0; index < 10; index++) {
         try {
            RandomAccessFile pipe = new RandomAccessFile("\\\\?\\pipe\\discord-ipc-" + index, "rw");
            connection = pipe;
            JsonObject handshake = new JsonObject();
            handshake.addProperty("v", 1);
            handshake.addProperty("client_id", applicationId);
            send(pipe, 0, handshake.toString().getBytes(StandardCharsets.UTF_8));
            Thread reader = new Thread(() -> readFrames(pipe), "Discord-IPC");
            reader.setDaemon(true);
            reader.start();
            return;
         } catch (IOException failure) {
            closeConnection(connection);
         }
      }
   }

   public void Discord_RunCallbacks() {
      Discord_UpdateConnection();
   }

   public void Discord_UpdatePresence(DiscordRichPresence presence) {
      Discord_UpdateConnection();
      if (!ready) return;
      JsonObject activity = new JsonObject();
      put(activity, "details", presence.details);
      put(activity, "state", presence.state);
      JsonObject timestamps = new JsonObject();
      if (presence.startTimestamp > 0) timestamps.addProperty("start", presence.startTimestamp);
      if (presence.endTimestamp > 0) timestamps.addProperty("end", presence.endTimestamp);
      if (!timestamps.isEmpty()) activity.add("timestamps", timestamps);
      JsonObject assets = new JsonObject();
      put(assets, "large_image", presence.largeImageKey);
      put(assets, "large_text", presence.largeImageText);
      put(assets, "small_image", presence.smallImageKey);
      put(assets, "small_text", presence.smallImageText);
      if (!assets.isEmpty()) activity.add("assets", assets);
      JsonArray buttons = new JsonArray();
      addButton(buttons, presence.button_label_1, presence.button_url_1);
      addButton(buttons, presence.button_label_2, presence.button_url_2);
      if (!buttons.isEmpty()) activity.add("buttons", buttons);
      if (presence.partyId != null) {
         JsonObject party = new JsonObject();
         put(party, "id", presence.partyId);
         if (presence.partyMax > 0) {
            JsonArray size = new JsonArray();
            size.add(presence.partySize);
            size.add(presence.partyMax);
            party.add("size", size);
         }
         activity.add("party", party);
      }
      JsonObject secrets = new JsonObject();
      put(secrets, "join", presence.joinSecret);
      put(secrets, "spectate", presence.spectateSecret);
      put(secrets, "match", presence.matchSecret);
      if (!secrets.isEmpty()) activity.add("secrets", secrets);
      setActivity(activity);
   }

   public void Discord_ClearPresence() {
      if (ready) setActivity(null);
   }

   private void setActivity(JsonObject activity) {
      JsonObject args = new JsonObject();
      args.addProperty("pid", ProcessHandle.current().pid());
      args.add("activity", activity);
      JsonObject command = new JsonObject();
      command.addProperty("cmd", "SET_ACTIVITY");
      command.addProperty("nonce", UUID.randomUUID().toString());
      command.add("args", args);
      RandomAccessFile pipe = connection;
      if (pipe == null) return;
      try {
         send(pipe, 1, command.toString().getBytes(StandardCharsets.UTF_8));
      } catch (IOException failure) {
         closeConnection(pipe);
      }
   }

   private void readFrames(RandomAccessFile pipe) {
      try {
         while (connection == pipe) {
            int opcode = Integer.reverseBytes(pipe.readInt());
            int length = Integer.reverseBytes(pipe.readInt());
            if (length < 0 || length > 1_048_576) throw new IOException("Invalid Discord IPC frame length");
            byte[] payload = new byte[length];
            pipe.readFully(payload);
            if (opcode == 2) break;
            if (opcode == 3) {
               send(pipe, 4, payload);
            } else if (opcode == 1) {
               JsonObject event = JsonParser.parseString(new String(payload, StandardCharsets.UTF_8)).getAsJsonObject();
               if (event.has("evt") && !event.get("evt").isJsonNull()) {
                  String type = event.get("evt").getAsString();
                  if ("READY".equals(type)) ready = true;
                  if ("ERROR".equals(type)) ClientLogger.logError("Discord RPC rejected a request: " + event.get("data"));
               }
            }
         }
      } catch (IOException | RuntimeException failure) {
         // Discord may close while the game is running; updates reconnect it.
      } finally {
         closeConnection(pipe);
      }
   }

   private void send(RandomAccessFile pipe, int opcode, byte[] payload) throws IOException {
      synchronized (writeLock) {
         if (connection != pipe) throw new IOException("Discord is not connected");
         pipe.writeInt(Integer.reverseBytes(opcode));
         pipe.writeInt(Integer.reverseBytes(payload.length));
         pipe.write(payload);
      }
   }

   public synchronized void Discord_Shutdown() {
      applicationId = null;
      closeConnection(connection);
      retryAfter = 0;
   }

   private synchronized void closeConnection(RandomAccessFile expected) {
      if (expected == null || connection != expected) return;
      connection = null;
      ready = false;
      try { expected.close(); } catch (IOException failure) { ClientLogger.logWarn("Could not close Discord IPC", failure); }
   }

   private static void put(JsonObject object, String key, String value) {
      if (value != null && !value.isEmpty()) object.addProperty(key, value);
   }

   private static void addButton(JsonArray buttons, String label, String url) {
      if (label == null || label.isBlank() || url == null || !url.matches("https?://.+")) return;
      JsonObject button = new JsonObject();
      button.addProperty("label", label);
      button.addProperty("url", url);
      buttons.add(button);
   }
}
