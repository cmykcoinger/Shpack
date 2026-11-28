package fun.shpak.util.render;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import lombok.Generated;
import org.joml.Vector2fc;

import fun.shpak.util.render.DraggableHudElement.GuideLine;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.EasingFunctions;
import fun.shpak.util.system.HudElementAnchor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector2f;
import org.lwjgl.glfw.GLFW;

public class DraggableHudElement implements DraggableOverlay {
   public HudElementAnchor hudAnchor;
   public final Vector2f dragOffset = new Vector2f();
   public final List<HudElementAnchor> hudAnchors;
   public static List<GuideLine> blocks = new ArrayList<>();
   public boolean anchorActive;

   public boolean dragging;
   public boolean hovered;
   public float speed;
   public float speed2;
   public final float[] snapPointsX = new float[3];
   public final float[] snapPointsY = new float[3];
   public final float[] targetSnapPointsX = new float[3];
   public final float[] targetSnapPointsY = new float[3];
   public final AnimationModel yAnim = new AnimationModel();
   public final AnimationModel xOffsetAnimation = new AnimationModel();
   public final AnimationModel yOffsetAnimation = new AnimationModel();
   public final AnimationModel yAnim2 = new AnimationModel();
   public final AnimationModel yAnim3 = new AnimationModel();

   public DraggableHudElement(HudElementAnchor[] hudElementAnchorArray) {
      this.hudAnchors = Arrays.asList(hudElementAnchorArray);
   }

   public void reset() {
      if (this.hudAnchor != null) {
         this.hudAnchor.targetPos.set(this.hudAnchor.renderPos);
      }

      this.hudAnchor = null;
      this.anchorActive = false;
      this.yAnim.setValue(0.0);
      this.xOffsetAnimation.setValue(0.0);
      this.yOffsetAnimation.setValue(0.0);
   }

   public void finishDragAnimation() {
      if (this.hudAnchor != null && this.anchorActive && this.hudAnchor.xAnimation.isComplete() && this.hudAnchor.yAnimation.isComplete()) {
         this.hudAnchor.renderPos.set(this.hudAnchor.targetPos);
         this.hudAnchor = null;
         this.anchorActive = false;
      }

      if (this.hudAnchor != null && GLFW.glfwGetMouseButton(DraggableOverlay.client.getWindow().getHandle(), 0) != 1) {
         this.markAnchorActive();
      }

      boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
      if (!enabled) {
         this.hudAnchor = null;
      }

      if (this.hudAnchor != null && !this.isAnchorHovered(this.hudAnchor)) {
         this.hudAnchor = null;
      }

      this.animateAnchorPositions();
      if (!enabled && this.yAnim.getCurrentValue() == 0.0 && this.yAnim.getTargetValue() == 0.0) {
         if (this.xOffsetAnimation.getCurrentValue() != 0.0) {
            this.xOffsetAnimation.setValue(0.0);
         }

         if (this.yOffsetAnimation.getCurrentValue() != 0.0) {
            this.yOffsetAnimation.setValue(0.0);
         }
      } else {
         int index = enabled && this.isAnchorHovered(this.hudAnchor) ? 1 : 0;
         this.yAnim.advance();
         this.yAnim.animate(index != 0 ? 1.0 : 0.0, 0.25, EasingFunctions.easeOutSine, true);
         if (!enabled && this.yAnim.getValue() <= 0.01F) {
            if (this.xOffsetAnimation.getCurrentValue() != 0.0) {
               this.xOffsetAnimation.setValue(0.0);
            }

            if (this.yOffsetAnimation.getCurrentValue() != 0.0) {
               this.yOffsetAnimation.setValue(0.0);
            }
         } else {
            Window window = DraggableOverlay.client.getWindow();
            float scaleFactor = 2.0F / (float)window.getScaleFactor();
            int scaledWidth = (int)(window.getScaledWidth() / scaleFactor);
            int scaledHeight = (int)(window.getScaledHeight() / scaleFactor);
            float amount = this.yAnim.getValue() * 0.6F;
            if (amount > 0.01F) {
               this.renderCenterGuideLine(scaledWidth, scaledHeight, amount);
            }

            this.dragging = false;
            this.hovered = false;
            if (this.isAnchorHovered(this.hudAnchor)) {
               float x = (float)(DraggableOverlay.client.mouse.getX() / 2.0);
               float y = (float)(DraggableOverlay.client.mouse.getY() / 2.0);
               float computedAmount = x + this.dragOffset.x;
               float firstAmount = y + this.dragOffset.y;
               if (!this.hudAnchor.autoAnchor) {
                  this.hudAnchor.renderPos.x = computedAmount;
               }

               this.hudAnchor.renderPos.y = firstAmount;
               blocks.clear();
               int computedIndex = !InputUtil.isKeyPressed(window.getHandle(), 342) && !InputUtil.isKeyPressed(window.getHandle(), 346) ? 0 : 1;
               if (computedIndex == 0) {
                  this.calculateSnapPoints();
               }

               this.onMouseScrolled(scaledWidth, scaledHeight);
            }

            this.updateGuideAnimations();
            this.renderActiveGuideLines(scaledWidth, scaledHeight, amount);
         }
      }
   }

