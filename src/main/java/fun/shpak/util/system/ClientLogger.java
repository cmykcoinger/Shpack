package fun.shpak.util.system;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClientLogger {
   public static final Logger LOGGER = LoggerFactory.getLogger("cracked by t.me/readysrs");
   public static final Set<String> reportedKeys = ConcurrentHashMap.newKeySet();

   public static void logException(String text, String inputText, Throwable failure) {
      if (reportedKeys.add(text)) {
         LOGGER.warn("{} (сообщение выводится один раз за запуск): {}", inputText, describeFailure(failure));
      }
   }

   public static void logWarn(String text) {
      LOGGER.info(text);
   }

   public static void logError(String text) {
      LOGGER.warn(text);
   }

   public static String describeFailure(Throwable failure) {
      if (failure == null) {
         return "null";
      }

      String message = failure.getMessage();
      String classValue = failure.getClass().getSimpleName();
      return message != null && !message.isEmpty() ? classValue + ": " + message : classValue;
   }

   public static void logErrorMessage(String text) {
      LOGGER.error(text);
   }

   public static void warn(String text, Object... objectArray) {
      LOGGER.warn(text, objectArray);
   }

   public static void logWarn(String text, Throwable throwable) {
      LOGGER.error(text, throwable);
   }

   public static void logError(String text, Throwable throwable) {
      LOGGER.warn("{}: {}", text, describeFailure(throwable));
   }

   public static void logInfo(String text, Object... objectArray) {
      LOGGER.info(text, objectArray);
   }
}
