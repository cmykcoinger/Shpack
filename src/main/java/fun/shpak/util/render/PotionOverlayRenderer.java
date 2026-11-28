package fun.shpak.util.render;
import net.minecraft.util.Identifier;

import fun.shpak.event.EventRender2D;
import fun.shpak.util.render.PotionOverlayRenderer.PotionEntry;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.StopwatchTimer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;

public final class PotionOverlayRenderer implements DraggableOverlay {
   public final Map<RegistryEntry<StatusEffect>, PotionEntry> potionEntryMap = new LinkedHashMap<>();
   public final List<PotionEntry> activePotions = new ArrayList<>();
   public final List<PotionEntry> visiblePotions = new ArrayList<>();
   public final AnimationModel widthAnimation = new AnimationModel();
   public final AnimationModel heightAnimation = new AnimationModel();
   public final AnimationModel alphaAnimation = new AnimationModel();
   public ClientPlayerEntity player;
   public int previousCount = Integer.MIN_VALUE;
   public boolean overlayEnabled;
   public boolean compactMode;

   public void reset() {
      this.potionEntryMap.clear();
      this.activePotions.clear();
      this.visiblePotions.clear();
      this.widthAnimation.setValue(0.0);
      this.heightAnimation.setValue(23.0);
      this.alphaAnimation.setValue(0.0);
      this.compactMode = false;
      this.player = null;
      this.previousCount = Integer.MIN_VALUE;
      this.overlayEnabled = false;
   }