   public void drawAnchorHandles() {
      boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
      long currentTimeMillis = System.currentTimeMillis();
      byte byteValue = 0;

      for (HudElementAnchor hudElementAnchor : this.hudAnchors) {
         int index = enabled && this.isAnchorHovered(hudElementAnchor) && !hudElementAnchor.autoScaleEnabled ? 1 : 0;
         int computedIndex = this.hudAnchor == hudElementAnchor && !this.anchorActive ? 1 : 0;
         if (computedIndex != 0) {
            hudElementAnchor.scaleTooltipExpiresAtMillis = 0L;
         }

         int firstIndex = index != 0 && computedIndex == 0 && currentTimeMillis < hudElementAnchor.scaleTooltipExpiresAtMillis ? 1 : 0;
         hudElementAnchor.scaleTooltipAnimation.advance();
         hudElementAnchor.scaleTooltipAnimation.animate(firstIndex != 0 ? 1.0 : 0.0, firstIndex != 0 ? 0.2 : 0.15, EasingFunctions.easeOutCubic, true);
         float alpha = (float)hudElementAnchor.scaleTooltipAnimation.getCurrentValue();
         if (!(alpha <= 0.01F) && !(hudElementAnchor.elementSize.x <= 0.5F) && !(hudElementAnchor.elementSize.y <= 0.5F)) {
            if (byteValue == 0) {
               Render2D.flushBatch();
               byteValue = 1;
            }

            float amount = (float)hudElementAnchor.scaleAnimation.getCurrentValue();
            float color = 4.5F * amount;
            Render2D.drawGradientRoundedRect(
               hudElementAnchor.targetPos.x, hudElementAnchor.targetPos.y, hudElementAnchor.elementSize.x, hudElementAnchor.elementSize.y, alpha, color, NumberFormatUtil.rgbaFloat(8, 8, 12, 0.2F * alpha)
            );
            Render2D.drawRect(
               hudElementAnchor.targetPos.x, hudElementAnchor.targetPos.y, hudElementAnchor.elementSize.x, hudElementAnchor.elementSize.y, NumberFormatUtil.rgbaFloat(8, 8, 12, 0.3F * alpha), color
            );
            String text = Math.round(amount * 100.0F) + "%";
            float fontSize = Math.min(8.0F * amount, hudElementAnchor.elementSize.y * 0.8F);
            float textWidth = Fonts.SF_BOLD.getStringWidth(text, fontSize);
            Fonts.SF_BOLD
               .drawString(
                  text,
                  hudElementAnchor.targetPos.x + (hudElementAnchor.elementSize.x - textWidth) / 2.0F,
                  Fonts.SF_BOLD.getRightAlignedX(text, hudElementAnchor.targetPos.y + hudElementAnchor.elementSize.y / 2.0F, fontSize),
                  fontSize,
                  NumberFormatUtil.rgbaFloat(255, 255, 255, alpha)
               );
         }
      }
   }
   public void snapToGuideLines(MatrixStack matrices, int index) {
      for (GuideLine guideLine : blocks) {
         switch (guideLine.state.ordinal()) {
            case 0:
               double amount = Double.MAX_VALUE;
               float computedAmount = -this.hudAnchor.elementSize.y;

               for (; computedAmount <= 0.0F; computedAmount += this.hudAnchor.elementSize.y / 2.0F) {
                  if ((computedAmount != -this.hudAnchor.elementSize.y / 2.0F || guideLine.flag)
                     && (computedAmount != -this.hudAnchor.elementSize.y || guideLine.flag3)
                     && (computedAmount != 0.0F || guideLine.flag2)) {
                     double firstAmount = Math.abs(this.hudAnchor.renderPos.y - (guideLine.snapY + computedAmount));
                     if (firstAmount < guideLine.posX && firstAmount < amount) {
                        amount = firstAmount;
                        this.hudAnchor.renderPos.y = guideLine.snapY + computedAmount;
                     }
                  }
               }
               break;
            case 1:
               double secondAmount = Double.MAX_VALUE;

               for (float computedIndex = -this.hudAnchor.elementSize.x; computedIndex <= 0.0F; computedIndex += this.hudAnchor.elementSize.x / 2.0F) {
                  if ((computedIndex != -this.hudAnchor.elementSize.x / 2.0F || guideLine.flag)
                     && (computedIndex != -this.hudAnchor.elementSize.x || guideLine.flag3)
                     && (computedIndex != 0.0F || guideLine.flag2)) {
                     float thirdAmount = Math.abs(this.hudAnchor.renderPos.x - (guideLine.snapY + computedIndex));
                     if (thirdAmount < guideLine.posX && thirdAmount < secondAmount) {
                        secondAmount = thirdAmount;
                        this.hudAnchor.renderPos.x = guideLine.snapY + computedIndex;
                     }
                  }
               }
         }
      }
   }

