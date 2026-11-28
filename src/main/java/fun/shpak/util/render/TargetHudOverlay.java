package fun.shpak.util.render;

import fun.shpak.event.EventRender2D;
import fun.shpak.module.combat.AimBotModule;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.module.combat.TriggerBotModule;
import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.StopwatchTimer;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.util.Identifier;

public final class TargetHudOverlay implements DraggableOverlay {
   public final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{
      EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };
   public final int[] gradientColors = new int[4];
   public final AnimationModel yAnim = new AnimationModel();
   public final AnimationModel yAnim2 = new AnimationModel();
   public final AnimationModel yAnim3 = new AnimationModel();
   public final AnimationModel yAnim4 = new AnimationModel();
   public final AnimationModel yAnim5 = new AnimationModel();
   public final AnimationModel yAnim6 = new AnimationModel();
   public final AnimationModel yAnim7 = new AnimationModel();
   public final AnimationModel yAnim8 = new AnimationModel();
   public ItemStack activeItemStack = ItemStack.EMPTY;
   public String itemDurationText = "";
   public final AnimationModel[] armorAnimations = new AnimationModel[6];
   public final ItemStack[] targetArmorStacks = new ItemStack[6];
   public final ItemStack[] equippedItems = new ItemStack[6];
   public LivingEntity targetEntity;
   public long displayTimer;
   public long damageTimer;
   public long lastUpdateTimer;
   public int targetHealth = Integer.MIN_VALUE;
   public float healthProgress;
   public boolean isHurt;

   public TargetHudOverlay() {
      for (int index = 0; index < this.armorAnimations.length; index++) {
         this.armorAnimations[index] = new AnimationModel();
      }

      this.setTargetEntity();
   }

