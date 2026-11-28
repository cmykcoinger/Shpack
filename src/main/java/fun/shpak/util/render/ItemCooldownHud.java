package fun.shpak.util.render;
import fun.shpak.render.*;
import fun.shpak.module.combat.*;
import fun.shpak.module.movement.*;
import fun.shpak.module.render.*;
import fun.shpak.module.player.*;
import fun.shpak.module.misc.*;
import fun.shpak.command.*;
import fun.shpak.config.*;
import fun.shpak.friend.*;
import fun.shpak.lang.*;
import fun.shpak.macro.*;
import fun.shpak.notification.*;
import fun.shpak.manager.rotation.*;
import fun.shpak.rpc.*;
import fun.shpak.module.api.Module;
import fun.shpak.module.api.Category;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import fun.shpak.module.misc.ServerHelperModule;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.module.misc.ServerHelperModule.ServerItem;
import fun.shpak.util.render.ItemCooldownHud.DisplayEntry;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.ScissorUtil;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.KeyNameUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.ItemCooldownManager.Entry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class ItemCooldownHud implements DraggableOverlay {
   public final AnimationModel yAnim = new AnimationModel();
   public final AnimationModel yAnim2 = new AnimationModel();
   public final List<fun.shpak.util.render.ItemCooldownHud.DisplayEntry> displayEntries = new ArrayList<>();
   public final Map<String, fun.shpak.util.render.ItemCooldownHud.ItemState> itemStates = new HashMap<>();
   public boolean entryActive;

   public void reset() {
      this.yAnim.setValue(0.0);
      this.yAnim2.setValue(0.0);
      this.entryActive = false;
      this.itemStates.clear();
      this.displayEntries.clear();
   }

   public void render(HudElementAnchor target) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
         List entries = this.collectDisplayEntries(enabled);
         int index = !enabled && entries.isEmpty() ? 0 : 1;
         this.yAnim.advance();
         this.yAnim.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.32F : 0.24F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
         float value = Math.clamp(this.yAnim.getValue(), 0.0F, 1.0F);
         if (!entries.isEmpty()) {
            this.displayEntries.clear();
            this.displayEntries.addAll(entries);
         }

         if (value < 0.001F && index == 0) {
            this.displayEntries.clear();
            this.entryActive = false;
            renderCooldownHud(target);
         } else {
            List computedEntries = !entries.isEmpty() ? entries : this.displayEntries;
            if (computedEntries.isEmpty()) {
               renderCooldownHud(target);
            } else {
               float currentValue = getEntriesWidth(computedEntries);
               if (!this.entryActive) {
                  this.yAnim2.setValue(currentValue);
                  this.entryActive = true;
               }

               this.yAnim2.advance();
               if (index != 0) {
                  this.yAnim2.animate(currentValue, 0.28F, EasingFunctions.easeOutCubic, true);
               }

               float computedValue = this.yAnim2.getValue();
               float amount = computedValue * value;
               float computedAmount = Math.round(target.targetPos.x * 2.0F) / 2.0F;
               float y = Math.round(target.targetPos.y * 2.0F) / 2.0F;
               target.elementVisible = ((((!enabled && !(value > 0.001F) ? 0 : 1)) & 1) != 0);
               target.elementSize.set(Math.max(10.0F, amount), 15.0F);
               float firstAmount = 3.5F * (1.0F - value);
               renderCooldownList(computedEntries, computedAmount, y, amount, value, firstAmount);
            }
         }
      } else {
         this.reset();
         renderCooldownHud(target);
      }
   }

   public static void renderCooldownHud(HudElementAnchor target) {
      target.elementVisible = false;
      target.elementSize.set(0.0F, 0.0F);
   }

   public static float getEntriesWidth(List<fun.shpak.util.render.ItemCooldownHud.DisplayEntry> entries) {
      float result = 0.0F;

      for (int index = 0; index < entries.size(); index++) {
         fun.shpak.util.render.ItemCooldownHud.DisplayEntry displayEntry = (fun.shpak.util.render.ItemCooldownHud.DisplayEntry)entries.get(index);
         float textWidth = Fonts.SF_BOLD.getStringWidth(KeyNameUtil.getKeyName(displayEntry.keyCode), 6.0F);
         float computedTextWidth = displayEntry.itemName == null ? textWidth : Fonts.SF_BOLD.getStringWidth(displayEntry.itemName, 6.0F);
         float amount = textWidth + (computedTextWidth - textWidth) * displayEntry.posY3;
         displayEntry.itemWidth = 18.6F + amount + 3.0F;
         if (index > 0) {
            result += 3.0F;
         }

         result += displayEntry.itemWidth;
      }

      return result;
   }

   public static void renderCooldownList(List<fun.shpak.util.render.ItemCooldownHud.DisplayEntry> entries, float amount, float y, float inputAmount, float firstAmount, float secondAmount) {
      float computedAmount = y + 7.5F;
      float centeredX = Fonts.SF_BOLD.getRightAlignedX("A", computedAmount, 6.0F);
      float thirdAmount = amount - secondAmount;
      float x = thirdAmount;
      float fourthAmount = thirdAmount + inputAmount;

      for (int index = 0; index < entries.size(); index++) {
         fun.shpak.util.render.ItemCooldownHud.DisplayEntry entry = (fun.shpak.util.render.ItemCooldownHud.DisplayEntry)entries.get(index);
         float fifthAmount = entry.iconScale * firstAmount;
         if (!(fifthAmount < 0.001F)) {
            if (index > 0) {
               x += 3.0F;
            }

            float sixthAmount = fourthAmount - x;
            if (sixthAmount <= 0.001F) {
               break;
            }

            float width = Math.min(entry.itemWidth, sixthAmount);
            if (width <= 0.001F) {
               break;
            }

            float color = Math.min(3.5F, width / 2.0F);
            renderCooldownProgress(x, y, width, 15.0F, fifthAmount, color);
            if (width > 4.0F && entry.iconScale > 0.05F) {
               ScissorUtil.pushRoundedScissor(x, y, width, 15.0F, 2.0F);
               renderCooldownEntry(entry, x, y, computedAmount, centeredX, fifthAmount);
               ScissorUtil.popScissor();
            }

            x += entry.itemWidth;
         }
      }
   }

   public static float getCooldownProgress(ServerItem item) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null && !isPotionItem(item)) {
         float amount = 0.0F;
         ItemCooldownManager itemCooldownManager = DraggableOverlay.client.player.getItemCooldownManager();
         Entry group = (Entry)itemCooldownManager.entries.get(itemCooldownManager.getGroup(item.icon()));
         if (group != null) {
            int index = group.endTick - itemCooldownManager.tick;
            if (index > 0) {
               amount = index / Math.max(1.0F, DraggableOverlay.client.world.getTickManager().getTickRate());
            }
         }

         if (InterfaceModule.interfaceModule != null && InterfaceModule.interfaceModule.getCooldownOverlay() != null) {
            amount = Math.max(amount, InterfaceModule.interfaceModule.getCooldownOverlay().getRemainingCooldownSeconds(item.item()));
         }

         return Math.max(amount, ItemCooldownTracker.getTrackedRemainingMillis(item.item()));
      } else {
         return 0.0F;
      }
   }

   public List<fun.shpak.util.render.ItemCooldownHud.DisplayEntry> collectDisplayEntries(boolean enabled) {
      List<ServerItem> value = ServerHelperModule.INSTANCE.getServerItems();
      ArrayList result = new ArrayList();

      for (ServerItem state : value) {
         int keyCode = state.bind().getKeyCode();
         if (keyCode != -1) {
            int posY = getCooldownDuration(state);
            int index = posY > 0 ? 1 : 0;
            float amount = getCooldownProgress(state);
            int computedIndex = amount > 0.05F ? 1 : 0;
            fun.shpak.util.render.ItemCooldownHud.ItemState itemState = this.itemStates.computeIfAbsent(state.name(), text -> new fun.shpak.util.render.ItemCooldownHud.ItemState());
            itemState.animModel.advance();
            itemState.animModel.animate(index != 0 ? 1.0 : 0.0, 0.28F, EasingFunctions.easeOutCubic, true);
            itemState.animModel2.advance();
            itemState.animModel2.animate(computedIndex != 0 ? 1.0 : 0.0, 0.25, EasingFunctions.easeOutCubic, true);
            float iconScale = itemState.animModel.getValue();
            if (index != 0) {
               itemState.posY = posY;
            }

            if (computedIndex != 0) {
               itemState.posX = Math.max(1, (int)Math.ceil(amount));
            }

            if (iconScale > 0.001F) {
               fun.shpak.util.render.ItemCooldownHud.DisplayEntry displayEntry = new fun.shpak.util.render.ItemCooldownHud.DisplayEntry(state, keyCode, itemState.posY > 0 ? itemState.posY : 1, iconScale);
               displayEntry.posY3 = Math.clamp(itemState.animModel2.getValue(), 0.0F, 1.0F);
               displayEntry.itemName = itemState.posX + "s";
               result.add(displayEntry);
            }
         }
      }

      if (result.isEmpty() && enabled) {
         updateCooldownEntries(value, result);
      }

      return result;
   }

   public static int getCooldownDuration(ServerItem serverItem) {
      if (DraggableOverlay.client.player == null) {
         return 0;
      }

      int cooldownDuration = 0;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = DraggableOverlay.client.player.getInventory().getStack(index);
         if (!inventory.isEmpty()) {
            if (serverItem.matches(inventory)) {
               cooldownDuration += inventory.getCount();
            } else if (inventory.contains(DataComponentTypes.BUNDLE_CONTENTS)) {
               BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)inventory.get(DataComponentTypes.BUNDLE_CONTENTS);
               if (bundleContentsComponent != null) {
                  for (ItemStack itemStack : bundleContentsComponent.iterate()) {
                     if (serverItem.matches(itemStack)) {
                        cooldownDuration += itemStack.getCount();
                     }
                  }
               }
            }
         }
      }

      ItemStack offHandStack = DraggableOverlay.client.player.getOffHandStack();
      if (!offHandStack.isEmpty()) {
         if (serverItem.matches(offHandStack)) {
            cooldownDuration += offHandStack.getCount();
         } else if (offHandStack.contains(DataComponentTypes.BUNDLE_CONTENTS)) {
            BundleContentsComponent computedBundleContentsComponent = (BundleContentsComponent)offHandStack.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (computedBundleContentsComponent != null) {
               for (ItemStack firstItemStack : computedBundleContentsComponent.iterate()) {
                  if (serverItem.matches(firstItemStack)) {
                     cooldownDuration += firstItemStack.getCount();
                  }
               }
            }
         }
      }

      return cooldownDuration;
   }

   public static void renderCooldownBackground(int count, float inputAmount, float speed, float dist, float alpha) {
      String text = String.valueOf(count);
      float textWidth = Fonts.SF_BOLD.getStringWidth(text, 5.2F);
      float x = inputAmount + 8.0F * dist - textWidth + 0.5F;
      float y = speed + 8.0F * dist - 4.6F;
      int count2 = NumberFormatUtil.rgbaFloat(0, 0, 0, alpha);
      float amount = 0.3F;
      Fonts.SF_BOLD.drawString(text, x - amount, y, 5.2F, count2);
      Fonts.SF_BOLD.drawString(text, x + amount, y, 5.2F, count2);
      Fonts.SF_BOLD.drawString(text, x, y - amount, 5.2F, count2);
      Fonts.SF_BOLD.drawString(text, x, y + amount, 5.2F, count2);
      Fonts.SF_BOLD.drawString(text, x, y, 5.2F, NumberFormatUtil.rgbaFloat(255, 255, 255, alpha));
   }

   public static void renderCooldownProgress(float x, float y, float width, float height, float amount, float color) {
      if (!(amount <= 0.001F)) {
         float speed = ArmorStatusOverlay.getBackgroundOpacity();
         boolean enabled = ArmorStatusOverlay.isDecoratedPanelStyleEnabled();
         int index = !(speed > 0.001F) && !ArmorStatusOverlay.isShadowEnabled() ? 0 : 1;
         float computedAmount = speed > 0.001F ? amount * speed : amount * 0.7F;
         float firstAmount = ArmorStatusOverlay.isGlowEnabled() ? 0.45F : 0.0F;
         float secondAmount = ArmorStatusOverlay.isGlowEnabled() ? 2.5F : 0.0F;
         float thirdAmount = ArmorStatusOverlay.isGlowEnabled() ? 1.8F : 0.0F;
         float fourthAmount = ArmorStatusOverlay.isGlowEnabled() ? 1.0F : 0.0F;
         if (index != 0) {
            Render2D.drawCornerShadow(x, y, width, height, NumberFormatUtil.rgbaFloat(0, 0, 0, 0.22F * computedAmount), color, 0.0F, 2.5F, 0.65F, 1.0F);
         }

         if (enabled) {
            Render2D.drawCircleGlowOffset(
               x, y, width, height, amount, color, 3.0F, NumberFormatUtil.rgbaFloat(14, 15, 20, 0.85F * amount * speed), firstAmount, secondAmount, thirdAmount, fourthAmount
            );
            if (speed > 0.001F) {
               Render2D.drawRect(x, y, width, height, NumberFormatUtil.rgbaFloat(20, 21, 28, 0.35F * amount * speed), color);
            }
         } else if (speed > 0.001F) {
            Render2D.drawRect(x, y, width, height, NumberFormatUtil.rgbaFloat(12, 13, 17, 0.98F * amount * speed), color);
         }

         if (ArmorStatusOverlay.isAlternatePanelStyleEnabled()) {
            ArmorStatusOverlay.renderShadowWithBounds(x, y, width, height, amount, color);
         }

         if (ArmorStatusOverlay.isAlternateShadowStyleEnabled()) {
            ArmorStatusOverlay.renderOutline(x, y, width, height, amount, color);
         }
      }
   }

   public static void updateCooldownEntries(List<ServerItem> entries, List<fun.shpak.util.render.ItemCooldownHud.DisplayEntry> inputEntries) {
      for (ServerItem state : entries) {
         int keyCode = state.bind().getKeyCode();
         if (keyCode != -1) {
            inputEntries.add(new fun.shpak.util.render.ItemCooldownHud.DisplayEntry(state, keyCode, 1, 1.0F));
            if (inputEntries.size() >= 3) {
               return;
            }
         }
      }
   }

   public static boolean isPotionItem(ServerItem item) {
      return item.item() == Items.SPLASH_POTION || item.item() == Items.LINGERING_POTION;
   }

   public static boolean isOnCooldown(ServerItem item) {
      if (DraggableOverlay.client.player != null && !isPotionItem(item)) {
         ItemStack itemStack = item.icon();
         if (DraggableOverlay.client.player.getItemCooldownManager().isCoolingDown(itemStack)) {
            return true;
         }

         if (InterfaceModule.interfaceModule != null && InterfaceModule.interfaceModule.getCooldownOverlay() != null) {
            float cooldownOverlay = InterfaceModule.interfaceModule.getCooldownOverlay().getRemainingCooldownSeconds(item.item());
            if (cooldownOverlay > 0.05F) {
               return true;
            }
         }

         return ItemCooldownTracker.getTrackedRemainingMillis(item.item()) > 0.05F;
      } else {
         return false;
      }
   }

   public static void renderCooldownEntry(fun.shpak.util.render.ItemCooldownHud.DisplayEntry entry, float inputAmount, float speed, float dist, float amount, float value) {
      float computedAmount = 1.5F;
      Render2D.drawRect(inputAmount + computedAmount, speed + computedAmount, 14.1F - computedAmount, 15.0F - computedAmount * 2.0F, NumberFormatUtil.rgbaFloat(255, 255, 255, 0.07F * value), 3.5F - computedAmount);
      float firstAmount = inputAmount + 3.0F + 4.8F;
      float secondAmount = 0.6F * (0.85F + 0.15F * entry.iconScale);
      ItemIconRenderer.renderItemModel(entry.state.icon(), firstAmount, dist, secondAmount, value);
      if (entry.posY2 > 1) {
         renderCooldownBackground(entry.posY2, firstAmount, dist, secondAmount, value);
      }

      float x = inputAmount + 3.0F + 9.6F + 3.0F + 3.0F;
      float thirdAmount = entry.posY3;
      if (thirdAmount < 0.999F) {
         Fonts.SF_BOLD
            .drawString(
               KeyNameUtil.getKeyName(entry.keyCode), x, amount - 4.0F * thirdAmount, 6.0F, NumberFormatUtil.rgbaFloat(255, 255, 255, value * (1.0F - thirdAmount))
            );
      }

      if (thirdAmount > 0.001F && entry.itemName != null) {
         Fonts.SF_BOLD.drawString(entry.itemName, x, amount + 4.0F * (1.0F - thirdAmount), 6.0F, NumberFormatUtil.rgbaFloat(255, 255, 255, value * thirdAmount));
      }
   }

   public static final class ItemState {
      public final AnimationModel animModel = new AnimationModel();
      public final AnimationModel animModel2 = new AnimationModel();
      public int posY;
      public int posX = 1;
   }

    public static final class DisplayEntry {
      public final ServerHelperModule.ServerItem state;
      public final int keyCode;
      public final int posY2;
      public final float iconScale;
      public float itemWidth;
      public float posY3;
      public String itemName;

      public DisplayEntry(ServerHelperModule.ServerItem item, int count, int amount, float scale) {
         this.state = item;
         this.keyCode = count;
         this.posY2 = amount;
         this.iconScale = scale;
      }
   }
}