   public Vector2f toHudCoordinates(double amount, double delta) {
      return new Vector2f(
         (float)(amount * DraggableOverlay.client.getWindow().getScaleFactor() / 2.0), (float)(delta * DraggableOverlay.client.getWindow().getScaleFactor() / 2.0)
      );
   }

   public static boolean isEnabled(double thirdAmount, double delta, double amount, double inputAmount, double firstAmount, double secondAmount) {
      return thirdAmount >= amount && thirdAmount <= amount + firstAmount && delta >= inputAmount && delta <= inputAmount + secondAmount;
   }

   public void updateGuideAnimations() {
      this.xOffsetAnimation.advance();
      this.yOffsetAnimation.advance();
      this.yAnim2.advance();
      this.yAnim3.advance();
      if (this.dragging) {
         float computedSpeed = this.speed;
         if (this.xOffsetAnimation.getValue() <= 0.01F) {
            this.yAnim2.setValue(computedSpeed);
         } else {
            this.yAnim2.animate(computedSpeed, 0.15, EasingFunctions.easeOutBackAlt, true);
         }
      }

      if (this.hovered) {
         float computedSpeed2 = this.speed2;
         if (this.yOffsetAnimation.getValue() <= 0.01F) {
            this.yAnim3.setValue(computedSpeed2);
         } else {
            this.yAnim3.animate(computedSpeed2, 0.15, EasingFunctions.easeOutBackAlt, true);
         }
      }

      this.xOffsetAnimation.animate(this.dragging ? 1.0 : 0.0, 0.2, EasingFunctions.easeOutSine, true);
      this.yOffsetAnimation.animate(this.hovered ? 1.0 : 0.0, 0.2, EasingFunctions.easeOutSine, true);
   }

