package fun.shpak.util.render;

import fun.shpak.module.api.Module;
import fun.shpak.util.render.PrimitiveShapeRenderer;
import fun.shpak.util.render.ScaledMousePosition;
import fun.shpak.util.math.RectangleHitTest;
import fun.shpak.util.IMinecraft;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;

public class DraggableElement implements IMinecraft {
   public float x;
   public float y;
   public float initialX;
   public float initialY;
   public float dragOffsetX;
   public float dragOffsetY;
   public boolean dragging;
   public float hudScale = 1.0F;
   public float width;
   public float height;
   public String name;
   public final Module module;
   public float dragTargetX;
   public float dragTargetY;

   public float scale = 0.0F;
   public long lastAnimationMillis;
   public boolean showHorizontalCenterGuide;
   public boolean showVerticalCenterGuide;
   public boolean showVerticalQuarterGuide;
   public boolean showVerticalEighthGuide;
   public boolean showVerticalOuterGuide;
   public boolean showVerticalInnerGuide;
   public boolean showHorizontalQuarterGuide;
   public boolean showHorizontalEighthGuide;
   public boolean showHorizontalOuterGuide;
   public boolean showHorizontalInnerGuide;

   public DraggableElement(Module inputModule, String inputName, float inputX, float inputY) {
      this.module = inputModule;
      this.name = inputName;
      this.x = inputX;
      this.y = inputY;
      this.initialX = inputX;
      this.initialY = inputY;
   }

   public void setHeight(float inputHeight) {
      this.applyElementSize(this.width, inputHeight);
   }

   public float getY() {
      return this.y;
   }

   public float resizeAnchoredCoordinate(float amount, float inputAmount, float firstAmount, float secondAmount) {
      float computedAmount = this.findAnchorFraction(amount, inputAmount, secondAmount);
      float thirdAmount = amount + inputAmount * computedAmount;
      return Math.max(0.0F, Math.min(thirdAmount - firstAmount * computedAmount, Math.max(0.0F, secondAmount - firstAmount)));
   }

   public float getWidth() {
      return this.width;
   }

   public float getX() {
      return this.x;
   }

   public float getHeight() {
      return this.height;
   }

   public void setX(float x) {
      this.x = x;
   }

   public fun.shpak.util.render.ScaledMousePosition toScaledMousePosition(int index, int inputIndex) {
      MinecraftClient instance = MinecraftClient.getInstance();
      Window window = instance == null ? null : instance.getWindow();
      double scaleFactor = window == null ? 1.0 : window.getScaleFactor();
      return new fun.shpak.util.render.ScaledMousePosition((int)(index * scaleFactor / 2.0), (int)(inputIndex * scaleFactor / 2.0));
   }

   public void animateGuides(boolean enabled) {
      long currentTimeMillis = System.currentTimeMillis();
      float amount = (float)(currentTimeMillis - this.lastAnimationMillis) / 1000.0F;
      this.lastAnimationMillis = currentTimeMillis;
      float computedAmount = 2.0F;
      float firstAmount = 2.0F;
      if (enabled) {
         this.scale += amount * computedAmount;
         if (this.scale > 1.0F) {
            this.scale = 1.0F;
         }
      } else {
         this.scale -= amount * firstAmount;
         if (this.scale < 0.0F) {
            this.scale = 0.0F;
         }
      }
   }

   public void drawAlignmentGuides(MatrixStack matrices, Window window) {
      if (this.scale > 0.0F) {
         float scaledWidth = window.getScaledWidth() / 2.0F;
         float scaledHeight = window.getScaledHeight() / 2.0F;
         float computedScaledWidth = window.getScaledWidth() / 4.0F;
         float computedScaledHeight = window.getScaledHeight() / 4.0F;
         float firstScaledWidth = window.getScaledWidth() / 8.0F;
         float firstScaledHeight = window.getScaledHeight() / 8.0F;
         float secondScaledWidth = window.getScaledWidth() / 1.15F;
         float secondScaledHeight = window.getScaledHeight() / 1.15F;
         float thirdScaledWidth = window.getScaledWidth() / 1.35F;
         float thirdScaledHeight = window.getScaledHeight() / 1.35F;
         int index = (int)(this.scale * 255.0F) << 24 | 16777215;
         if (this.showVerticalCenterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, scaledWidth - 0.33333334F, 0.0F, 1.0F, window.getScaledHeight(), 1.0F, index);
         }

         if (this.showHorizontalCenterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, 0.0F, scaledHeight - 0.33333334F, window.getScaledWidth(), 1.0F, 1.0F, index);
         }

