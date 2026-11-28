package fun.shpak.util.system;

import java.lang.reflect.Field;

public final class SodiumFogCompatUtil {

   public static Field fogToggleField;
   public static Object sodiumFogConfig;
   public static boolean initialized;
   public static boolean sodiumUnavailable;
   public static boolean originalFogValue;
   public static boolean fogOcclusionDisabled;

   public static void restore() {
      if (fogOcclusionDisabled && initialize()) {
         try {
            fogToggleField.setBoolean(sodiumFogConfig, originalFogValue);
         } catch (ReflectiveOperationException exception) {
            ClientLogger.logException("sodiumFogRestore", "Не удалось вернуть fog occlusion у Sodium", exception);
         } finally {
            fogOcclusionDisabled = false;
         }
      }
   }

   public static void disableFogOcclusion() {
      if (!fogOcclusionDisabled && initialize()) {
         try {
            originalFogValue = fogToggleField.getBoolean(sodiumFogConfig);
            if (originalFogValue) {
               fogToggleField.setBoolean(sodiumFogConfig, false);
            }

            fogOcclusionDisabled = true;
         } catch (ReflectiveOperationException exception) {
            sodiumUnavailable = true;
            ClientLogger.logException("sodiumFog", "Не удалось снять fog occlusion у Sodium", exception);
         }
      }
   }

   public static boolean initialize() {
      if (initialized) {
         return !sodiumUnavailable;
      }

      initialized = true;

      try {
         Class type = Class.forName("net.caffeinemc.mods.sodium.client.SodiumClientMod");
         Object method = type.getMethod("options").invoke(null);
         sodiumFogConfig = method.getClass().getField("performance").get(method);
         fogToggleField = sodiumFogConfig.getClass().getField("useFogOcclusion");
      } catch (ReflectiveOperationException | LinkageError exception) {
         sodiumUnavailable = true;
      }

      return !sodiumUnavailable;
   }
}
