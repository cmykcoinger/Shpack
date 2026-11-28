package fun.shpak.util.system;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ProtocolVersionHelper {
   public static final Pattern MINECRAFT_VERSION_PATTERN = Pattern.compile("1\\.(\\d+)");
   public static long cacheExpiresAtMillis;
   public static boolean cachedLegacyProtocol;

   public static boolean isLegacyProtocol() {
      long currentTimeMillis = System.currentTimeMillis();
      if (currentTimeMillis < cacheExpiresAtMillis) {
         return cachedLegacyProtocol;
      }

      cachedLegacyProtocol = queryLegacyProtocol();
      cacheExpiresAtMillis = currentTimeMillis + 1500L;
      return cachedLegacyProtocol;
   }

   public static boolean queryLegacyProtocol() {
      try {
         Class type = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus");
         Object method = type.getMethod("getImpl").invoke(null);
         if (method == null) {
            return false;
         }

         Object object = invokePublicNoArgMethod(method, "getTargetVersion");
         if (object == null) {
            return false;
         }

         Integer integer = readProtocolVersion(object);
         return integer != null && integer < 759;
      } catch (Throwable exception) {
         return false;
      }
   }

   public static Object invokePublicNoArgMethod(Object object, String text) {
      try {
         Method classValue = object.getClass().getMethod(text);
         return Modifier.isPublic(classValue.getModifiers()) && classValue.getParameterCount() == 0 ? classValue.invoke(object) : null;
      } catch (Throwable exception) {
         return null;
      }
   }

   public static Integer readProtocolVersion(Object object) {
      try {
         Method classValue = object.getClass().getMethod("getVersion");
         if (classValue.invoke(object) instanceof Number number) {
            return number.intValue();
         }
      } catch (Throwable exception) {
      }

      try {
         for (Method method : object.getClass().getMethods()) {
            if (Modifier.isPublic(method.getModifiers()) && method.getParameterCount() == 0) {
               Class returnType = method.getReturnType();
               if (returnType == int.class || returnType == Integer.class) {
                  String name = method.getName().toLowerCase();
                  if ((name.contains("version") || name.contains("protocol") || name.contains("id")) && method.invoke(object) instanceof Number firstNumber) {
                     return firstNumber.intValue();
                  }
               }
            }
         }
      } catch (Throwable firstException) {
      }

      Matcher matcher = MINECRAFT_VERSION_PATTERN.matcher(String.valueOf(object));
      if (matcher.find()) {
         int intValue = Integer.parseInt(matcher.group(1));
         return intValue >= 19 ? 759 : 758;
      } else {
         return null;
      }
   }
}
