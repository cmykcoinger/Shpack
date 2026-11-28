package fun.shpak.util.system;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventRender3D;
import fun.shpak.event.OverlayRenderEvent;
import fun.shpak.util.system.WaypointStorageManager.IORunnable;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.WaypointRenderer;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.Supplier;

public class WaypointStorageManager implements IMinecraft {
   public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public final Path storagePath;
   public final Supplier<String> serverAddressSupplier;
   public final Supplier<String> dimensionKeySupplier;
   public Map<String, List<WaypointData>> elements = new LinkedHashMap<>();
   public boolean backupNeeded;

   public WaypointStorageManager() {
      this(Shpak.INSTANCE.mainDir.toPath().resolve("waypoints.json"), WaypointStorageManager::getGlobalWorldKey, WaypointStorageManager::getStorageFileName);
      EventManager.register(this);
   }

   public WaypointStorageManager(Path path, Supplier<String> supplier, Supplier<String> supplier2) {
      this.storagePath = Objects.requireNonNull(path).toAbsolutePath();
      this.serverAddressSupplier = Objects.requireNonNull(supplier);
      this.dimensionKeySupplier = Objects.requireNonNull(supplier2);
      this.loadWaypoints();
   }

   public boolean removeWaypoint(String inputText) {
      this.saveWaypoints();
      ArrayList<WaypointData> waypoints = new ArrayList<>(this.getWaypoints());
      if (!waypoints.removeIf(waypointData -> waypointData.getName().equalsIgnoreCase(inputText))) {
         return false;
      }

      this.setWaypoints(waypoints);
      return true;
   }

   public WaypointData getWaypoint(String inputText, double x, double y, double z) {
      this.saveWaypoints();
      String currentServerKey = inputText == null ? this.getCurrentServerKey() : WaypointData.validateName(inputText);
      if (this.findWaypoint(currentServerKey) != null) {
         throw new IllegalArgumentException("Метка «" + currentServerKey + "» уже существует.");
      }

      WaypointData waypoint = new WaypointData(currentServerKey, x, y, z, null);
      ArrayList<WaypointData> waypoints = new ArrayList<>(this.getWaypoints());
      waypoints.add(waypoint);
      this.setWaypoints(waypoints);
      return waypoint;
   }

   public List<WaypointData> getWaypoints() {
      String text = this.serverAddressSupplier.get();
      return text == null ? List.of() : this.elements.getOrDefault(text, List.of());
   }

   public WaypointData findWaypoint(String text) {
      return this.getWaypoints().stream().filter(waypointData -> waypointData.getName().equalsIgnoreCase(text)).findFirst().orElse(null);
   }

   public static String getStorageFileName() {
      return IMinecraft.mc.world == null ? null : IMinecraft.mc.world.getRegistryKey().getValue().toString();
   }

   public void saveWaypoints() {
      if (this.serverAddressSupplier.get() == null) {
         throw new IllegalStateException("Сначала зайди в мир или на сервер.");
      }
   }

   public String getCurrentServerKey() {
      return nextDefaultName(this.getWaypoints());
   }

   public void setWaypoints(List<WaypointData> entries) {
      LinkedHashMap<String, List<WaypointData>> computedElements = new LinkedHashMap<>(this.elements);
      if (entries.isEmpty()) {
         computedElements.remove(this.serverAddressSupplier.get());
      } else {
         computedElements.put(this.serverAddressSupplier.get(), List.copyOf(entries));
      }

      this.writeWaypoints(computedElements);
      this.elements = computedElements;
   }

