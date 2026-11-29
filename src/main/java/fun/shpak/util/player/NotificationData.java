package fun.shpak.util.player;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import fun.shpak.util.system.AnimationModel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class NotificationData {
   public static final List<NotificationData.Entry> notifications = new ArrayList<>();

   public static void notifyInfo(String title) {
      enqueue(title, NotificationData.Type.INFO, null, null, null, 3000L);
   }

   public static void notifyType(String title, NotificationData.Type notificationType) {
      enqueue(title, notificationType, null, null, null, 3000L);
   }

   public static void addNotificationSimple(String title, NotificationData.Type notificationType, long duration) {
      enqueue(title, notificationType, null, null, null, duration);
   }

   public static void notifyDescription(String title, NotificationData.Type notificationType, String text) {
      enqueue(title, notificationType, text, null, null, 3000L);
   }

   public static void notifyDescriptionFor(String title, NotificationData.Type notificationType, String text, long duration) {
      enqueue(title, notificationType, text, null, null, duration);
   }

   public static void notifyTexture(String title, NotificationData.Type notificationType, Identifier identifier) {
      enqueue(title, notificationType, null, identifier, null, 3000L);
   }

   public static void addNotificationWithIconDuration(String title, NotificationData.Type notificationType, Identifier identifier, long duration) {
      enqueue(title, notificationType, null, identifier, null, duration);
   }

   public static void notifyItem(String title, NotificationData.Type notificationType, ItemStack itemStack) {
      enqueue(title, notificationType, null, null, itemStack, 3000L);
   }

   public static void notifyItemFor(String title, NotificationData.Type notificationType, ItemStack itemStack, long duration) {
      enqueue(title, notificationType, null, null, itemStack, duration);
   }

   public static void notifyFormattedItem(Text text, NotificationData.Type notificationType, ItemStack itemStack, long duration) {
      notifyItemFor(text.getString(), notificationType, itemStack, duration);
   }

   public static void notifyArmorWarning(String title, ItemStack itemStack, int index, boolean hasCustomIcon, long duration) {
      synchronized (notifications) {
         notifications.add(
            new NotificationData.Entry(title, NotificationData.Type.ARMOR_CRITICAL, null, null, itemStack, duration, Math.max(0, Math.min(100, index)), hasCustomIcon)
         );
         limitVisibleNotifications();
      }
   }

   public static void enqueue(String title, NotificationData.Type notificationType, String text, Identifier identifier, ItemStack itemStack, long duration) {
      synchronized (notifications) {
         notifications.add(new NotificationData.Entry(title, notificationType, text, identifier, itemStack, duration, -1, false));
         limitVisibleNotifications();
      }
   }

   public static void limitVisibleNotifications() {
      int index = 0;

      for (NotificationData.Entry entry : notifications) {
         if (!entry.exiting) {
            index++;
         }
      }

      int computedIndex = index - 4;
      if (computedIndex > 0) {
         for (NotificationData.Entry firstEntry : notifications) {
            if (!firstEntry.exiting) {
               firstEntry.exiting = true;
               if (--computedIndex <= 0) {
                  break;
               }
            }
         }
      }
   }

   public static List<NotificationData.Entry> getNotifications() {
      return notifications;
   }

   public static class Entry {
      public final String title;
      public final NotificationData.Type notificationType;
      public final AnimationModel animation = new AnimationModel();
      public boolean exiting = false;
      public final long startTime = System.currentTimeMillis();
      public final long duration;
      public final String description;
      public final Identifier identifier;
      public final ItemStack itemStack;
      public final int progressPercent;
      public final boolean hasCustomIcon;

      public Entry(String inputTitle, NotificationData.Type inputNotificationType, long inputDuration) {
         this(inputTitle, inputNotificationType, null, null, null, inputDuration, -1, false);
      }

      public Entry(String inputTitle, NotificationData.Type inputNotificationType, String text, Identifier inputIdentifier, ItemStack inputItemStack, long inputDuration, int inputProgressPercent, boolean inputHasCustomIcon) {
         this.title = inputTitle;
         this.notificationType = inputNotificationType;
         this.description = text;
         this.identifier = inputIdentifier;
         this.itemStack = inputItemStack;
         this.duration = inputDuration;
         this.progressPercent = inputProgressPercent;
         this.hasCustomIcon = inputHasCustomIcon;
      }

      public boolean isExpired() {
         return System.currentTimeMillis() - this.startTime >= this.duration;
      }
   }

   public enum Type {
      MODULE,
      EFFECT,
      INFO,
      WARNING,
      ARMOR_CRITICAL;
      public static NotificationData.Type[] declaredTypes() {
         return new NotificationData.Type[]{MODULE, EFFECT, INFO, WARNING, ARMOR_CRITICAL};
      }
   }
}