   public void calculateSnapPoints() {
      float amount = this.hudAnchor.renderPos.x;
      float computedAmount = this.hudAnchor.renderPos.y;
      float firstAmount = this.hudAnchor.elementSize.x;
      float secondAmount = this.hudAnchor.elementSize.y;
      this.snapPointsX[0] = amount;
      this.snapPointsX[1] = amount + firstAmount / 2.0F;
      this.snapPointsX[2] = amount + firstAmount;
      this.snapPointsY[0] = computedAmount;
      this.snapPointsY[1] = computedAmount + secondAmount / 2.0F;
      this.snapPointsY[2] = computedAmount + secondAmount;
      byte byteValue = 0;
      float thirdAmount = 0.0F;
      float fourthAmount = 5.0F;
      float computedSpeed = 0.0F;
      byte computedByteValue = 0;
      float fifthAmount = 0.0F;
      float sixthAmount = 5.0F;
      float computedSpeed2 = 0.0F;

      for (HudElementAnchor hudElementAnchor : this.hudAnchors) {
         if (hudElementAnchor != this.hudAnchor && this.isAnchorHovered(hudElementAnchor)) {
            this.targetSnapPointsX[0] = hudElementAnchor.targetPos.x;
            this.targetSnapPointsX[1] = hudElementAnchor.targetPos.x + hudElementAnchor.elementSize.x / 2.0F;
            this.targetSnapPointsX[2] = hudElementAnchor.targetPos.x + hudElementAnchor.elementSize.x;
            this.targetSnapPointsY[0] = hudElementAnchor.targetPos.y;
            this.targetSnapPointsY[1] = hudElementAnchor.targetPos.y + hudElementAnchor.elementSize.y / 2.0F;
            this.targetSnapPointsY[2] = hudElementAnchor.targetPos.y + hudElementAnchor.elementSize.y;

            for (float seventhAmount : this.targetSnapPointsX) {
               for (float eighthAmount : this.snapPointsX) {
                  float ninthAmount = Math.abs(eighthAmount - seventhAmount);
                  if (ninthAmount < fourthAmount) {
                     fourthAmount = ninthAmount;
                     thirdAmount = amount + (seventhAmount - eighthAmount);
                     byteValue = 1;
                     computedSpeed = seventhAmount;
                  }
               }
            }

            for (float tenthAmount : this.targetSnapPointsY) {
               for (float eleventhAmount : this.snapPointsY) {
                  float twelfthAmount = Math.abs(eleventhAmount - tenthAmount);
                  if (twelfthAmount < sixthAmount) {
                     sixthAmount = twelfthAmount;
                     fifthAmount = computedAmount + (tenthAmount - eleventhAmount);
                     computedByteValue = 1;
                     computedSpeed2 = tenthAmount;
                  }
               }
            }
         }
      }

      if (!this.hudAnchor.autoAnchor) {
         if (byteValue != 0) {
            this.hudAnchor.renderPos.x = thirdAmount;
            this.speed = computedSpeed;
            this.dragging = true;
         } else {
            this.hudAnchor.renderPos.x = Math.round(amount / 8.0F) * 8.0F;
         }
      }

      if (computedByteValue != 0) {
         this.hudAnchor.renderPos.y = fifthAmount;
         this.speed2 = computedSpeed2;
         this.hovered = true;
      } else {
         this.hudAnchor.renderPos.y = Math.round(computedAmount / 8.0F) * 8.0F;
      }
   }