   public void render(HudElementAnchor hudElementAnchor, EventRender2D event) {
      if (DraggableOverlay.client.player != null) {
         if (this.player != DraggableOverlay.client.player || this.previousCount != DraggableOverlay.client.player.age) {
            this.updateEffects();
         }

         this.animateEntries();
         boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
         int index = !enabled && this.visiblePotions.isEmpty() ? 0 : 1;
         this.alphaAnimation.advance();
         this.alphaAnimation
            .animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.2F : 0.14F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
         float alpha = Math.clamp(this.alphaAnimation.getValue(), 0.0F, 1.0F);
         hudElementAnchor.elementVisible = ((((index == 0 && !this.alphaAnimation.isAnimating() && !(alpha > 0.01F) ? 0 : 1)) & 1) != 0);
         if (!hudElementAnchor.elementVisible) {
            hudElementAnchor.elementSize.set(0.0F, 0.0F);
            this.compactMode = false;
         } else {
            float currentValue = 90.0F;

            for (PotionEntry potionEntry : this.visiblePotions) {
               float textWidth = Fonts.SF_BOLD.getStringWidth(potionEntry.name, 5.6F);
               float computedTextWidth = potionEntry.color > 1 ? 1.0F + Fonts.SF_BOLD.getStringWidth(potionEntry.amplifierText, 5.6F) : 0.0F;
               float firstTextWidth = Fonts.SF_BOLD.getStringWidth(potionEntry.durationText, 5.6F);
               currentValue = Math.max(currentValue, 28.0F + textWidth + computedTextWidth + firstTextWidth);
            }

            if (!this.overlayEnabled) {
               this.widthAnimation.setValue(currentValue);
               this.overlayEnabled = true;
            } else {
               this.widthAnimation.advance();
               if (Math.abs(this.widthAnimation.getTargetValue() - currentValue) > 0.1F) {
                  this.widthAnimation.animateEasing(currentValue, 0.15F, EasingFunctions.easeOutCubic);
               }
            }

            for (int computedIndex = 0; computedIndex < this.visiblePotions.size(); computedIndex++) {
               PotionEntry computedPotionEntry = this.visiblePotions.get(computedIndex);
               if (!computedPotionEntry.exiting) {
                  computedPotionEntry.alphaAnim.setValue(computedIndex * 11.0F);
                  computedPotionEntry.exiting = true;
               } else {
                  computedPotionEntry.alphaAnim.animate(computedIndex * 11.0F, 0.18F, EasingFunctions.easeOutCubic, true);
               }
            }

            if (!this.compactMode) {
               this.heightAnimation.setValue(23.0);
               this.compactMode = true;
            }

            this.heightAnimation.advance();
            this.heightAnimation.animate(23.0F + this.visiblePotions.size() * 11.0F, 0.2F, EasingFunctions.easeOutCubic, true);
            float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
            float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
            float width = this.widthAnimation.getValue();
            float height = this.heightAnimation.getValue();
            hudElementAnchor.elementSize.set(width, height);
            ArmorStatusOverlay.renderWatermarkBackground(x, y, width, height, alpha);
            Fonts.SF_BOLD.drawString("Potions", x + 6.0F, y + 6.0F, 6.2F, ArmorStatusOverlay.getTextColor(alpha));
            Fonts.fontBold2.drawString("\ue207", x + width - 12.0F, y + 5.75F, 7.5F, NumberFormatUtil.colorWithAlpha(alpha));
            if (!this.visiblePotions.isEmpty()) {
               ScissorUtil.pushRoundedScissor(x + 4.0F, y + 18.0F, width - 8.0F, Math.max(0.0F, height - 20.0F), 2.0F);

               try {
                  for (PotionEntry firstPotionEntry : this.visiblePotions) {
                     float value = alpha * Math.clamp(firstPotionEntry.yOffsetAnim.getValue(), 0.0F, 1.0F);
                     if (value <= 0.001F) {
                        firstPotionEntry.displayAlpha = 0.0F;
                     } else {
                        float computedValue = Math.clamp(firstPotionEntry.slideAnim.getValue(), 0.0F, 1.0F);
                        float amount = 4.5F * (1.0F - computedValue);
                        float firstValue = y + 18.0F + firstPotionEntry.alphaAnim.getValue();
                        float computedX = x + 6.0F - amount;
                        float secondTextWidth = Fonts.SF_BOLD.getStringWidth(firstPotionEntry.name, 5.6F);
                        float computedAmount = x + width - 11.5F;
                        float firstAmount = computedAmount - 3.5F;
                        float thirdTextWidth = Fonts.SF_BOLD.getStringWidth(firstPotionEntry.durationText, 5.6F);
                        int color = firstPotionEntry.active ? NumberFormatUtil.rgbaFloat(235, 61, 70, value) : ArmorStatusOverlay.getTextColor(value);
                        int computedColor = firstPotionEntry.active ? NumberFormatUtil.rgbaFloat(178, 48, 57, value) : ArmorStatusOverlay.getSecondaryTextColor(value);
                        Fonts.SF_BOLD.drawString(firstPotionEntry.name, computedX, firstValue + 4.0F, 5.6F, color);
                        if (firstPotionEntry.color > 1) {
                           Fonts.SF_BOLD.drawString(firstPotionEntry.amplifierText, computedX + secondTextWidth + 1.0F, firstValue + 4.0F, 5.6F, computedColor);
                        }

                        Fonts.SF_BOLD.drawString(firstPotionEntry.durationText, firstAmount - 2.5F - thirdTextWidth + amount, firstValue + 4.0F, 5.6F, computedColor);
                        Render2D.drawQuad(firstAmount + amount, firstValue + 6.4F, 0.5F, 2.0F, ArmorStatusOverlay.calculatePulseAlpha(value));
                        firstPotionEntry.layoutX = computedAmount + amount;
                        firstPotionEntry.layoutY = firstValue + 3.9F;
                        firstPotionEntry.displayAlpha = value;
                     }
                  }
               } finally {
                  ScissorUtil.popScissor();
               }

               Render2D.setupRender();
               DrawContext drawContext = event.getDrawContext();
               float window = 2.0F / (float)DraggableOverlay.client.getWindow().getScaleFactor();

               for (PotionEntry secondPotionEntry : this.visiblePotions) {
                  if (!(secondPotionEntry.displayAlpha <= 0.001F)) {
                     MatrixStack matrices = drawContext.getMatrices();
                     matrices.push();
                     matrices.scale(window, window, 1.0F);
                     matrices.translate(Render2D.scaleX(secondPotionEntry.layoutX), Render2D.scaleY(secondPotionEntry.layoutY), 0.0F);
                     matrices.scale(0.5833333F * Render2D.getRenderScale(), 0.5833333F * Render2D.getRenderScale(), 1.0F);
                     StatusEffectIconRenderer.drawEffectIcon(drawContext, secondPotionEntry.icon, 0, 0, 12, 12, NumberFormatUtil.getHeight(255, secondPotionEntry.displayAlpha));
                     matrices.pop();
                  }
               }

               drawContext.draw();
            }
         }
      }
   }

   public void updateEffectEntry(PotionEntry potionEntry, StatusEffectInstance statusEffectInstance) {
      int durationSeconds = statusEffectInstance.isInfinite()
         ? -1
         : Math.max(0, (int)Math.ceil(statusEffectInstance.getDuration() / Math.max(1.0F, DraggableOverlay.client.world.getTickManager().getTickRate())));
      if (durationSeconds != potionEntry.durationSeconds) {
         potionEntry.durationSeconds = durationSeconds;
         if (durationSeconds < 0) {
            potionEntry.durationText = "∞";
         } else if (durationSeconds < 60) {
            potionEntry.durationText = durationSeconds + "s";
         } else {
            potionEntry.durationText = durationSeconds / 60 + "m " + durationSeconds % 60 + "s";
         }
      }
   }