   public void render(HudElementAnchor hudElementAnchor, EventRender2D event) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         long computedDisplayTimer = StopwatchTimer.getElapsedMillis();
         this.updateTarget(computedDisplayTimer);
         int index = this.targetEntity != null && !this.targetEntity.isRemoved() && computedDisplayTimer - this.displayTimer < 450L ? 1 : 0;
         this.yAnim.advance();
         this.yAnim2.advance();
         this.yAnim.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.32F : 0.22F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
         this.yAnim2.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.36F : 0.2F, index != 0 ? EasingFunctions.easeOutQuint : EasingFunctions.easeInCubic, true);
         float value = Math.clamp(this.yAnim.getValue(), 0.0F, 1.0F);
         hudElementAnchor.elementVisible = ((((this.targetEntity == null || index == 0 && !this.yAnim.isAnimating() && !(value > 0.01F) ? 0 : 1)) & 1) != 0);
         if (!hudElementAnchor.elementVisible) {
            hudElementAnchor.elementSize.set(0.0F, 0.0F);
            if (index == 0) {
               this.setTargetEntity();
            }
         } else {
            hudElementAnchor.elementSize.set(98.0F, 30.0F);
            this.updateTargetAnimations(computedDisplayTimer);
            float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
            float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
            float computedValue = Math.clamp(this.yAnim2.getValue(), 0.0F, 1.0F);
            float alpha = value * Math.max(0.95F, computedValue);
            ArmorStatusOverlay.renderGlowRect(x, y, 98.0F, 30.0F, value, 4.5F);
            this.renderTargetHealthBar(x + 4.0F, y + 4.0F, alpha, event.getPartialTicks());
            this.drawActiveItem(x + 4.0F, y + 4.0F, alpha);
            float fontSize = 6.0F;
            float firstValue = Math.max(0.0F, this.yAnim5.getValue());
            long timestamp = Math.round(firstValue * 10.0);
            String text = "hp " + (firstValue >= 10000.0F ? String.format(Locale.ROOT, "%.2g", firstValue) : timestamp / 10L + "." + timestamp % 10L);
            float textWidth = Fonts.SF_BOLD.getStringWidth(text, fontSize);
            float computedX = x + 93.5F - textWidth;
            float amount = y + 7.5F;
            Fonts.SF_BOLD.drawString(text, computedX, Fonts.SF_BOLD.getRightAlignedX(text, amount, fontSize), fontSize, NumberFormatUtil.colorWithAlpha(alpha));
            String computedText = this.ellipsizeTargetText(this.getTargetHealthFormatted(), computedX - x - 33.0F, fontSize);
            Fonts.SF_BOLD
               .drawString(computedText, x + 30.0F, Fonts.SF_BOLD.getRightAlignedX(computedText, amount, fontSize), fontSize, NumberFormatUtil.rgbaFloat(242, 241, 246, alpha));
            Render2D.drawRect(x + 30.0F, y + 23.0F, 63.0F, 2.0F, NumberFormatUtil.colorWithAlpha(0.11F * alpha), 1.0F);
            float secondValue = 63.0F * Math.clamp(this.yAnim4.getValue(), 0.0F, 1.0F);
            if (secondValue > 0.01F) {
               this.gradientColors[0] = this.gradientColors[3] = NumberFormatUtil.multiplyAlpha(90, 0.35F * alpha);
               this.gradientColors[1] = this.gradientColors[2] = NumberFormatUtil.multiplyAlpha(0, 0.35F * alpha);
               Render2D.drawRoundedRectWithColors(x + 30.0F, y + 23.0F, secondValue, 2.0F, this.gradientColors, Math.min(1.0F, secondValue / 2.0F));
            }

            float thirdValue = 63.0F * Math.clamp(this.yAnim3.getValue(), 0.0F, 1.0F);
            if (thirdValue > 0.01F) {
               this.gradientColors[0] = this.gradientColors[3] = NumberFormatUtil.multiplyAlpha(90, alpha);
               this.gradientColors[1] = this.gradientColors[2] = NumberFormatUtil.multiplyAlpha(0, alpha);
               Render2D.drawRoundedRectWithColors(x + 30.0F, y + 23.0F, thirdValue, 2.0F, this.gradientColors, Math.min(1.0F, thirdValue / 2.0F));
            }

            float fourthValue = 63.0F * Math.clamp(this.yAnim6.getValue(), 0.0F, 1.0F);
            if (fourthValue > 0.01F) {
               this.gradientColors[0] = this.gradientColors[3] = NumberFormatUtil.rgbaFloat(222, 168, 72, alpha);
               this.gradientColors[1] = this.gradientColors[2] = NumberFormatUtil.rgbaFloat(255, 226, 148, alpha);
               Render2D.drawRoundedRectWithColors(x + 93.0F - fourthValue, y + 23.0F, fourthValue, 2.0F, this.gradientColors, Math.min(1.0F, fourthValue / 2.0F));
            }

            float currentValue = (computedX - x + 93.0F) / 2.0F;
            this.yAnim7.advance();
            if (this.yAnim7.getValue() == 0.0F) {
               this.yAnim7.setValue(currentValue);
            }

            this.yAnim7.animate(currentValue, 0.12F, EasingFunctions.easeOutCubic, true);
            this.drawArmorSlots(event.getDrawContext(), x, y, x + this.yAnim7.getValue(), alpha, computedDisplayTimer);
         }
      } else {
         this.setTargetEntity();
         hudElementAnchor.elementVisible = false;
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
      }
   }

   public void setTargetEntity() {
      this.targetEntity = null;
      this.yAnim8.setValue(0.0);
      this.activeItemStack = ItemStack.EMPTY;
      this.displayTimer = 0L;
      this.damageTimer = 0L;
      this.lastUpdateTimer = 0L;
      this.targetHealth = Integer.MIN_VALUE;
      this.isHurt = false;
      this.healthProgress = 0.0F;
      this.yAnim.setValue(0.0);
      this.yAnim2.setValue(0.0);
      this.yAnim3.setValue(0.0);
      this.yAnim4.setValue(0.0);
      this.yAnim5.setValue(0.0);
      this.yAnim6.setValue(0.0);
      this.yAnim7.setValue(0.0);

      for (int index = 0; index < this.ARMOR_SLOTS.length; index++) {
         this.targetArmorStacks[index] = ItemStack.EMPTY;
         this.equippedItems[index] = ItemStack.EMPTY;
         this.armorAnimations[index].setValue(1.0);
      }
   }

   public void updateTarget(long inputDisplayTimer) {
      Object computedTargetEntity = null;
      AttackAuraModule attackAuraModule = AttackAuraModule.INSTANCE;
      if (attackAuraModule != null && attackAuraModule.isEnabled() && attackAuraModule.getTargetEntity() != null && attackAuraModule.getTargetEntity().isAlive() && !attackAuraModule.getTargetEntity().isRemoved()) {
         computedTargetEntity = attackAuraModule.getTargetEntity();
      } else if (TriggerBotModule.INSTANCE != null
         && TriggerBotModule.INSTANCE.isEnabled()
         && TriggerBotModule.INSTANCE.updateAndGetTarget() != null
         && TriggerBotModule.INSTANCE.updateAndGetTarget().isAlive()
         && !TriggerBotModule.INSTANCE.updateAndGetTarget().isRemoved()) {
         computedTargetEntity = TriggerBotModule.INSTANCE.updateAndGetTarget();
      } else if (AimBotModule.INSTANCE.getCurrentTarget() != null
         && AimBotModule.INSTANCE.getCurrentTarget().isAlive()
         && !AimBotModule.INSTANCE.getCurrentTarget().isRemoved()) {
         computedTargetEntity = AimBotModule.INSTANCE.getCurrentTarget();
      } else if (DraggableOverlay.client.targetedEntity instanceof LivingEntity target && target.isAlive() && !target.isRemoved()) {
         computedTargetEntity = target;
      }

      boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
      if (enabled) {
         computedTargetEntity = DraggableOverlay.client.player;
      }

      if (!enabled && this.targetEntity == DraggableOverlay.client.player) {
         this.targetEntity = null;
         this.setTargetEntity();
      } else if (computedTargetEntity != null) {
         this.displayTimer = inputDisplayTimer;
         if (computedTargetEntity != this.targetEntity) {
            this.targetEntity = (LivingEntity)computedTargetEntity;
            this.damageTimer = inputDisplayTimer;
            this.targetHealth = Integer.MIN_VALUE;
            this.isHurt = false;
            this.lastUpdateTimer = 0L;
            this.yAnim7.setValue(0.0);
            this.yAnim2.setValue(0.0);
            this.yAnim2.animateEasing(1.0, 0.28F, EasingFunctions.easeOutCubic);

            for (int index = 0; index < this.ARMOR_SLOTS.length; index++) {
               this.targetArmorStacks[index] = this.targetEntity.getEquippedStack(this.ARMOR_SLOTS[index]).copy();
               this.equippedItems[index] = ItemStack.EMPTY;
               this.armorAnimations[index].setValue(1.0);
            }
         }
      }
   }

   public void renderTargetHealthBar(float x, float y, float alpha, float amount) {
      this.drawTargetPortrait(x, y, 22.0F, 4.0F, alpha, amount);
   }

   public void updateTargetAnimations(long timestamp) {
      this.yAnim3.advance();
      this.yAnim4.advance();
      this.yAnim5.advance();
      this.yAnim6.advance();

      for (AnimationModel animationModel : this.armorAnimations) {
         animationModel.advance();
      }

      if (this.targetHealth != this.targetEntity.age) {
         this.targetHealth = this.targetEntity.age;
         float currentValue = this.targetEntity.getHealth();
         if (this.targetEntity instanceof PlayerEntity player) {
            ScoreboardObjective scoreboard = DraggableOverlay.client.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME);
            if (scoreboard != null) {
               ReadableScoreboardScore computedScoreboard = DraggableOverlay.client.world.getScoreboard().getScore(player, scoreboard);
               if (computedScoreboard != null) {
                  currentValue = computedScoreboard.getScore();
               }
            }
         }

         currentValue = Float.isFinite(currentValue) ? Math.max(0.0F, currentValue) : 0.0F;
         float amount = Float.isFinite(this.targetEntity.getMaxHealth()) ? Math.max(1.0F, this.targetEntity.getMaxHealth()) : 20.0F;
         float computedAmount = Float.isFinite(this.targetEntity.getAbsorptionAmount()) ? Math.max(0.0F, this.targetEntity.getAbsorptionAmount()) : 0.0F;
         float computedHealthProgress = Math.clamp(currentValue / amount, 0.0F, 1.0F);
         if (!this.isHurt) {
            this.yAnim3.setValue(computedHealthProgress);
            this.yAnim4.setValue(computedHealthProgress);
            this.yAnim5.setValue(currentValue);
            this.yAnim6.setValue(0.0);
            this.isHurt = true;
         } else {
            if (computedHealthProgress < this.healthProgress - 0.001F) {
               this.yAnim4.setValue(Math.max(this.yAnim4.getValue(), this.yAnim3.getValue()));
               this.lastUpdateTimer = timestamp + 120L;
            }

            this.yAnim3.animate(computedHealthProgress, 0.22F, EasingFunctions.easeOutCubic, true);
            this.yAnim5.animate(currentValue, 0.18F, EasingFunctions.easeOutCubic, true);
         }

         float toValue = Math.clamp(computedAmount / amount, 0.0F, 1.0F);
         this.yAnim6.animate(toValue, toValue > this.yAnim6.getValue() ? 0.35F : 0.22F, EasingFunctions.easeOutCubic, true);
         this.healthProgress = computedHealthProgress;

         for (int index = 0; index < this.ARMOR_SLOTS.length; index++) {
            ItemStack equippedStack = this.targetEntity.getEquippedStack(this.ARMOR_SLOTS[index]);
            if (this.targetArmorStacks[index].getItem() != equippedStack.getItem() || this.targetArmorStacks[index].isEmpty() != equippedStack.isEmpty()) {
               this.equippedItems[index] = this.armorAnimations[index].getValue() >= 0.5F ? this.targetArmorStacks[index] : this.equippedItems[index];
               this.armorAnimations[index].setValue(0.0);
               this.armorAnimations[index].animateEasing(1.0, 0.22F, EasingFunctions.easeOutCubic);
            }

            if (!ItemStack.areEqual(this.targetArmorStacks[index], equippedStack)) {
               this.targetArmorStacks[index] = equippedStack.copy();
            }
         }
      }

      if (timestamp >= this.lastUpdateTimer) {
         this.yAnim4.animate(this.healthProgress, 0.4F, EasingFunctions.easeOutCubic, true);
      }
   }

   public void drawActiveItem(float amount, float inputAmount, float firstAmount) {
      int index = this.targetEntity == null
            || !this.targetEntity.isUsingItem()
            || this.targetEntity.getActiveItem().getUseAction() != UseAction.EAT && this.targetEntity.getActiveItem().getUseAction() != UseAction.DRINK
         ? 0
         : 1;
      if (index != 0) {
         this.activeItemStack = this.targetEntity.getActiveItem().copyWithCount(1);
         float itemUseTimeLeft = Math.max(0.0F, this.targetEntity.getItemUseTimeLeft() / 20.0F);
         this.itemDurationText = String.format(Locale.ROOT, "%.1fs", itemUseTimeLeft);
      }

      this.yAnim8.advance();
      this.yAnim8.animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.25 : 0.2F, EasingFunctions.easeOutCubic, true);
      float value = Math.clamp(this.yAnim8.getValue(), 0.0F, 1.0F);
      float computedValue = firstAmount * value;
      if (!(computedValue <= 0.01F) && !this.activeItemStack.isEmpty()) {
         Render2D.flushBatch();
         Render2D.drawCircleGlow(amount - 1.0F, inputAmount - 1.0F, 24.0F, 24.0F, computedValue, 5.0F, 4.0F, NumberFormatUtil.rgbaFloat(8, 8, 12, 0.12F * computedValue));
         float computedAmount = 0.6F * (0.85F + 0.15F * value);
         ItemIconRenderer.renderItemModel(this.activeItemStack, amount + 11.0F, inputAmount + 9.0F + 1.5F * (1.0F - value), computedAmount, computedValue);
         float fontSize = 5.0F;
         float textWidth = Fonts.SF_BOLD.getStringWidth(this.itemDurationText, fontSize);
         Fonts.SF_BOLD
            .drawString(
               this.itemDurationText,
               amount + 11.0F - textWidth / 2.0F,
               Fonts.SF_BOLD.getRightAlignedX(this.itemDurationText, inputAmount + 18.0F + 1.5F * (1.0F - value), fontSize),
               fontSize,
               NumberFormatUtil.rgbaFloat(255, 255, 255, computedValue)
            );
      }
   }

   public String getTargetHealthFormatted() {
      String text = DraggableOverlay.client.player != null && DraggableOverlay.client.player.getName() != null
         ? DraggableOverlay.client.player.getName().getString()
         : "";
      NameProtectModule nameProtectModule = NameProtectModule.INSTANCE;
      String computedText = this.targetEntity != null && this.targetEntity.getName() != null ? this.targetEntity.getName().getString() : "";
      String firstText = NumberFormatUtil.stripFormatting(computedText);
      String targetHealthFormatted = (firstText != null ? firstText : "").replace('\n', ' ').replace('\r', ' ');
      if (targetHealthFormatted.isEmpty() && this.targetEntity != null && this.targetEntity.getType() != null) {
         targetHealthFormatted = this.targetEntity.getType().getName().getString();
      }

      if (targetHealthFormatted.isEmpty()) {
         targetHealthFormatted = "Target";
      }

      if (nameProtectModule != null && nameProtectModule.isEnabled() && !text.isEmpty()) {
         targetHealthFormatted = targetHealthFormatted.replace(text, nameProtectModule.getFakeName());
      }

      return targetHealthFormatted;
   }

   public void drawTargetPortrait(float x, float y, float height, float color, float alpha, float amount) {
      Render2D.drawRect(x, y, height, height, NumberFormatUtil.colorWithAlpha(0.08F * alpha), color);
      if (this.targetEntity instanceof AbstractClientPlayerEntity abstractClientPlayerEntity) {
         Identifier skinTextures = abstractClientPlayerEntity.getSkinTextures().texture();
         float computedAmount = Math.clamp((abstractClientPlayerEntity.hurtTime - amount) / 10.0F, 0.0F, 1.0F);
         int index = NumberFormatUtil.rgbaFloat(255, Math.round(255.0F - 95.0F * computedAmount), Math.round(255.0F - 75.0F * computedAmount), alpha);
         Render2D.drawTexturedRectFiltered(skinTextures, x, y, height, height, 0.125F, 0.125F, 0.25F, 0.25F, index, color);
         PlayerListEntry networkHandler = DraggableOverlay.client.getNetworkHandler() == null
            ? null
            : DraggableOverlay.client.getNetworkHandler().getPlayerListEntry(abstractClientPlayerEntity.getUuid());
         if (networkHandler == null || networkHandler.shouldShowHat()) {
            Render2D.drawTexturedRectFiltered(skinTextures, x, y, height, height, 0.625F, 0.125F, 0.75F, 0.25F, index, color);
         }
      } else {
         Fonts.fontBold2.drawCenteredIcon("\ue204", x + height / 2.0F, y + height / 2.0F - height * 0.205F, height * 0.41F, NumberFormatUtil.colorWithAlpha(alpha));
      }
   }

   public String ellipsizeTargetText(String text, float amount, float inputAmount) {
      return this.formatTargetInfoString(text, amount, inputAmount, "…");
   }

   public String formatTargetInfoString(String text, float amount, float speed, String name) {
      if (Fonts.SF_BOLD.getStringWidth(text, speed) <= amount) {
         return text;
      }

      while (!text.isEmpty() && Fonts.SF_BOLD.getStringWidth(text + name, speed) > amount) {
         text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
      }

      return text + name;
   }

   public void drawArmorSlots(DrawContext drawContext, float amount, float inputAmount, float firstAmount, float secondAmount, long timestamp) {
      float computedAmount = 0.53F;

      for (int index = 0; index < this.ARMOR_SLOTS.length; index++) {
         if (this.targetArmorStacks[index].isEmpty()) {
            float y = index < 4 ? amount + 33.0F + 8.5F * index : firstAmount + (index - 4.5F) * 8.5F;
            float thirdAmount = (float)EasingFunctions.easeOutCubic.ease(Math.clamp((timestamp - this.damageTimer - index * 15L) / 200.0, 0.0, 1.0));
            float fourthAmount = inputAmount + 17.0F + 0.65F * (1.0F - thirdAmount);
            Fonts.fontBold7
               .drawCenteredIcon(
                  "\ue002",
                  y,
                  fourthAmount - 1.5749999F,
                  3.5F,
                  NumberFormatUtil.rgbaFloat(184, 174, 199, 0.4F * secondAmount * thirdAmount * this.armorAnimations[index].getValue())
               );
         }
      }

      Render2D.setupRender();

      for (int computedIndex = 0; computedIndex < this.ARMOR_SLOTS.length; computedIndex++) {
         float fifthAmount = computedIndex < 4 ? amount + 33.0F + 8.5F * computedIndex : firstAmount + (computedIndex - 4.5F) * 8.5F;
         float sixthAmount = (float)EasingFunctions.easeOutCubic.ease(Math.clamp((timestamp - this.damageTimer - computedIndex * 15L) / 200.0, 0.0, 1.0));
         float value = Math.clamp(this.armorAnimations[computedIndex].getValue(), 0.0F, 1.0F);
         float seventhAmount = computedIndex == 4 ? -2.0F : (computedIndex == 5 ? 2.0F : 0.0F);
         float eighthAmount = inputAmount + 17.0F + 0.65F * (1.0F - sixthAmount);
         if (value < 0.999F && !this.equippedItems[computedIndex].isEmpty()) {
            ItemIconRenderer.drawCenteredItemWithContext(
               drawContext,
               this.equippedItems[computedIndex],
               fifthAmount - seventhAmount * value * 0.4F,
               eighthAmount - 0.65F * value,
               computedAmount * (1.0F - 0.08F * value),
               secondAmount * sixthAmount * (1.0F - value)
            );
         }

         ItemIconRenderer.drawCenteredItemWithContext(
            drawContext,
            this.targetArmorStacks[computedIndex],
            fifthAmount + seventhAmount * (1.0F - sixthAmount * value),
            eighthAmount + 0.65F * (1.0F - value),
            computedAmount * (0.9F + 0.1F * sixthAmount * value),
            secondAmount * sixthAmount * value
         );
         if (value >= 0.999F) {
            this.equippedItems[computedIndex] = ItemStack.EMPTY;
         }
      }
   }
}