   public void animateAnchorPositions() {
      int index = !this.anchorActive ? 1 : 0;

      for (HudElementAnchor hudElementAnchor : this.hudAnchors) {
         if (hudElementAnchor.xAnimation.getCurrentValue() != hudElementAnchor.renderPos.x || hudElementAnchor.xAnimation.getTargetValue() != hudElementAnchor.renderPos.x) {
            hudElementAnchor.xAnimation.advance();
            if (index != 0) {
               hudElementAnchor.xAnimation.animateLinear(hudElementAnchor.renderPos.x, 0.06, true);
            }
         }

         if (hudElementAnchor.yAnimation.getCurrentValue() != hudElementAnchor.renderPos.y || hudElementAnchor.yAnimation.getTargetValue() != hudElementAnchor.renderPos.y) {
            hudElementAnchor.yAnimation.advance();
            if (index != 0) {
               hudElementAnchor.yAnimation.animateLinear(hudElementAnchor.renderPos.y, 0.06, true);
            }
         }
      }
   }

   public void renderCenterGuideLine(int count, int count2, float amount) {
      int count3 = NumberFormatUtil.toRgba(255, 120, 170, (int)(70.0F * amount));
      Render2D.drawQuad(count / 2.0F, 0.0F, 0.6F, count2, count3);
   }

   public void renderActiveGuideLines(int width, int height, float amount) {
      if (!(amount <= 0.01F)) {
         float computedAmount = this.xOffsetAnimation.getValue() * amount;
         float firstAmount = this.yOffsetAnimation.getValue() * amount;
         if (computedAmount > 0.01F) {
            int radius = NumberFormatUtil.toRgba(255, 120, 200, (int)(200.0F * computedAmount));
            Render2D.drawQuad(this.yAnim2.getValue() - 0.3F, 0.0F, 0.6F, height, radius);
         }

         if (firstAmount > 0.01F) {
            int computedRadius = NumberFormatUtil.toRgba(255, 120, 200, (int)(200.0F * firstAmount));
            Render2D.drawQuad(0.0F, this.yAnim3.getValue() - 0.3F, width, 0.6F, computedRadius);
         }
      }
   }

   public void onMouseScrolled(int index, int inputIndex) {
      for (HudElementAnchor hudElementAnchor : this.hudAnchors) {
         if (this.isAnchorHovered(hudElementAnchor)) {
            hudElementAnchor.targetPos.x = (float)hudElementAnchor.xAnimation.getCurrentValue();
            hudElementAnchor.targetPos.y = (float)hudElementAnchor.yAnimation.getCurrentValue();
            hudElementAnchor.targetPos.x = Math.max(0.0F, Math.min(index - hudElementAnchor.elementSize.x, hudElementAnchor.targetPos.x));
            hudElementAnchor.targetPos.y = Math.max(0.0F, Math.min(inputIndex - hudElementAnchor.elementSize.y, hudElementAnchor.targetPos.y));
            hudElementAnchor.renderPos.x = Math.max(0.0F, Math.min(index - hudElementAnchor.elementSize.x, hudElementAnchor.renderPos.x));
            hudElementAnchor.renderPos.y = Math.max(0.0F, Math.min(inputIndex - hudElementAnchor.elementSize.y, hudElementAnchor.renderPos.y));
         }
      }
   }

   public void markAnchorActive() {
      if (this.hudAnchor != null) {
         this.anchorActive = true;
      }
   }

   public boolean isAnchorHovered(HudElementAnchor hudElementAnchor) {
      return hudElementAnchor != null && hudElementAnchor.elementVisible && hudElementAnchor.getVisibilityCondition().get() ? hudElementAnchor.getModule() == null || hudElementAnchor.getModule().isEnabled() : false;
   }

   public float[] getTargetSnapPointsY() {
      return this.targetSnapPointsY;
   }

   public float getGuideSnapX() {
      return this.speed;
   }

   public float[] getSnapPointsY() {
      return this.snapPointsY;
   }

   public Vector2f getDragOffset() {
      return this.dragOffset;
   }

   public float getGuideSnapY() {
      return this.speed2;
   }

