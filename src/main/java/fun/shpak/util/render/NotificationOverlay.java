package fun.shpak.util.render;

import fun.shpak.event.EventRender2D;
import fun.shpak.module.api.Module;
import fun.shpak.util.player.NotificationData.Type;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.player.NotificationData;
import fun.shpak.util.player.NotificationData.Entry;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.render.FontFace;
import fun.shpak.util.system.HudElementAnchor;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;

public final class NotificationOverlay implements DraggableOverlay {
   public final Map<Module, Boolean> cacheMap = new IdentityHashMap<>();
   public final List<Entry> notifications = new ArrayList<>();
   public boolean moduleStatesInitialized;
   public final fun.shpak.util.render.FontFace sfBoldFont = Fonts.SF_BOLD;

   public NotificationOverlay() {
   }

   public NotificationOverlay(boolean enabled) {
      this();
   }

   public void render(HudElementAnchor hudElementAnchor, EventRender2D event) {
      List<Entry> entries = this.getVisibleNotifications();
      boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
      if (entries.isEmpty() && enabled) {
         Entry entry = new Entry("AttackAura Enabled", Type.MODULE, 3000L);
         entry.animation.setValue(1.0);
         entries = List.of(entry);
      }

      hudElementAnchor.elementVisible = ((((!entries.isEmpty() ? 1 : 0)) & 1) != 0);
      if (entries.isEmpty()) {
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
      } else {
         float amount = 0.6F;
         float computedAmount = getHalfFramebufferWidth();
         float firstAmount = 0.0F;
         float secondAmount = 0.0F;

         for (Entry item : entries) {
            firstAmount = Math.max(firstAmount, this.getNotificationWidth(item, amount));
            secondAmount += 35.0F * amount * item.animation.getValue();
         }

         secondAmount = Math.max(29.5F * amount, secondAmount - 5.5F * amount);
         hudElementAnchor.renderPos.x = computedAmount / 2.0F - firstAmount / 2.0F;
         hudElementAnchor.targetPos.x = hudElementAnchor.renderPos.x;
         hudElementAnchor.elementSize.set(firstAmount, secondAmount);
         float thirdAmount = 0.0F;

         for (Entry firstItem : entries) {
            float value = firstItem.animation.getValue();
            float fourthAmount = 0.94F + 0.06F * value;
            float computedValue = this.getNotificationWidth(firstItem, amount);
            float width = computedValue * fourthAmount;
            float height = 29.5F * amount * fourthAmount;
            float x = computedAmount / 2.0F - width / 2.0F;
            float y = hudElementAnchor.targetPos.y + thirdAmount + (29.5F * amount - height) / 2.0F;
            float fifthAmount = value;
            ArmorStatusOverlay.renderGlowRect(x, y, width, height, fifthAmount, 4.5F);
            thirdAmount += 35.0F * amount * value;
         }

         Render2D.setupRender();
         DrawContext drawContext = event.getDrawContext();
         thirdAmount = 0.0F;

         for (Entry secondItem : entries) {
            float firstValue = secondItem.animation.getValue();
            float sixthAmount = 0.94F + 0.06F * firstValue;
            float secondValue = this.getNotificationWidth(secondItem, amount);
            float seventhAmount = secondValue * sixthAmount;
            float eighthAmount = 29.5F * amount * sixthAmount;
            float ninthAmount = computedAmount / 2.0F - seventhAmount / 2.0F;
            float tenthAmount = hudElementAnchor.targetPos.y + thirdAmount + (29.5F * amount - eighthAmount) / 2.0F;
            float alpha = firstValue;
            float computedY = ninthAmount + 14.5F * amount * sixthAmount;
            float eleventhAmount = tenthAmount + eighthAmount / 2.0F;
            float fontSize = 11.0F * amount * sixthAmount;
            float computedX = ninthAmount + 30.0F * amount * sixthAmount;
            float firstY = tenthAmount + (eighthAmount - this.sfBoldFont.getLineHeight(fontSize)) / 2.0F;
            this.drawNotificationIcon(drawContext, secondItem, computedY, eleventhAmount, amount * sixthAmount, alpha, false);
            this.drawNotificationText(secondItem, computedX, firstY, fontSize, alpha, false);
            thirdAmount += 35.0F * amount * firstValue;
         }
      }
   }

   public void reset() {
      this.cacheMap.clear();
      this.notifications.clear();
      this.moduleStatesInitialized = false;
   }

