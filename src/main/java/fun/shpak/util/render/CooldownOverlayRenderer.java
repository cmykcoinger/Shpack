package fun.shpak.util.render;
import fun.shpak.render.*;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import fun.shpak.event.EventRender2D;
import fun.shpak.util.system.TextFormatParser;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.util.render.CooldownOverlayRenderer.CooldownEntry;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.StopwatchTimer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.ItemCooldownManager.Entry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.Identifier;

public final class CooldownOverlayRenderer implements DraggableOverlay {
   public final Map<Identifier, CooldownEntry> cooldownMap = new LinkedHashMap<>();
   public final Map<Identifier, ItemStack> activeCooldowns = new LinkedHashMap<>();
   public final Map<Identifier, ItemStack> cooldownCache = new LinkedHashMap<>();
   public final Set<Identifier> activeSet = new HashSet<>();
   public final List<ItemStack> cooldownItems = new ArrayList<>(38);
   public final List<CooldownEntry> cooldownList = new ArrayList<>();
   public final List<CooldownEntry> cooldownEntries = new ArrayList<>();
   public final AnimationModel yAnim = new AnimationModel();
   public final AnimationModel yAnim2 = new AnimationModel();
   public final AnimationModel yAnim3 = new AnimationModel();
   public ClientPlayerEntity player;
   public ItemCooldownManager cooldownManager;
   public ScreenHandler screenHandler;
   public int itemSlotX = Integer.MIN_VALUE;
   public int itemSlotY = Integer.MIN_VALUE;
   public int itemCooldownTicks = -1;
   public boolean cooldownActive;
   public boolean cooldownVisible;

   public void renderCooldownStack(ItemStack itemStack) {
      if (DraggableOverlay.client.player != null && itemStack != null && !itemStack.isEmpty() && !isBlacklisted(itemStack)) {
         ItemCooldownManager computedCooldownManager = DraggableOverlay.client.player.getItemCooldownManager();
         if (this.player != null && DraggableOverlay.client.player != this.player || this.cooldownManager != null && computedCooldownManager != this.cooldownManager) {
            this.reset();
         }

         this.player = DraggableOverlay.client.player;
         this.cooldownManager = computedCooldownManager;
         Identifier group = computedCooldownManager.getGroup(itemStack);
         this.cooldownCache.put(group, itemStack.copy());
         this.activeCooldowns.put(group, itemStack.copy());
      }
   }

   public void clearEntries() {
      this.cooldownMap.clear();
      this.activeSet.clear();
      this.cooldownItems.clear();
      this.cooldownList.clear();
      this.cooldownEntries.clear();
      this.yAnim.setValue(0.0);
      this.yAnim2.setValue(23.0);
      this.yAnim3.setValue(0.0);
      this.cooldownVisible = false;
      this.itemSlotX = Integer.MIN_VALUE;
      this.itemSlotY = Integer.MIN_VALUE;
      this.itemCooldownTicks = -1;
      this.cooldownActive = false;
   }

   public void reset() {
      this.clearEntries();
      this.activeCooldowns.clear();
      this.cooldownCache.clear();
      this.player = null;
      this.cooldownManager = null;
      this.screenHandler = null;
   }

