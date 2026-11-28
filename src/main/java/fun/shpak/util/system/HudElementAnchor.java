package fun.shpak.util.system;

import fun.shpak.core.Shpak;
import fun.shpak.module.api.Module;
import fun.shpak.util.render.DraggableElement;
import java.util.function.Supplier;
import org.joml.Vector2f;

public final class HudElementAnchor {
   public final Vector2f renderPos = new Vector2f();
   public final Vector2f targetPos = new Vector2f();
   public final Vector2f elementSize = new Vector2f();
   public final AnimationModel xAnimation = new AnimationModel();
   public final AnimationModel yAnimation = new AnimationModel();
   public final AnimationModel scaleAnimation = new AnimationModel();
   public final AnimationModel scaleTooltipAnimation = new AnimationModel();
   public float scale = 1.0F;
   public long scaleTooltipExpiresAtMillis;
   public boolean elementVisible = true;
   public boolean autoScaleEnabled;
   public boolean autoAnchor;
   public final Module module;
   public final DraggableElement draggableElement;
   public Supplier<Boolean> visibilityCondition = () -> true;
   public float lastAppliedX;
   public float lastAppliedY;
   public float scaleFactor = 1.0F;

   public HudElementAnchor(Module inputModule, String text, Vector2f vector2f) {
      this.module = inputModule;
      this.draggableElement = Shpak.registerComponent(inputModule, (inputModule != null ? inputModule.getName() : "Interface") + "." + text, vector2f.x, vector2f.y);
      this.setPosition(vector2f);
      this.scaleAnimation.setValue(1.0);
   }

   public void setVisibleSupplier(Supplier<Boolean> supplier) {
      this.visibilityCondition = supplier;
   }

   public void syncFromElement() {
      if (this.draggableElement.getScale() != this.scaleFactor) {
         this.scaleFactor = this.draggableElement.getScale();
         this.scale = this.scaleFactor;
         this.scaleAnimation.setValue(this.scaleFactor);
      }

      if (this.draggableElement.getX() != this.lastAppliedX || this.draggableElement.getY() != this.lastAppliedY) {
         this.setPosition(new Vector2f(this.draggableElement.getX(), this.draggableElement.getY()));
      }
   }

   public float getAnimatedScale() {
      this.scaleAnimation.advance();
      this.scaleAnimation.animate(this.scale, 0.2F, EasingFunctions.easeOutCubic, true);
      return (float)this.scaleAnimation.getCurrentValue();
   }

   public void applyToElement() {
      this.lastAppliedX = this.renderPos.x;
      this.lastAppliedY = this.renderPos.y;
      this.draggableElement.setX(this.lastAppliedX);
      this.draggableElement.setY(this.lastAppliedY);
      this.scaleFactor = this.scale;
      this.draggableElement.setScale(this.scaleFactor);
      this.draggableElement
         .setSize(
            this.elementVisible && this.visibilityCondition.get() ? this.elementSize.x : 0.0F,
            this.elementVisible && this.visibilityCondition.get() ? this.elementSize.y : 0.0F
         );
   }

   public Supplier<Boolean> getVisibilityCondition() {
      return this.visibilityCondition;
   }

   public void setPosition(Vector2f vector2f) {
      this.targetPos.set(vector2f);
      this.renderPos.set(vector2f);
      this.xAnimation.setValue(vector2f.x);
      this.yAnimation.setValue(vector2f.y);
      this.applyToElement();
   }

   public Module getModule() {
      return this.module;
   }
}