   public void updateModuleNotifications() {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         if (this.moduleStatesInitialized) {
            ObjectListIterator iterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

            while (iterator.hasNext()) {
               Module module = (Module)iterator.next();
               boolean enabled = module.isEnabled();
               Boolean booleanValue = this.cacheMap.put(module, enabled);
               if (booleanValue != null && booleanValue != enabled) {
                  NotificationData.addNotificationSimple(module.getName() + (enabled ? " Enabled" : " Disabled"), Type.MODULE, 3000L);
               }
            }
         } else {
            ObjectListIterator computedIterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

            while (computedIterator.hasNext()) {
               Module computedModule = (Module)computedIterator.next();
               this.cacheMap.put(computedModule, computedModule.isEnabled());
            }

            this.moduleStatesInitialized = true;
         }
      }
   }

   public List<Entry> getVisibleNotifications() {
      synchronized (NotificationData.getNotifications()) {
         List<Entry> value = NotificationData.getNotifications();
         value.removeIf(entry -> entry.exiting && entry.animation.getValue() <= 0.01F);
         NotificationData.limitVisibleNotifications();
         this.notifications.clear();

         for (Entry firstEntry : value) {
            firstEntry.animation.advance();
            if (firstEntry.isExpired()) {
               firstEntry.exiting = true;
            }

            firstEntry.animation
               .animate(
                  firstEntry.exiting ? 0.0 : 1.0,
                  firstEntry.exiting ? 0.18F : 0.24F,
                  firstEntry.exiting ? EasingFunctions.easeInCubic : EasingFunctions.easeOutExpo,
                  true
               );
            if (firstEntry.animation.getValue() > 0.01F) {
               this.notifications.add(firstEntry);
            }
         }

         return this.notifications;
      }
   }

   public static float getHalfFramebufferWidth() {
      return (float)Math.ceil(DraggableOverlay.client.getWindow().getFramebufferWidth() / 2.0);
   }

   public void drawNotificationText(Entry entry, float x, float y, float fontSize, float alpha, boolean enabled) {
      int color = NumberFormatUtil.colorWithAlpha(alpha);
      int computedColor = ArmorStatusOverlay.getTextColor(alpha);
      if (entry.notificationType == Type.MODULE) {
         int startIndex = entry.title.lastIndexOf(32);
         String text = startIndex > 0 ? entry.title.substring(0, startIndex) : entry.title;
         String computedText = startIndex > 0 ? entry.title.substring(startIndex) : "";
         if (enabled) {
            this.sfBoldFont.drawShadowText(text, x, y, fontSize, NumberFormatUtil.getWidth(color, 0.28F));
         } else {
            this.sfBoldFont.drawString(text, x, y, fontSize, color);
            this.sfBoldFont.drawString(computedText, x + this.sfBoldFont.getStringWidth(text, fontSize), y, fontSize, computedColor);
         }
      } else {
         int computedStartIndex = entry.title.indexOf(34);
         int index = entry.title.lastIndexOf(34);
         if (computedStartIndex != -1 && index > computedStartIndex) {
            String firstText = entry.title.substring(0, computedStartIndex);
            String secondText = entry.title.substring(computedStartIndex, index + 1);
            String thirdText = entry.title.substring(index + 1);
            float computedX = x + this.sfBoldFont.getStringWidth(firstText, fontSize);
            float firstX = computedX + this.sfBoldFont.getStringWidth(secondText, fontSize);
            if (enabled) {
               this.sfBoldFont.drawShadowText(secondText, computedX, y, fontSize, NumberFormatUtil.getWidth(color, 0.28F));
            } else {
               this.sfBoldFont.drawString(firstText, x, y, fontSize, computedColor);
               this.sfBoldFont.drawString(secondText, computedX, y, fontSize, color);
               this.sfBoldFont.drawString(thirdText, firstX, y, fontSize, computedColor);
            }
         } else {
            String fourthText = entry.title.toLowerCase(Locale.ROOT);
            String fifthText = fourthText.startsWith("config ") ? "Config " : (fourthText.startsWith("конфиг ") ? "Конфиг " : null);
            String sixthText = fourthText.endsWith(" loaded") ? " Loaded" : (fourthText.endsWith(" загружен") ? " загружен" : null);
            if (fifthText != null && sixthText != null && entry.title.length() > fifthText.length() + sixthText.length()) {
               String seventhText = entry.title.substring(fifthText.length(), entry.title.length() - sixthText.length());
               float secondX = x + this.sfBoldFont.getStringWidth(fifthText, fontSize);
               if (enabled) {
                  this.sfBoldFont.drawShadowText(seventhText, secondX, y, fontSize, NumberFormatUtil.getWidth(color, 0.28F));
               } else {
                  this.sfBoldFont.drawString(fifthText, x, y, fontSize, computedColor);
                  this.sfBoldFont.drawString(seventhText, secondX, y, fontSize, color);
                  this.sfBoldFont.drawString(sixthText, secondX + this.sfBoldFont.getStringWidth(seventhText, fontSize), y, fontSize, computedColor);
               }
            } else if (!enabled) {
               this.sfBoldFont.drawString(entry.title, x, y, fontSize, computedColor);
            }
         }
      }

      if (entry.notificationType == Type.ARMOR_CRITICAL && !entry.hasCustomIcon && entry.progressPercent >= 0) {
         String eighthText = entry.progressPercent + "%";
         float thirdX = x + this.sfBoldFont.getStringWidth(entry.title, fontSize) + 0.45454547F * fontSize;
         if (enabled) {
            this.sfBoldFont.drawShadowText(eighthText, thirdX, y, fontSize, NumberFormatUtil.getWidth(color, 0.28F));
         } else {
            this.sfBoldFont.drawString(eighthText, thirdX, y, fontSize, color);
         }
      }
   }

   public float getNotificationWidth(Entry item, float amount) {
      float speed = 38.0F * amount + this.sfBoldFont.getStringWidth(item.title, 11.0F * amount);
      if (item.notificationType == Type.ARMOR_CRITICAL && !item.hasCustomIcon && item.progressPercent >= 0) {
         speed += 5.0F * amount + this.sfBoldFont.getStringWidth(item.progressPercent + "%", 11.0F * amount);
      }

      return Math.max(118.5F * amount, speed);
   }

   public void drawNotificationIcon(DrawContext drawContext, Entry entry, float y, float amount, float inputAmount, float alpha, boolean enabled) {
      int color = NumberFormatUtil.colorWithAlpha(alpha);
      if (entry.itemStack != null && !entry.itemStack.isEmpty()) {
         if (!enabled) {
            ItemIconRenderer.render(drawContext, entry.itemStack, y, amount, 0.6875F * inputAmount, alpha);
         }
      } else if (entry.identifier != null) {
         if (!enabled) {
            MatrixStack matrices = drawContext.getMatrices();
            matrices.push();
            float window = 2.0F / (float)DraggableOverlay.client.getWindow().getScaleFactor();
            matrices.scale(window, window, 1.0F);
            matrices.translate(Render2D.scaleX(y - 5.5F * inputAmount), Render2D.scaleY(amount - 5.5F * inputAmount), 0.0F);
            matrices.scale(0.9166667F * inputAmount * Render2D.getRenderScale(), 0.9166667F * inputAmount * Render2D.getRenderScale(), 1.0F);
            StatusEffectIconRenderer.drawEffectIcon(drawContext, entry.identifier, 0, 0, 12, 12, NumberFormatUtil.getHeight(255, alpha));
            drawContext.draw();
            matrices.pop();
         }
      } else {
         String x;
         float fontSize;
         if (entry.notificationType == Type.MODULE) {
            int index = !entry.title.toLowerCase(Locale.ROOT).endsWith(" disabled")
                  && !entry.title.toLowerCase(Locale.ROOT).endsWith(" деактивирована")
               ? 0
               : 1;
            x = index != 0 ? "\ue109" : "\ue10a";
            fontSize = 15.0F * inputAmount;
         } else if (isConfigLoadedMessage(entry.title)) {
            x = "\ue107";
            fontSize = 12.0F * inputAmount;
         } else {
            x = "\ue108";
            fontSize = 12.0F * inputAmount;
         }

         float computedColor = amount - fontSize * 0.45F;
         if (enabled) {
            Fonts.HUD_ICONS.drawShadowText(x, y - Fonts.HUD_ICONS.getStringWidth(x, fontSize) / 2.0F, computedColor, fontSize, NumberFormatUtil.getWidth(color, 0.3F));
         } else {
            Fonts.HUD_ICONS.drawCenteredIcon(x, y, computedColor, fontSize, color);
         }
      }
   }

   public static boolean isConfigLoadedMessage(String text) {
      String name = text.toLowerCase(Locale.ROOT);
      return name.startsWith("config ") && name.endsWith(" loaded") || name.startsWith("конфиг ") && name.endsWith(" загружен");
   }
}
