package fun.shpak.util.render;
import fun.shpak.render.*;
import fun.shpak.module.api.Module;
import fun.shpak.module.api.Category;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import fun.shpak.event.EventRender2D;
import fun.shpak.module.player.StructuresModule;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.module.player.StructuresModule.StructureRenderInfo;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.StructureTimerOverlay.OverlayEntry;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.StopwatchTimer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public final class StructureTimerOverlay implements DraggableOverlay {

   public static final ItemStack PREVIEW_STACK = Items.NETHERITE_SCRAP.getDefaultStack();

   public final Map<BlockPos, fun.shpak.util.render.StructureTimerOverlay.OverlayEntry> overlayEntriesMap = new LinkedHashMap<>();
   public final List<fun.shpak.util.render.StructureTimerOverlay.OverlayEntry> overlayEntries = new ArrayList<>();
   public final AnimationModel visibilityAnimation = new AnimationModel();

   public void render(HudElementAnchor hudElementAnchor, EventRender2D event) {
      if (DraggableOverlay.client.player != null) {
         this.updateStructureTimers();
         this.animateEntries();
         int index = DraggableOverlay.client.currentScreen instanceof ChatScreen && this.overlayEntries.isEmpty() ? 1 : 0;
         this.visibilityAnimation.advance();
         this.visibilityAnimation.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.2F : 0.14F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
         float posX3 = Math.clamp(this.visibilityAnimation.getValue(), 0.0F, 1.0F);
         hudElementAnchor.elementVisible = ((((this.overlayEntries.isEmpty() && !(posX3 > 0.01F) ? 0 : 1)) & 1) != 0);
         if (!hudElementAnchor.elementVisible) {
            hudElementAnchor.elementSize.set(0.0F, 0.0F);
         } else {
            float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
            float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
            float amount = 0.0F;
            float computedAmount = 0.0F;
            if (this.overlayEntries.isEmpty()) {
               float speed = this.getSpeed(null, PREVIEW_STACK, "Трапка", "15с", x, y, posX3);
               amount = speed;
               computedAmount = 12.0F;
            } else {
               for (int computedIndex = 0; computedIndex < this.overlayEntries.size(); computedIndex++) {
                  fun.shpak.util.render.StructureTimerOverlay.OverlayEntry overlayEntry = this.overlayEntries.get(computedIndex);
                  float currentValue = computedIndex * 14.0F;
                  if (!overlayEntry.isPositionInitialized) {
                     overlayEntry.scaleAnimation.setValue(currentValue);
                     overlayEntry.isPositionInitialized = true;
                  } else {
                     overlayEntry.scaleAnimation.animate(currentValue, 0.18F, EasingFunctions.easeOutCubic, true);
                  }

                  float computedPosX3 = Math.clamp(overlayEntry.slideAnimation.getValue(), 0.0F, 1.0F);
                  float value = 4.5F * (1.0F - Math.clamp(overlayEntry.alphaAnimation.getValue(), 0.0F, 1.0F));
                  float computedValue = y + overlayEntry.scaleAnimation.getValue();
                  float computedSpeed = this.getSpeed(overlayEntry, overlayEntry.itemStack, overlayEntry.title, overlayEntry.PREVIEW_ITEM, x - value, computedValue, computedPosX3);
                  amount = Math.max(amount, computedSpeed);
                  computedAmount = Math.max(computedAmount, overlayEntry.scaleAnimation.getValue() + 12.0F);
               }
            }

            hudElementAnchor.elementSize.set(amount, computedAmount);
            Render2D.setupRender();
            if (this.overlayEntries.isEmpty()) {
               ItemIconRenderer.render(event.getDrawContext(), PREVIEW_STACK, x + 3.5F + 3.5F, y + 6.0F, 0.4375F, posX3);
            }

            for (fun.shpak.util.render.StructureTimerOverlay.OverlayEntry firstOverlayEntry : this.overlayEntries) {
               if (!(firstOverlayEntry.displayAlpha <= 0.001F)) {
                  ItemIconRenderer.render(event.getDrawContext(), firstOverlayEntry.itemStack, firstOverlayEntry.layoutY, firstOverlayEntry.displayWidth, 0.4375F, firstOverlayEntry.displayAlpha);
               }
            }
         }
      }
   }

   public void reset() {
      this.overlayEntriesMap.clear();
      this.overlayEntries.clear();
      this.visibilityAnimation.setValue(0.0);
   }

   public float getSpeed(fun.shpak.util.render.StructureTimerOverlay.OverlayEntry overlayEntry, ItemStack itemStack, String text, String inputText, float x, float y, float posX3) {
      float textWidth = Fonts.SF_BOLD.getStringWidth(text, 5.6F);
      float computedTextWidth = Fonts.SF_BOLD.getStringWidth(" закончится через ", 5.6F);
      float firstTextWidth = Fonts.SF_BOLD.getStringWidth(inputText, 5.6F);
      float width = 14.0F + textWidth + computedTextWidth + firstTextWidth + 3.5F;
      if (overlayEntry != null) {
         overlayEntry.displayAlpha = posX3;
      }

      if (posX3 <= 0.001F) {
         return width;
      }

      float computedX = x + 3.5F + 7.0F + 3.5F;
      float computedY = Fonts.SF_BOLD.getRightAlignedX("A0", y + 6.0F, 5.6F);
      ArmorStatusOverlay.renderBorder(x, y, width, 12.0F, posX3, 4.0F);
      Fonts.SF_BOLD.drawString(text, computedX, computedY, 5.6F, ArmorStatusOverlay.getTextColor(posX3));
      Fonts.SF_BOLD.drawString(" закончится через ", computedX + textWidth, computedY, 5.6F, ArmorStatusOverlay.getSecondaryTextColor(posX3));
      Fonts.SF_BOLD.drawString(inputText, computedX + textWidth + computedTextWidth, computedY, 5.6F, NumberFormatUtil.colorWithAlpha(posX3));
      if (overlayEntry != null) {
         overlayEntry.layoutY = x + 3.5F + 3.5F;
         overlayEntry.displayWidth = y + 6.0F;
      }

      return width;
   }

   public void updateStructureTimers() {
      for (fun.shpak.util.render.StructureTimerOverlay.OverlayEntry overlayEntry : this.overlayEntriesMap.values()) {
         overlayEntry.active = false;
      }

      for (StructureRenderInfo structureRenderInfo : StructuresModule.INSTANCE.getStructureRenderInfos()) {
         fun.shpak.util.render.StructureTimerOverlay.OverlayEntry computedOverlayEntry = this.overlayEntriesMap.computeIfAbsent(structureRenderInfo.key(), fun.shpak.util.render.StructureTimerOverlay.OverlayEntry::new);
         computedOverlayEntry.title = structureRenderInfo.title();
         computedOverlayEntry.itemStack = structureRenderInfo.icon();
         computedOverlayEntry.PREVIEW_ITEM = StructuresModule.formatRemainingTime(structureRenderInfo.remainingMs());
         computedOverlayEntry.active = true;
      }
   }

   public void animateEntries() {
      this.overlayEntries.clear();
      int index = 0;
      long elapsedMillis = StopwatchTimer.getElapsedMillis();
      Iterator iterator = this.overlayEntriesMap.values().iterator();

      while (iterator.hasNext()) {
         fun.shpak.util.render.StructureTimerOverlay.OverlayEntry overlayEntry = (fun.shpak.util.render.StructureTimerOverlay.OverlayEntry)iterator.next();
         overlayEntry.slideAnimation.advance();
         overlayEntry.alphaAnimation.advance();
         overlayEntry.scaleAnimation.advance();
         if (overlayEntry.active != overlayEntry.prevActive) {
            overlayEntry.prevActive = overlayEntry.active;
            overlayEntry.active2 = overlayEntry.active;
            if (overlayEntry.active) {
               long value = overlayEntry.slideAnimation.getValue() > 0.01F ? 0L : Math.min(index++ * 20L, 70L);
               overlayEntry.exitAtMillis = elapsedMillis + value;
            } else {
               overlayEntry.slideAnimation.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
               overlayEntry.alphaAnimation.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
            }
         }

         if (overlayEntry.active2 && elapsedMillis >= overlayEntry.exitAtMillis) {
            overlayEntry.active2 = false;
            overlayEntry.slideAnimation.animateEasing(1.0, 0.15F, EasingFunctions.easeOutCubic);
            overlayEntry.alphaAnimation.animateEasing(1.0, 0.22F, EasingFunctions.easeOutQuint);
         }

         if (!overlayEntry.active && !overlayEntry.slideAnimation.isAnimating() && !overlayEntry.alphaAnimation.isAnimating() && overlayEntry.slideAnimation.getValue() <= 0.01F) {
            iterator.remove();
         } else {
            this.overlayEntries.add(overlayEntry);
         }
      }
   }

    public static final class OverlayEntry {
      public final BlockPos blockPosition;
      public final AnimationModel slideAnimation = new AnimationModel();
      public final AnimationModel alphaAnimation = new AnimationModel();
      public final AnimationModel scaleAnimation = new AnimationModel();
      public ItemStack itemStack = ItemStack.EMPTY;
      public String title = "";
      public String PREVIEW_ITEM = "";
      public float layoutY;
      public float displayWidth;
      public float displayAlpha;
      public boolean active;
      public boolean prevActive;
      public boolean active2;
      public boolean isPositionInitialized;
      public long exitAtMillis;

      public OverlayEntry(BlockPos blockPos) {
         this.blockPosition = blockPos;
         this.slideAnimation.setValue(0.0);
         this.alphaAnimation.setValue(0.0);
         this.scaleAnimation.setValue(0.0);
      }
   }
}