   public void loadWaypoints() {
      if (Files.exists(this.storagePath)) {
         try {
            JsonObject string = JsonParser.parseString(Files.readString(this.storagePath, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject asJsonObject = string.getAsJsonObject("worlds");
            if (asJsonObject == null) {
               throw new IOException("Missing waypoint worlds");
            }

            ArrayList<WaypointData> list = new ArrayList<>();

            for (Entry entry : asJsonObject.entrySet()) {
               for (JsonElement element : ((JsonElement)entry.getValue()).getAsJsonArray()) {
                  JsonObject computedAsJsonObject = element.getAsJsonObject();
                  JsonElement waypointName = computedAsJsonObject.has("text")
                     ? computedAsJsonObject.get("text")
                     : computedAsJsonObject.get("name");
                  String asString = waypointName.getAsString();
                  boolean name = list.stream().anyMatch(waypointData -> waypointData.getName().equalsIgnoreCase(asString));
                  String computedText = name ? nextDefaultName(list) : asString;
                  list.add(new WaypointData(computedText, computedAsJsonObject.get("x").getAsDouble(), computedAsJsonObject.get("y").getAsDouble(), computedAsJsonObject.get("z").getAsDouble(), null));
               }
            }

            LinkedHashMap<String, List<WaypointData>> computedElements = new LinkedHashMap<>();
            if (!list.isEmpty()) {
               computedElements.put("global", List.copyOf(list));
            }

            this.elements = computedElements;
         } catch (IOException | RuntimeException exception) {
            this.backupNeeded = true;
            ClientLogger.logError("Точки не загружены из " + this.storagePath, exception);
         }
      }
   }

   public static String nextDefaultName(List<WaypointData> list) {
      int count = 1;

      while (true) {
         String name = count == 1 ? "Метка" : "Метка " + count;
         if (list.stream().noneMatch(waypointData -> waypointData.getName().equalsIgnoreCase(name))) {
            return name;
         }

         count++;
      }
   }

   public void addWaypoint(WaypointData waypointData) {
      if (waypointData != null) {
         this.removeWaypoint(waypointData.getName());
      }
   }

   public static String getGlobalWorldKey() {
      return IMinecraft.mc.world == null ? null : "global";
   }

   public void clearWaypoints() {
      this.saveWaypoints();
      if (!this.isEmpty()) {
         this.setWaypoints(List.of());
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (!this.isEmpty()) {
         fun.shpak.util.render.WaypointRenderer.renderAllWaypoints(event);
      }
   }

   @EventHandler
   public void onRenderOverlay(fun.shpak.event.OverlayRenderEvent event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         fun.shpak.util.render.WaypointRenderer.projectWaypoints(event.getContext(), this.getWaypoints());
      }
   }

   public void removeWaypoint(WaypointData waypointData) {
      this.saveWaypoints();
      this.setWaypoints(waypointData == null ? List.of() : List.of(new WaypointData(waypointData.getName(), waypointData.getX(), waypointData.getY(), waypointData.getZ(), null)));
   }

   public void writeWaypoints(Map<String, List<WaypointData>> entries) {
      Path path = null;

      try {
         Files.createDirectories(this.storagePath.getParent());
         if (this.backupNeeded && Files.exists(this.storagePath)) {
            Files.copy(this.storagePath, this.storagePath.resolveSibling("waypoints.backup-" + System.currentTimeMillis() + ".json"));
            this.backupNeeded = false;
         }

         JsonObject json = new JsonObject();
         json.addProperty("version", 1);
         json.add("worlds", GSON.toJsonTree(entries));
         path = Files.createTempFile(this.storagePath.getParent(), "waypoints-", ".tmp");
         Files.writeString(path, GSON.toJson(json), StandardCharsets.UTF_8);
         Path computedPath = path;
         runWithLock(() -> {
            try {
               Files.move(computedPath, this.storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
               Files.move(computedPath, this.storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
         });
      } catch (IOException firstException) {
         throw new IllegalStateException("Не удалось сохранить метки: " + firstException.getMessage(), firstException);
      } finally {
         if (path != null) {
            try {
               Files.deleteIfExists(path);
            } catch (IOException secondException) {
            }
         }
      }
   }

   public static boolean isRetryableException(FileSystemException fileSystemException) {
      if (fileSystemException instanceof AccessDeniedException) {
         return true;
      } else if (fileSystemException.getClass() != FileSystemException.class) {
         return false;
      } else {
         String reason = fileSystemException.getReason();
         if (reason != null && !reason.isBlank()) {
            String computedText = reason.toLowerCase(Locale.ROOT);
            return computedText.contains("sharing")
               || computedText.contains("used by another")
               || computedText.contains("being used")
               || computedText.contains("locked")
               || computedText.contains("resource busy")
               || computedText.contains("temporarily unavailable")
               || computedText.contains("другим процесс")
               || computedText.contains("занят");
         } else {
            return true;
         }
      }
   }

   public boolean isEmpty() {
      return this.getWaypoints().isEmpty();
   }

   public WaypointData getSelectedWaypoint() {
      List<WaypointData> list = this.getWaypoints();
      return list.isEmpty() ? null : (WaypointData)list.getLast();
   }

   public static void runWithLock(fun.shpak.util.system.WaypointStorageManager.IORunnable iorunnable) throws IOException {
      for (int index = 0; !Thread.currentThread().isInterrupted(); index++) {
         try {
            iorunnable.run();
            return;
         } catch (FileSystemException exception) {
            if (index >= 4 || !isRetryableException(exception)) {
               throw exception;
            }

            try {
               Thread.sleep(15L * (index + 1));
            } catch (InterruptedException firstException) {
               Thread.currentThread().interrupt();
               InterruptedIOException interruptedIOException = new InterruptedIOException("Waypoint save interrupted");
               interruptedIOException.initCause(firstException);
               interruptedIOException.addSuppressed(exception);
               throw interruptedIOException;
            }
         }
      }

      throw new InterruptedIOException("Waypoint save interrupted");
   }

public interface IORunnable {
   void run() throws IOException;
}
}