   public void updateEffects() {
      if (this.player != DraggableOverlay.client.player) {
         this.potionEntryMap.clear();
         this.activePotions.clear();
         this.visiblePotions.clear();
         this.overlayEnabled = false;
      }

      this.player = DraggableOverlay.client.player;
      this.previousCount = DraggableOverlay.client.player.age;

      for (PotionEntry potionEntry : this.potionEntryMap.values()) {
         potionEntry.prevActive = false;
      }

      for (StatusEffectInstance statusEffectInstance : DraggableOverlay.client.player.getStatusEffects()) {
         if (statusEffectInstance.isInfinite() || statusEffectInstance.getDuration() > 0) {
            RegistryEntry effect = statusEffectInstance.getEffectType();
            PotionEntry computedPotionEntry = this.potionEntryMap.get(effect);
            if (computedPotionEntry == null) {
               computedPotionEntry = new PotionEntry(effect, StatusEffectIconRenderer.getEffectTexture(effect));
               this.potionEntryMap.put(effect, computedPotionEntry);
               this.activePotions.add(computedPotionEntry);
            }

            computedPotionEntry.name = ((StatusEffect)effect.value()).getName().getString();
            computedPotionEntry.color = statusEffectInstance.getAmplifier() + 1;
            computedPotionEntry.amplifierText = computedPotionEntry.color > 1 ? Integer.toString(computedPotionEntry.color) : "";
            computedPotionEntry.active = ((((((StatusEffect)effect.value()).getCategory() == StatusEffectCategory.HARMFUL ? 1 : 0)) & 1) != 0);
            computedPotionEntry.prevActive = true;
            this.updateEffectEntry(computedPotionEntry, statusEffectInstance);
         }
      }
   }

   public void animateEntries() {
      this.visiblePotions.clear();
      int index = 0;
      long elapsedMillis = StopwatchTimer.getElapsedMillis();
      int computedIndex = 0;

      while (computedIndex < this.activePotions.size()) {
         PotionEntry potionEntry = this.activePotions.get(computedIndex);
         potionEntry.yOffsetAnim.advance();
         potionEntry.slideAnim.advance();
         potionEntry.alphaAnim.advance();
         if (potionEntry.prevActive != potionEntry.initialized) {
            potionEntry.initialized = potionEntry.prevActive;
            potionEntry.hasDuration = potionEntry.prevActive;
            if (potionEntry.prevActive) {
               long value = potionEntry.yOffsetAnim.getValue() > 0.01F ? 0L : Math.min(index++ * 20L, 70L);
               potionEntry.exitAtMillis = elapsedMillis + value;
            } else {
               potionEntry.yOffsetAnim.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
               potionEntry.slideAnim.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
            }
         }

         if (potionEntry.hasDuration && elapsedMillis >= potionEntry.exitAtMillis) {
            potionEntry.hasDuration = false;
            potionEntry.yOffsetAnim.animateEasing(1.0, 0.15F, EasingFunctions.easeOutCubic);
            potionEntry.slideAnim.animateEasing(1.0, 0.22F, EasingFunctions.easeOutQuint);
         }

         if (!potionEntry.prevActive && !potionEntry.yOffsetAnim.isAnimating() && !potionEntry.slideAnim.isAnimating() && potionEntry.yOffsetAnim.getValue() <= 0.01F) {
            this.potionEntryMap.remove(potionEntry.effect);
            this.activePotions.remove(computedIndex);
         } else {
            this.visiblePotions.add(potionEntry);
            computedIndex++;
         }
      }
   }

public static final class PotionEntry {
   public final RegistryEntry<StatusEffect> effect;
   public final Identifier icon;
   public final AnimationModel yOffsetAnim = new AnimationModel();
   public final AnimationModel slideAnim = new AnimationModel();
   public final AnimationModel alphaAnim = new AnimationModel();
   public String name = "";
   public String durationText = "0s";
   public String amplifierText = "";
   public int color = 1;
   public int durationSeconds = Integer.MIN_VALUE;
   public float layoutX;
   public float layoutY;
   public float displayAlpha;
   public boolean active;
   public boolean prevActive;
   public boolean initialized;
   public boolean hasDuration;
   public boolean exiting;
   public long exitAtMillis;

   public PotionEntry(RegistryEntry<StatusEffect> inputEffect, Identifier inputIcon) {
      this.effect = inputEffect;
      this.icon = inputIcon;
      this.yOffsetAnim.setValue(0.0);
      this.slideAnim.setValue(0.0);
      this.alphaAnim.setValue(0.0);
   }
}

}
