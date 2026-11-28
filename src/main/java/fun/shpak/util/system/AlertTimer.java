package fun.shpak.util.system;

import fun.shpak.module.misc.ClientSoundsModule;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.util.player.NotificationData;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

public final class AlertTimer {

   public static final long lastToggleSoundMillis = System.currentTimeMillis();
   public static final List<AlertTimer.AlertEntry> activeAlerts = new CopyOnWriteArrayList<>();

   public static void sendAlert(String original) {
      InterfaceModule interfaceModule = InterfaceModule.interfaceModule;
      if (interfaceModule == null || interfaceModule.potionListSetting.get()) {
         showAlert(original, null);
      }
   }

   public static void showAlert(String original, String name) {
      if (original != null && !original.isEmpty()) {
         activeAlerts.add(new AlertTimer.AlertEntry(original, name, false, original, System.currentTimeMillis()));
         NotificationData.notifyInfo(original);
      }
   }

   public static void playSound(String text) {
      double amount = 0.6;
      ClientSoundsModule clientSoundsModule = ClientSoundsModule.INSTANCE;
      if (clientSoundsModule != null && clientSoundsModule.isEnabled()) {
         amount = clientSoundsModule.volumeSlider.getValue() / clientSoundsModule.volumeSlider.getMax();
      }

      CustomSoundPlayer.playSoundByName(text, amount, 1.0F);
   }

   public static void showAlert(String message, String name, boolean enabled) {
      if (message != null && !message.isEmpty()) {
         activeAlerts.add(new AlertTimer.AlertEntry(message, name, enabled, null, System.currentTimeMillis()));
         playModuleToggleSound(enabled);
      }
   }

   public static void playModuleToggleSound(boolean enabled) {
      if (System.currentTimeMillis() - lastToggleSoundMillis >= 4000L) {
         ClientSoundsModule clientSoundsModule = ClientSoundsModule.INSTANCE;
         if (clientSoundsModule != null && clientSoundsModule.isEnabled()) {
            String currentMode = clientSoundsModule.soundModeSetting.getCurrentMode();
            if (currentMode != null && !"Нет".equals(currentMode)) {
               double value = clientSoundsModule.volumeSlider.getValue() / clientSoundsModule.volumeSlider.getMax();
               String text = enabled ? "_enable.wav" : "_disable.wav";
               switch (currentMode) {
                  case "Тип 1":
                  case "Первый":
                     CustomSoundPlayer.playSoundByName("sound_1.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 2":
                  case "Второй":
                     CustomSoundPlayer.playSoundByName("sound_2.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 3":
                  case "Третий":
                     CustomSoundPlayer.playSoundByName("sound_3.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 4":
                  case "Четвертый":
                     CustomSoundPlayer.playSoundByName("sound_4.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 5":
                  case "Пятый":
                     CustomSoundPlayer.playSoundByName("sound_5.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 6":
                  case "Шестой":
                     CustomSoundPlayer.playSoundByName("sound_6.wav", value, enabled ? 1.0F : 0.95F);
                     break;
                  case "Тип 7":
                  case "Akrien":
                     CustomSoundPlayer.playSoundByName("akrien" + text, value, 1.0F);
                     break;
                  case "Тип 8":
                  case "GuiBoolean":
                     CustomSoundPlayer.playSoundByName("guiboolean" + text, value, 1.0F);
                     break;
                  case "Тип 9":
                  case "GuiBoolean3":
                     CustomSoundPlayer.playSoundByName("gui_boolean3" + text, value, 1.0F);
                     break;
                  case "Тип 10":
                  case "Tone":
                     CustomSoundPlayer.playSoundByName("tone" + text, value, 1.0F);
                     break;
                  default:
                     String computedText = currentMode.toLowerCase(Locale.ROOT);
                     if (CustomSoundPlayer.hasSoundResource(computedText + text)) {
                        CustomSoundPlayer.playSoundByName(computedText + text, value, 1.0F);
                     } else if (computedText.contains("boolean")) {
                        if (CustomSoundPlayer.hasSoundResource("gui_boolean3" + text)) {
                           CustomSoundPlayer.playSoundByName("gui_boolean3" + text, value, 1.0F);
                        } else if (CustomSoundPlayer.hasSoundResource("guiboolean" + text)) {
                           CustomSoundPlayer.playSoundByName("guiboolean" + text, value, 1.0F);
                        }
                     } else {
                        float amount = enabled ? 1.0F : 0.95F;

                        try {
                           CustomSoundPlayer.playSoundByName(currentMode + ".wav", value, amount);
                        } catch (Throwable exception) {
                           ClientLogger.logException("notificationSound", "Звук уведомления не проигран", exception);
                        }
                     }
               }
            }
         }
      }
   }

   public static String stripFormatting(String text) {
      if (text != null && !text.isEmpty()) {
         String computedText = text.replaceAll("(?i)§#[0-9a-f]{6}|§x(§[0-9a-f]){6}|§.", "");
         String firstText = computedText.replaceAll("\\[[^\\]]*\\]|\\([^\\)]*\\)|\\{[^\\}]*\\}", " ");
         if (firstText.matches(".*[\\p{L}].*")) {
            computedText = firstText;
         } else {
            computedText = computedText.replaceAll("[\\[\\]\\(\\)\\{\\}<>]", " ");
         }

         computedText = computedText.replaceAll("[★✦✧⭐⚡*#◆◇|┃•—–_▪■●\\d]", " ");
         computedText = computedText.replaceAll("\\s+", " ").trim();
         return computedText.isEmpty() ? text.trim() : computedText;
      } else {
         return "";
      }
   }

   public static List<AlertTimer.AlertEntry> getActiveAlerts() {
      long currentTimeMillis = System.currentTimeMillis();
      activeAlerts.removeIf(alertEntry -> currentTimeMillis - alertEntry.createdAtMillis > 3000L);
      return activeAlerts;
   }

   public static class AlertEntry {
      public final String message;
      public final String name;
      public final boolean enabled;
      public final String original;
      public final long createdAtMillis;

      public AlertEntry(String inputMessage, String inputName, boolean inputEnabled, String inputOriginal, long inputHandle) {
         this.message = inputMessage;
         this.name = inputName;
         this.enabled = inputEnabled;
         this.original = inputOriginal;
         this.createdAtMillis = inputHandle;
      }

      public boolean enabled() {
         return this.original != null && !this.original.isEmpty();
      }
   }
}