   public AnimationModel getYOffsetAnimation() {
      return this.yOffsetAnimation;
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public boolean isHovered() {
      return this.hovered;
   }

   public AnimationModel getGuideLineYAnim() {
      return this.yAnim3;
   }

   public boolean isAnchorActive() {
      return this.anchorActive;
   }

   public HudElementAnchor getHudAnchor() {
      return this.hudAnchor;
   }

   public float[] getSnapPointsX() {
      return this.snapPointsX;
   }

   public AnimationModel getGuideLineXAnim() {
      return this.yAnim2;
   }

   public List<HudElementAnchor> getHudAnchors() {
      return this.hudAnchors;
   }

   public float[] getTargetSnapPointsX() {
      return this.targetSnapPointsX;
   }

   public AnimationModel getYAnim() {
      return this.yAnim;
   }

   public AnimationModel getXOffsetAnimation() {
      return this.xOffsetAnimation;
   }

   public boolean onMouseClicked(double amount, double delta, int index) {
      if (index == 0 && DraggableOverlay.client.currentScreen instanceof ChatScreen) {
         Vector2f value = this.toHudCoordinates(amount, delta);

         for (HudElementAnchor firstHudAnchor : this.hudAnchors) {
            if (this.isAnchorHovered(firstHudAnchor)
               && !firstHudAnchor.autoScaleEnabled
               && isEnabled(value.x, value.y, firstHudAnchor.targetPos.x, firstHudAnchor.targetPos.y, firstHudAnchor.elementSize.x, firstHudAnchor.elementSize.y)) {
               this.hudAnchor = firstHudAnchor;
               this.anchorActive = false;
               this.dragOffset.set(firstHudAnchor.targetPos.x - value.x, firstHudAnchor.targetPos.y - value.y);
            }
         }

         return this.hudAnchor != null;
      } else {
         return false;
      }
   }

   public void finishDrag() {
      if (this.hudAnchor != null) {
         this.hudAnchor.targetPos.set(this.hudAnchor.renderPos);
         this.hudAnchor.xAnimation.setValue(this.hudAnchor.renderPos.x);
         this.hudAnchor.yAnimation.setValue(this.hudAnchor.renderPos.y);
         this.hudAnchor.applyToElement();
      }

      this.hudAnchor = null;
      this.anchorActive = false;
   }

   public boolean handleMouseScroll(double inputAmount, double delta, double amount) {
      if (amount != 0.0 && DraggableOverlay.client.currentScreen instanceof ChatScreen) {
         Vector2f value = this.toHudCoordinates(inputAmount, delta);

         for (HudElementAnchor hudElementAnchor : this.hudAnchors) {
            if (this.isAnchorHovered(hudElementAnchor)
               && !hudElementAnchor.autoScaleEnabled
               && isEnabled(value.x, value.y, hudElementAnchor.targetPos.x, hudElementAnchor.targetPos.y, hudElementAnchor.elementSize.x, hudElementAnchor.elementSize.y)) {
               float computedValue = Math.round((hudElementAnchor.scale + (amount > 0.0 ? 0.05F : -0.05F)) * 20.0F) / 20.0F;
               hudElementAnchor.scale = Math.clamp(computedValue, 0.5F, 2.0F);
               hudElementAnchor.scaleTooltipExpiresAtMillis = System.currentTimeMillis() + 500L;
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

    public static class GuideLine {
      public float snapY;
      public float posX;
      public GuideLine.Axis state;
      public boolean flag;
      public boolean flag2;
      public boolean flag3;

      @Generated
      public GuideLine(float inputSnapY, float inputPosX, GuideLine.Axis inputState, boolean inputFlag, boolean inputFlag2, boolean inputFlag3) {
         this.snapY = inputSnapY;
         this.posX = inputPosX;
         this.state = inputState;
         this.flag = inputFlag;
         this.flag2 = inputFlag2;
         this.flag3 = inputFlag3;
      }

public enum Axis {
   VERTICAL,
   HORIZONTAL;
   public static Axis[] declaredAxes() {
      return new Axis[]{VERTICAL, HORIZONTAL};
   }
}
}
}
