package fun.shpak.util.render;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import org.joml.Matrix4fc;

import fun.shpak.event.EventRender3D;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.WaypointData;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class WaypointRenderer {

   public static final Matrix4f matrix4f = new Matrix4f();
   public static final Vector4f screenCoords = new Vector4f();
   public static final List<fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo> waypointInfoList = new ArrayList<>();
   public static final Map<WaypointData, Long> waypointTimers = new HashMap<>();
   public static Vec3d cameraPosition = Vec3d.ZERO;
   public static WeakReference<ClientWorld> clientWorldWeakReference = new WeakReference<>(null);
   public static boolean worldFrameReady;

   public static void projectWaypoints(DrawContext drawContext, List<WaypointData> entries) {
      MinecraftClient instance = MinecraftClient.getInstance();
      waypointInfoList.clear();
      int index = worldFrameReady && clientWorldWeakReference.get() == instance.world ? 1 : 0;
      worldFrameReady = false;
      if (instance.player == null || instance.world == null || entries.isEmpty()) {
         waypointTimers.clear();
      } else if (index != 0 && !instance.options.hudHidden) {
         float amount = instance.getWindow().getFramebufferWidth() / 2.0F;
         float computedAmount = instance.getWindow().getFramebufferHeight() / 2.0F;
         if (!(amount < 100.0F) && !(computedAmount < 39.0F)) {
            Vec3d pos = instance.player.getPos();
            ArrayList<WaypointData> computedEntries = new ArrayList<>(entries);
            computedEntries.sort(Comparator.comparingDouble(waypointData -> squaredDistanceToWaypoint(waypointData, pos)));
            waypointTimers.keySet().retainAll(entries);
            long currentTimeNanos = System.nanoTime();

            for (WaypointData waypoint : computedEntries) {
               if (waypointInfoList.size() >= 32) {
                  break;
               }

               screenCoords.set(
                  (float)(waypoint.getX() + 0.5 - cameraPosition.x),
                  (float)(waypoint.getY() + 0.5 - cameraPosition.y),
                  (float)(waypoint.getZ() + 0.5 - cameraPosition.z),
                  1.0F
               );
               matrix4f.transform(screenCoords);
               if (Float.isFinite(screenCoords.w) && !(screenCoords.w <= 0.001F)) {
                  float firstAmount = screenCoords.x / screenCoords.w;
                  float secondAmount = screenCoords.y / screenCoords.w;
                  if (Float.isFinite(firstAmount) && Float.isFinite(secondAmount) && !(Math.abs(firstAmount) > 1.0F) && !(Math.abs(secondAmount) > 1.0F)) {
                     float anchorX = (firstAmount + 1.0F) * amount * 0.5F;
                     float anchorY = (1.0F - secondAmount) * computedAmount * 0.5F;
                     String x = formatCoordinate(waypoint.getX()) + ", " + formatCoordinate(waypoint.getY()) + ", " + formatCoordinate(waypoint.getZ());
                     String distance = formatDistance(Math.sqrt(squaredDistanceToWaypoint(waypoint, pos)));
                     float thirdAmount = Math.min(176.0F, amount - 14.0F);
                     float textWidth = Math.max(60.0F, 31.0F + Math.max(Fonts.SF_BOLD.getStringWidth(x, 7.0F), Fonts.fontBold.getStringWidth(distance, 5.6F)));
                     textWidth = Math.min(textWidth, thirdAmount);
                     float computedX = roundToHalfPixel(MathHelper.clamp(anchorX - textWidth * 0.5F, 7.0F, amount - textWidth - 7.0F));
                     float fourthAmount = roundToHalfPixel(MathHelper.clamp(anchorY - 25.0F - 7.0F, 7.0F, computedAmount - 25.0F - 7.0F));
                     float y = findUnoccupiedLabelY(computedX, fourthAmount, textWidth, computedAmount);
                     if (Float.isFinite(y)) {
                        waypointInfoList.add(new fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo(waypoint, computedX, y, textWidth, anchorX, anchorY, distance, x));
                        waypointTimers.putIfAbsent(waypoint, currentTimeNanos);
                     }
                  }
               }
            }

            if (!waypointInfoList.isEmpty()) {
               Render2D.beginFrame(drawContext);

               try {
                  for (fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo waypointRenderInfo : waypointInfoList) {
                     float fifthAmount = (float)(currentTimeNanos - waypointTimers.get(waypointRenderInfo.waypoint())) / 1.0E9F;
                     float sixthAmount = 1.0F - 0.45F * (float)Math.exp(-18.0F * fifthAmount);
                     renderWaypoint(waypointRenderInfo, sixthAmount);
                  }
               } finally {
                  Render2D.endRender();
               }
            }
         }
      }
   }

   public static void renderAllWaypoints(EventRender3D event) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (clientWorldWeakReference.get() != minecraftClient.world) {
         waypointTimers.clear();
         clientWorldWeakReference = new WeakReference<>(minecraftClient.world);
      }

      cameraPosition = event.getCamera().getPos();
      matrix4f.set(event.getProjectionMatrix()).mul(event.getPositionMatrix());
      worldFrameReady = true;
   }

   public static float roundToHalfPixel(float amount) {
      return Math.round(amount * 2.0F) / 2.0F;
   }

   public static double squaredDistanceToWaypoint(WaypointData waypointData, Vec3d vec3d) {
      double x = waypointData.getX() - vec3d.x;
      double delta = waypointData.getY() - vec3d.y;
      double z = waypointData.getZ() - vec3d.z;
      return x * x + delta * delta + z * z;
   }

   public static void renderWaypoint(fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo waypointRenderInfo, float alpha) {
      float x = waypointRenderInfo.x();
      float y = waypointRenderInfo.y();
      float width = waypointRenderInfo.width();
      int radius = NumberFormatUtil.rgbaFloat(210, 184, 240, alpha);
      int color = NumberFormatUtil.rgbaFloat(245, 242, 250, alpha);
      int computedColor = NumberFormatUtil.rgbaFloat(187, 177, 204, alpha);
      Render2D.drawRect(waypointRenderInfo.anchorX() - 1.5F, waypointRenderInfo.anchorY() - 1.5F, 3.0F, 3.0F, radius, 1.5F);
      if (waypointRenderInfo.anchorY() > y + 25.0F + 3.0F) {
         Render2D.drawQuad(
            MathHelper.clamp(waypointRenderInfo.anchorX(), x + 5.0F, x + width - 5.0F) - 0.25F,
            y + 25.0F,
            0.5F,
            Math.min(5.0F, waypointRenderInfo.anchorY() - y - 25.0F - 2.0F),
            NumberFormatUtil.rgbaFloat(210, 184, 240, 0.4F * alpha)
         );
      }

      ArmorStatusOverlay.drawDefaultPanelBorder(x, y, width, 25.0F, alpha);
      Render2D.drawRect(x + 5.0F, y + 5.0F, 15.0F, 15.0F, NumberFormatUtil.rgbaFloat(175, 131, 224, 0.1F * alpha), 7.5F);
      String computedX = "\ue105";
      Fonts.HUD_ICONS.drawCenteredIcon(computedX, x + 12.5F, Fonts.HUD_ICONS.getRightAlignedX(computedX, y + 12.5F, 10.0F), 10.0F, radius);
      Fonts.SF_BOLD.drawString(waypointRenderInfo.coordinates(), x + 24.0F, y + 4.0F, 7.0F, color);
      Fonts.fontBold.drawString(waypointRenderInfo.distance(), x + 24.0F, y + 14.0F, 5.6F, computedColor);
   }

   public static String formatCoordinate(double amount) {
      return Long.toString((long)Math.floor(amount));
   }

   public static String formatDistance(double amount) {
      if (amount < 1000.0) {
         return Math.round(amount) + " м";
      }

      long timestamp = Math.round(amount / 100.0);
      return timestamp / 10L + "," + timestamp % 10L + " км";
   }

   public static float findUnoccupiedLabelY(float amount, float inputAmount, float firstAmount, float secondAmount) {
      int index = (int)(secondAmount / 28.0F);

      for (int computedIndex = 0; computedIndex <= index * 2; computedIndex++) {
         int firstIndex = (computedIndex + 1) / 2;
         float result = inputAmount + (computedIndex % 2 == 1 ? -firstIndex : firstIndex) * 28.0F;
         if (!(result < 7.0F) && !(result + 25.0F > secondAmount - 7.0F)) {
            byte byteValue = 0;

            for (fun.shpak.util.render.WaypointRenderer.WaypointRenderInfo waypointRenderInfo : waypointInfoList) {
               if (amount < waypointRenderInfo.x() + waypointRenderInfo.width() + 3.0F
                  && amount + firstAmount + 3.0F > waypointRenderInfo.x()
                  && result < waypointRenderInfo.y() + 25.0F + 3.0F
                  && result + 25.0F + 3.0F > waypointRenderInfo.y()) {
                  byteValue = 1;
                  break;
               }
            }

            if (byteValue == 0) {
               return result;
            }
         }
      }

      return Float.NaN;
   }

    public record WaypointRenderInfo(WaypointData waypoint, float x, float y, float width, float anchorX, float anchorY, String distance, String coordinates) {
   }
}