   public void render(HudElementAnchor hudElementAnchor, EventRender2D event) {
      if (DraggableOverlay.client.player != null) {
         ItemCooldownManager computedCooldownManager = DraggableOverlay.client.player.getItemCooldownManager();
         PlayerScreenHandler computedScreenHandler = DraggableOverlay.client.player.playerScreenHandler;
         int computedItemSlotY = computedScreenHandler.getRevision();
         if (DraggableOverlay.client.player != this.player
            || computedCooldownManager != this.cooldownManager
            || computedScreenHandler != this.screenHandler
            || computedCooldownManager.tick != this.itemSlotX
            || computedItemSlotY != this.itemSlotY
            || computedCooldownManager.entries.size() != this.itemCooldownTicks) {
            this.updateItems(computedCooldownManager, computedScreenHandler, computedItemSlotY);
         }

         this.animateEntries();
         boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
         int index = !enabled && this.cooldownEntries.isEmpty() ? 0 : 1;
         this.yAnim3.advance();
         this.yAnim3.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.2F : 0.14F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
         float alpha = Math.clamp(this.yAnim3.getValue(), 0.0F, 1.0F);
         hudElementAnchor.elementVisible = ((((index == 0 && !this.yAnim3.isAnimating() && !(alpha > 0.01F) ? 0 : 1)) & 1) != 0);
         if (!hudElementAnchor.elementVisible) {
            hudElementAnchor.elementSize.set(0.0F, 0.0F);
            this.cooldownVisible = false;
         } else {
            float currentValue = 90.0F;

            for (CooldownEntry cooldownEntry : this.cooldownEntries) {
               float textWidth = Fonts.SF_BOLD.getStringWidth(cooldownEntry.displayName, 5.6F);
               float computedTextWidth = Fonts.SF_BOLD.getStringWidth(cooldownEntry.cooldownText, 5.6F);
               currentValue = Math.max(currentValue, 28.0F + textWidth + computedTextWidth);
            }

            if (!this.cooldownActive) {
               this.yAnim.setValue(currentValue);
               this.cooldownActive = true;
            } else {
               this.yAnim.advance();
               if (Math.abs(this.yAnim.getTargetValue() - currentValue) > 0.1F) {
                  this.yAnim.animateEasing(currentValue, 0.15F, EasingFunctions.easeOutCubic);
               }
            }

            for (int computedIndex = 0; computedIndex < this.cooldownEntries.size(); computedIndex++) {
               CooldownEntry computedCooldownEntry = this.cooldownEntries.get(computedIndex);
               if (!computedCooldownEntry.exiting) {
                  computedCooldownEntry.animModel.setValue(computedIndex * 11.0F);
                  computedCooldownEntry.exiting = true;
               } else {
                  computedCooldownEntry.animModel.animate(computedIndex * 11.0F, 0.18F, EasingFunctions.easeOutCubic, true);
               }
            }

            if (!this.cooldownVisible) {
               this.yAnim2.setValue(23.0);
               this.cooldownVisible = true;
            }

            this.yAnim2.advance();
            this.yAnim2.animate(23.0F + this.cooldownEntries.size() * 11.0F, 0.2F, EasingFunctions.easeOutCubic, true);
            float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
            float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
            float width = this.yAnim.getValue();
            float height = this.yAnim2.getValue();
            hudElementAnchor.elementSize.set(width, height);
            ArmorStatusOverlay.renderWatermarkBackground(x, y, width, height, alpha);
            Fonts.SF_BOLD.drawString("Cooldowns", x + 6.0F, y + 6.0F, 6.2F, ArmorStatusOverlay.getTextColor(alpha));
            Fonts.fontBold2.drawString("\ue208", x + width - 11.5F, y + 6.2F, 6.5F, NumberFormatUtil.colorWithAlpha(alpha));
            if (!this.cooldownEntries.isEmpty()) {
               ScissorUtil.pushRoundedScissor(x + 4.0F, y + 18.0F, width - 8.0F, Math.max(0.0F, height - 20.0F), 2.0F);

               try {
                  for (CooldownEntry firstCooldownEntry : this.cooldownEntries) {
                     float value = alpha * Math.clamp(firstCooldownEntry.alphaAnimation.getValue(), 0.0F, 1.0F);
                     if (!(value <= 0.001F)) {
                        float computedValue = Math.clamp(firstCooldownEntry.scaleAnimation.getValue(), 0.0F, 1.0F);
                        float amount = 4.5F * (1.0F - computedValue);
                        float firstValue = y + 18.0F + firstCooldownEntry.animModel.getValue();
                        float computedAmount = x + width - 11.5F;
                        float firstAmount = computedAmount - 3.5F;
                        float firstTextWidth = Fonts.SF_BOLD.getStringWidth(firstCooldownEntry.cooldownText, 5.6F);
                        Fonts.SF_BOLD.drawString(firstCooldownEntry.displayName, x + 6.0F - amount, firstValue + 4.0F, 5.6F, ArmorStatusOverlay.getTextColor(value));
                        Fonts.SF_BOLD
                           .drawString(firstCooldownEntry.cooldownText, firstAmount - 2.5F - firstTextWidth + amount, firstValue + 4.0F, 5.6F, ArmorStatusOverlay.getSecondaryTextColor(value));
                        Render2D.drawQuad(firstAmount + amount, firstValue + 6.4F, 0.5F, 2.0F, ArmorStatusOverlay.calculatePulseAlpha(value));
                        firstCooldownEntry.layoutX = computedAmount + amount + 3.5F;
                        firstCooldownEntry.layoutY = firstValue + 7.4F;
                        firstCooldownEntry.displayAlpha = value;
                     }
                  }
               } finally {
                  ScissorUtil.popScissor();
               }

               Render2D.setupRender();

               for (CooldownEntry secondCooldownEntry : this.cooldownEntries) {
                  if (!(secondCooldownEntry.displayAlpha <= 0.001F)) {
                     ItemIconRenderer.render(event.getDrawContext(), secondCooldownEntry.itemStack, secondCooldownEntry.layoutX, secondCooldownEntry.layoutY, 0.4375F, secondCooldownEntry.displayAlpha);
                  }
               }
            }
         }
      }
   }