         if (this.showVerticalQuarterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, computedScaledWidth - 0.33333334F, 0.0F, 1.0F, window.getScaledHeight(), 1.0F, index);
         }

         if (this.showHorizontalQuarterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, 0.0F, computedScaledHeight - 0.33333334F, window.getScaledWidth(), 1.0F, 1.0F, index);
         }

         if (this.showVerticalEighthGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, firstScaledWidth - 0.33333334F, 0.0F, 1.0F, window.getScaledHeight(), 1.0F, index);
         }

         if (this.showHorizontalEighthGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, 0.0F, firstScaledHeight - 0.33333334F, window.getScaledWidth(), 1.0F, 1.0F, index);
         }

         if (this.showVerticalOuterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, secondScaledWidth - 0.33333334F, 0.0F, 1.0F, window.getScaledHeight(), 1.0F, index);
         }

         if (this.showHorizontalOuterGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, 0.0F, secondScaledHeight - 0.33333334F, window.getScaledWidth(), 1.0F, 1.0F, index);
         }

         if (this.showVerticalInnerGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, thirdScaledWidth - 0.33333334F, 0.0F, 1.0F, window.getScaledHeight(), 1.0F, index);
         }

         if (this.showHorizontalInnerGuide) {
            fun.shpak.util.render.PrimitiveShapeRenderer.drawRoundedRect(matrices, 0.0F, thirdScaledHeight - 0.33333334F, window.getScaledWidth(), 1.0F, 1.0F, index);
         }
      }
   }

   public float getScale() {
      return this.hudScale;
   }

   public void setSize(float width, float height) {
      this.width = width;
      this.height = height;
   }

   public void setWidth(float inputWidth) {
      this.applyElementSize(inputWidth, this.height);
   }

   public void applyElementSize(float inputWidth, float inputHeight) {
      float computedWidth = this.width;
      float computedHeight = this.height;
      if (!this.dragging) {
         this.preserveAnchorOnResize(computedWidth, computedHeight, inputWidth, inputHeight);
      }

      this.width = inputWidth;
      this.height = inputHeight;
   }

   public final boolean isMouseOver(double amount, double delta) {
      return fun.shpak.util.math.RectangleHitTest.isMouseOverFloatRect(amount, delta, this.x, this.y, this.width, this.height);
   }

   public void preserveAnchorOnResize(float amount, float inputAmount, float firstAmount, float secondAmount) {
      if (!(amount <= 1.0F) && !(inputAmount <= 1.0F) && !(firstAmount <= 1.0F) && !(secondAmount <= 1.0F)) {
         if (!(Math.abs(amount - firstAmount) < 0.001F) || !(Math.abs(inputAmount - secondAmount) < 0.001F)) {
            MinecraftClient instance = MinecraftClient.getInstance();
            Window window = instance == null ? null : instance.getWindow();
            if (window != null) {
               this.x = this.resizeAnchoredCoordinate(this.x, amount, firstAmount, window.getScaledWidth());
               this.y = this.resizeAnchoredCoordinate(this.y, inputAmount, secondAmount, window.getScaledHeight());
            }
         }
      }
   }

   public float findAnchorFraction(float amount, float inputAmount, float firstAmount) {
      float computedAmount = amount + inputAmount / 2.0F;
      float[] floatValues = new float[]{firstAmount / 2.0F, firstAmount / 4.0F, firstAmount / 8.0F, firstAmount / 1.15F, firstAmount / 1.35F};

      for (float secondAmount : floatValues) {
         if (Math.abs(computedAmount - secondAmount) <= 20.0F) {
            return 0.5F;
         }
      }

      if (amount + inputAmount >= firstAmount - 10.0F) {
         return 1.0F;
      } else if (amount <= 10.0F) {
         return 0.0F;
      } else {
         return computedAmount > firstAmount / 2.0F ? 1.0F : 0.0F;
      }
   }

   public void setScale(float amount) {
      this.hudScale = amount;
   }

   public void setY(float y) {
      this.y = y;
   }

   public String getName() {
      return this.name;
   }

   public final void renderDraggableOverlay(int index, int inputIndex, Window window, MatrixStack matrices) {
      fun.shpak.util.render.ScaledMousePosition scaledMousePosition = this.toScaledMousePosition(index, inputIndex);
      index = scaledMousePosition.getX();
      inputIndex = scaledMousePosition.getY();
      float scaledWidth = window.getScaledWidth() / 2.0F;
      float scaledHeight = window.getScaledHeight() / 2.0F;
      float computedScaledWidth = window.getScaledWidth() / 4.0F;
      float computedScaledHeight = window.getScaledHeight() / 4.0F;
      float firstScaledWidth = window.getScaledWidth() / 8.0F;
      float firstScaledHeight = window.getScaledHeight() / 8.0F;
      float secondScaledWidth = window.getScaledWidth() / 1.15F;
      float secondScaledHeight = window.getScaledHeight() / 1.15F;
      float thirdScaledWidth = window.getScaledWidth() / 1.35F;
      float thirdScaledHeight = window.getScaledHeight() / 1.35F;
      this.showHorizontalCenterGuide = this.showVerticalCenterGuide = this.showVerticalQuarterGuide = this.showVerticalEighthGuide = this.showVerticalOuterGuide = this.showVerticalInnerGuide = this.showHorizontalQuarterGuide = this.showHorizontalEighthGuide = this.showHorizontalOuterGuide = this.showHorizontalInnerGuide = false;
      if (this.dragging) {
         this.dragTargetX = index - this.dragOffsetX;
         this.dragTargetY = inputIndex - this.dragOffsetY;
         byte byteValue = 0;
         if (Math.abs(this.dragTargetX + this.width / 2.0F - scaledWidth) < 10.0F) {
            this.dragTargetX = scaledWidth - this.width / 2.0F;
            this.showVerticalCenterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetY + this.height / 2.0F - scaledHeight) < 10.0F) {
            this.dragTargetY = scaledHeight - this.height / 2.0F;
            this.showHorizontalCenterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetX + this.width / 2.0F - computedScaledWidth) < 10.0F) {
            this.dragTargetX = computedScaledWidth - this.width / 2.0F;
            this.showVerticalQuarterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetY + this.height / 2.0F - computedScaledHeight) < 10.0F) {
            this.dragTargetY = computedScaledHeight - this.height / 2.0F;
            this.showHorizontalQuarterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetX + this.width / 2.0F - firstScaledWidth) < 10.0F) {
            this.dragTargetX = firstScaledWidth - this.width / 2.0F;
            this.showVerticalEighthGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetY + this.height / 2.0F - firstScaledHeight) < 10.0F) {
            this.dragTargetY = firstScaledHeight - this.height / 2.0F;
            this.showHorizontalEighthGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetX + this.width / 2.0F - secondScaledWidth) < 10.0F) {
            this.dragTargetX = secondScaledWidth - this.width / 2.0F;
            this.showVerticalOuterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetY + this.height / 2.0F - secondScaledHeight) < 10.0F) {
            this.dragTargetY = secondScaledHeight - this.height / 2.0F;
            this.showHorizontalOuterGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetX + this.width / 2.0F - thirdScaledWidth) < 10.0F) {
            this.dragTargetX = thirdScaledWidth - this.width / 2.0F;
            this.showVerticalInnerGuide = true;
            byteValue = 1;
         }

         if (Math.abs(this.dragTargetY + this.height / 2.0F - thirdScaledHeight) < 10.0F) {
            this.dragTargetY = thirdScaledHeight - this.height / 2.0F;
            this.showHorizontalInnerGuide = true;
            byteValue = 1;
         }

         if (this.dragTargetX + this.width > window.getScaledWidth()) {
            this.dragTargetX = window.getScaledWidth() - this.width;
         }

         if (this.dragTargetY + this.height > window.getScaledHeight()) {
            this.dragTargetY = window.getScaledHeight() - this.height;
         }

         if (this.dragTargetX < 0.0F) {
            this.dragTargetX = 0.0F;
         }

         if (this.dragTargetY < 0.0F) {
            this.dragTargetY = 0.0F;
         }

         this.x = this.dragTargetX;
         this.y = this.dragTargetY;
         this.animateGuides((((byteValue) & 1) != 0));
      } else {
         this.animateGuides(false);
      }

      this.drawAlignmentGuides(matrices, window);
   }

   public final void onElementClick(int index) {
      if (index == 0) {
         this.dragging = false;
      }
   }

   public Module getModule() {
      return this.module;
   }

   public final boolean mouseClicked(double amount, double delta, int index) {
      if (index == 0 && fun.shpak.util.math.RectangleHitTest.isMouseOverFloatRect(amount, delta, this.x, this.y, this.width, this.height)) {
         this.dragging = true;
         this.dragOffsetX = (int)(amount - this.x);
         this.dragOffsetY = (int)(delta - this.y);
         this.lastAnimationMillis = System.currentTimeMillis();
         return true;
      } else {
         return false;
      }
   }
}