   public float getRemainingCooldownSeconds(Item item) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null && item != null) {
         ItemCooldownManager itemCooldownManager = DraggableOverlay.client.player.getItemCooldownManager();
         ItemStack defaultStack = item.getDefaultStack();
         if (!itemCooldownManager.isCoolingDown(defaultStack)) {
            return -1.0F;
         }

         Identifier group = itemCooldownManager.getGroup(defaultStack);
         Entry entry = (Entry)itemCooldownManager.entries.get(group);
         if (entry == null) {
            return -1.0F;
         }

         int index = entry.endTick - itemCooldownManager.tick;
         return index <= 0 ? -1.0F : index / Math.max(1.0F, DraggableOverlay.client.world.getTickManager().getTickRate());
      } else {
         return -1.0F;
      }
   }

   public static boolean isBlacklisted(ItemStack itemStack) {
      return itemStack != null && !itemStack.isEmpty() ? itemStack.isOf(Items.CROSSBOW) || itemStack.isOf(Items.MACE) || itemStack.isOf(Items.TRIDENT) : true;
   }

   public static String getFormattedItemName(ItemStack itemStack) {
      StringBuilder builder = new StringBuilder();
      int[] intValues = new int[]{Integer.MIN_VALUE};
      itemStack.getName().asOrderedText().accept((index, style, inputIndex) -> {
         int color = style.getColor() == null ? 16777215 : style.getColor().getRgb();
         if (intValues[0] != color) {
            builder.append(TextFormatParser.rgbTag(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF));
            intValues[0] = color;
         }

         builder.appendCodePoint(inputIndex);
         return true;
      });
      return builder.isEmpty() ? itemStack.getName().getString() : builder.toString();
   }

   public int collectCooldownItem(ItemCooldownManager itemCooldownManager, ItemStack itemStack, int state) {
      if (!itemStack.isEmpty() && !isBlacklisted(itemStack) && itemCooldownManager.isCoolingDown(itemStack)) {
         Identifier group = itemCooldownManager.getGroup(itemStack);
         if (!this.activeSet.add(group)) {
            return state;
         }

         Entry entry = (Entry)itemCooldownManager.entries.get(group);
         if (entry == null) {
            return state;
         }

         int index = entry.endTick - itemCooldownManager.tick;
         if (index <= 0) {
            return state;
         }

         CooldownEntry cooldownEntry = this.cooldownMap.computeIfAbsent(group, CooldownEntry::new);
         int computedIndex = !cooldownEntry.itemStack.isEmpty() && ItemStack.areItemsAndComponentsEqual(cooldownEntry.itemStack, itemStack) ? 0 : 1;
         if (computedIndex != 0 || cooldownEntry.itemStack.getCount() != itemStack.getCount()) {
            cooldownEntry.itemStack = itemStack.copy();
            if (computedIndex != 0) {
               cooldownEntry.displayName = getFormattedItemName(itemStack);
            }
         }

         int tickManager = Math.max(0, (int)Math.ceil(index / Math.max(1.0F, DraggableOverlay.client.world.getTickManager().getTickRate())));
         if (tickManager != cooldownEntry.lastProcessedTick) {
            cooldownEntry.lastProcessedTick = tickManager;
            cooldownEntry.cooldownText = tickManager < 60 ? tickManager + "s" : tickManager / 60 + "m " + tickManager % 60 + "s";
         }

         cooldownEntry.durationTicks = state;
         cooldownEntry.active = true;
         return state + 1;
      } else {
         return state;
      }
   }

   public void animateEntries() {
      this.cooldownEntries.clear();
      int index = 0;
      long elapsedMillis = StopwatchTimer.getElapsedMillis();
      int computedIndex = 0;

      while (computedIndex < this.cooldownList.size()) {
         CooldownEntry cooldownEntry = this.cooldownList.get(computedIndex);
         cooldownEntry.alphaAnimation.advance();
         cooldownEntry.scaleAnimation.advance();
         cooldownEntry.animModel.advance();
         if (cooldownEntry.active != cooldownEntry.active2) {
            cooldownEntry.active2 = cooldownEntry.active;
            cooldownEntry.wasActive = cooldownEntry.active;
            if (cooldownEntry.active) {
               long value = cooldownEntry.alphaAnimation.getValue() > 0.01F ? 0L : Math.min(index++ * 20L, 70L);
               cooldownEntry.exitAtMillis = elapsedMillis + value;
            } else {
               cooldownEntry.alphaAnimation.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
               cooldownEntry.scaleAnimation.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
            }
         }

         if (cooldownEntry.wasActive && elapsedMillis >= cooldownEntry.exitAtMillis) {
            cooldownEntry.wasActive = false;
            cooldownEntry.alphaAnimation.animateEasing(1.0, 0.15F, EasingFunctions.easeOutCubic);
            cooldownEntry.scaleAnimation.animateEasing(1.0, 0.22F, EasingFunctions.easeOutQuint);
         }

         if (!cooldownEntry.active && !cooldownEntry.alphaAnimation.isAnimating() && !cooldownEntry.scaleAnimation.isAnimating() && cooldownEntry.alphaAnimation.getValue() <= 0.01F) {
            this.cooldownMap.remove(cooldownEntry.id);
            this.cooldownCache.remove(cooldownEntry.id);
            this.cooldownList.remove(computedIndex);
         } else {
            this.cooldownEntries.add(cooldownEntry);
            computedIndex++;
         }
      }
   }

   public void updateItemCooldown(ItemCooldownManager itemCooldownManager, ItemStack itemStack) {
      if (!itemStack.isEmpty() && !isBlacklisted(itemStack)) {
         Identifier group = itemCooldownManager.getGroup(itemStack);
         ItemStack computedItemStack = this.activeCooldowns.get(group);
         if (computedItemStack == null || computedItemStack.getCount() != itemStack.getCount() || !ItemStack.areItemsAndComponentsEqual(computedItemStack, itemStack)) {
            this.activeCooldowns.put(group, itemStack.copy());
         }
      }
   }

   public void updateItems(ItemCooldownManager inputCooldownManager, ScreenHandler inputScreenHandler, int inputItemSlotY) {
      if (this.player != null && DraggableOverlay.client.player != this.player || this.cooldownManager != null && inputCooldownManager != this.cooldownManager) {
         this.cooldownMap.clear();
         this.activeCooldowns.clear();
         this.cooldownCache.clear();
         this.cooldownList.clear();
         this.cooldownEntries.clear();
         this.cooldownActive = false;
      }

      this.player = DraggableOverlay.client.player;
      this.cooldownManager = inputCooldownManager;
      this.screenHandler = inputScreenHandler;
      this.itemSlotX = inputCooldownManager.tick;
      this.itemSlotY = inputItemSlotY;
      this.itemCooldownTicks = inputCooldownManager.entries.size();

      for (CooldownEntry cooldownEntry : this.cooldownMap.values()) {
         cooldownEntry.active = false;
      }

      this.activeSet.clear();
      this.cooldownItems.clear();
      ItemStack mainHandStack = DraggableOverlay.client.player.getMainHandStack();
      ItemStack offHandStack = DraggableOverlay.client.player.getOffHandStack();
      if (!mainHandStack.isEmpty() && !isBlacklisted(mainHandStack)) {
         this.cooldownItems.add(mainHandStack);
      }

      if (!offHandStack.isEmpty() && !isBlacklisted(offHandStack)) {
         this.cooldownItems.add(offHandStack);
      }

      for (ItemStack itemStack : DraggableOverlay.client.player.getInventory().main) {
         if (!itemStack.isEmpty() && !isBlacklisted(itemStack)) {
            this.cooldownItems.add(itemStack);
         }
      }

      for (ItemStack firstItemStack : this.cooldownItems) {
         this.updateItemCooldown(inputCooldownManager, firstItemStack);
      }

      if (!offHandStack.isEmpty() && !isBlacklisted(offHandStack)) {
         this.updateItemCooldown(inputCooldownManager, offHandStack);
      }

      if (!mainHandStack.isEmpty() && !isBlacklisted(mainHandStack)) {
         this.updateItemCooldown(inputCooldownManager, mainHandStack);
      }

      int state = 0;

      for (ItemStack secondItemStack : this.cooldownCache.values()) {
         if (!isBlacklisted(secondItemStack)) {
            state = this.collectCooldownItem(inputCooldownManager, secondItemStack, state);
         }
      }

      for (ItemStack thirdItemStack : this.cooldownItems) {
         state = this.collectCooldownItem(inputCooldownManager, thirdItemStack, state);
      }

      for (ItemStack fourthItemStack : this.activeCooldowns.values()) {
         if (!isBlacklisted(fourthItemStack)) {
            state = this.collectCooldownItem(inputCooldownManager, fourthItemStack, state);
         }
      }

      this.cooldownList.clear();
      this.cooldownList.addAll(this.cooldownMap.values());
      this.cooldownItems.clear();
   }

    public static final class CooldownEntry {
      public final Identifier id;
      public final AnimationModel alphaAnimation = new AnimationModel();
      public final AnimationModel scaleAnimation = new AnimationModel();
      public final AnimationModel animModel = new AnimationModel();
      public ItemStack itemStack = ItemStack.EMPTY;
      public String displayName = "";
      public String cooldownText = "0s";
      public int lastProcessedTick = Integer.MIN_VALUE;
      public int durationTicks;
      public float layoutX;
      public float layoutY;
      public float displayAlpha;
      public boolean active;
      public boolean active2;
      public boolean wasActive;
      public boolean exiting;
      public long exitAtMillis;

      public CooldownEntry(Identifier inputId) {
         this.id = inputId;
         this.alphaAnimation.setValue(0.0);
         this.scaleAnimation.setValue(0.0);
         this.animModel.setValue(0.0);
      }
   }
}
