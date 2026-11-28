package fun.shpak.util.system;

import fun.shpak.module.api.Module;
import fun.shpak.ui.ClickGuiCategory;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ModuleComponent implements GuiComponent {
   public final List<SettingComponent> elements = new ArrayList<>();
   public List<SettingComponent> settingComponents = new ArrayList<>();
   public final fun.shpak.ui.ClickGuiCategory category;
   public float componentAlpha;
   public float alpha;

   public float width = 140.0F;
   public float height = 350.0F;
   public float alpha2 = 0.0F;
   public float x;
   public float y;
   public SettingComponent activeSettingComponent = null;

   public ModuleComponent(fun.shpak.ui.ClickGuiCategory clickGuiCategory) {
      this.category = clickGuiCategory;
      ObjectListIterator iterator = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules().iterator();

      while (iterator.hasNext()) {
         Module module = (Module)iterator.next();
         if (module.getCategory() == clickGuiCategory.category && !module.isHidden()) {
            SettingComponent settingComponent = new SettingComponent(module);
            settingComponent.setModuleComponent(this);
            this.elements.add(settingComponent);
         }
      }

      this.settingComponents = new ArrayList<>(this.elements);
   }

   public fun.shpak.ui.ClickGuiCategory getCategory() {
      return this.category;
   }

   public void setX(float inputX) {
      this.x = inputX;
   }

   public void setTargetY(float inputY) {
      this.y = inputY;
   }

   @Override
   public void render(float inputAmount, float speed, float dist) {
      this.settingComponents.sort(Comparator.comparing(settingComponent -> settingComponent.getModule().getLocalizedName(), String.CASE_INSENSITIVE_ORDER));
      this.width = 140.0F;
      this.height = 350.0F;
      if (this.activeSettingComponent != null && this.activeSettingComponent.getEasingTimer().getFactor() > 0.99F) {
         this.activeSettingComponent = null;
      }

      this.updateContentHeight();
      float amount = this.height - 30.0F;
      this.componentAlpha = Math.max(this.componentAlpha, Math.min(0.0F, amount - this.alpha2));
      this.componentAlpha = Math.min(this.componentAlpha, 0.0F);
      this.alpha = MathPrecisionHelper.getAngle(this.alpha, this.componentAlpha, 10.0F);
      GlowOutlineBatchRenderer.drawRoundedRect(this.x, this.y, this.width, this.height, 8.0F, getAlpha());
      this.drawModuleRows(inputAmount, speed, dist);
      this.drawCategoryHeader();
   }

   public List<SettingComponent> getSettingComponents() {
      return this.settingComponents;
   }

   public float getY() {
      return this.y;
   }

   @Override
   public void charTyped(char character, int count) {
      for (SettingComponent settingComponent : this.settingComponents) {
         settingComponent.charTyped(character, count);
      }
   }

   public float getHeight() {
      return this.height;
   }

   @Override
   public void keyPressed(int count, int count2, int count3) {
      for (SettingComponent settingComponent : this.settingComponents) {
         settingComponent.keyPressed(count, count2, count3);
      }
   }

   @Override
   public void mouseClicked(float amount, float speed, int count) {
      if (this.isMouseOverContent(amount, speed)) {
         for (SettingComponent settingComponent : this.settingComponents) {
            settingComponent.mouseClicked(amount, speed, count);
         }
      }
   }

   public float getX() {
      return this.x;
   }

   public void setSettingComponents(List<SettingComponent> list) {
      this.settingComponents = list;
   }

   public float getWidth() {
      return this.width;
   }

   public List<SettingComponent> getModules() {
      return this.elements;
   }

   public void setComponentAlpha(float inputComponentAlpha) {
      this.componentAlpha = inputComponentAlpha;
   }

   @Override
   public void mouseReleased(float amount, float speed, int count) {
      if (this.isMouseOverContent(amount, speed)) {
         for (SettingComponent settingComponent : this.settingComponents) {
            settingComponent.mouseReleased(amount, speed, count);
         }
      }

      for (SettingComponent firstSettingComponent : this.settingComponents) {
         for (fun.shpak.ui.component.SettingControl timer : firstSettingComponent.getAnimationTimers()) {
            if (timer instanceof fun.shpak.ui.component.SliderSettingControl sliderSettingControl) {
               sliderSettingControl.setSliderDragging(false);
            }

            if (timer instanceof fun.shpak.ui.component.RangeSettingControl rangeSettingControl) {
               rangeSettingControl.setThumbActive(false);
            }
         }
      }
   }

   public float getComponentAlpha() {
      return this.componentAlpha;
   }

   public void updateContentHeight() {
      float computedAlpha2 = 0.0F;

      for (SettingComponent settingComponent : this.settingComponents) {
         settingComponent.setHeight(20.0F);
         if (settingComponent.getEasingTimer().getFactor() > 0.0F || settingComponent == this.activeSettingComponent) {
            float speed = (float)settingComponent.getAnimationTimers().stream().mapToDouble(settingControl -> settingControl.getHeight() * settingControl.getBoxHeight()).sum();
            float dist = settingComponent == this.activeSettingComponent ? 1.0F : settingComponent.getEasingTimer().getFactor();
            settingComponent.setHeight(20.0F + speed * dist);
         }

         computedAlpha2 += settingComponent.getHeight() + 3.0F;
      }

      this.alpha2 = computedAlpha2;
   }

   public void drawCategoryHeader() {
      float fontSize = 8.0F;
      String text = this.category.name();
      int color = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.ICONS), ThemeColorRegistry.getAlpha(ThemePalette.ICONS));
      int computedColor = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getColor(ThemePalette.TEXT), ThemeColorRegistry.getAlpha(ThemePalette.TEXT));
      fun.shpak.util.render.FontFace fontFace = Fonts.fontBold2;
      String computedX = this.category.getIcon();
      float computedFontSize = fontSize + 1.0F;
      fontFace.drawCenteredIcon(
         computedX, this.x + this.width - 14.5F, fontFace.getRightAlignedX(computedX, this.y + 12.0F, computedFontSize), computedFontSize, GlowOutlineBatchRenderer.swapColorChannels(color)
      );
      fun.shpak.ui.UiFonts.SEMIBOLD.drawCenteredString(text, this.x + 10.0F, this.y - fun.shpak.ui.UiFonts.REGULAR.getFontHeight(fontSize) / 2.0F + 11.0F, computedColor, fontSize);
   }

   public void drawModuleRows(float amount, float inputAmount, float firstAmount) {
      ComponentLayoutHelper.pushLayoutScissor(this.getX(), this.getY() + 24.0F, this.getWidth(), this.getHeight() - 28.0F);
      float computedY = this.getY() + 24.0F;
      float computedAmount = computedY + this.getHeight() - 28.0F;
      float secondAmount = 0.0F;

      for (SettingComponent settingComponent : this.settingComponents) {
         settingComponent.setX(this.getX() + 8.0F);
         settingComponent.setY(this.getY() + 28.0F + secondAmount + this.alpha);
         settingComponent.setWidth(this.getWidth() - 16.0F);
         settingComponent.setHeight(20.0F);
         if (settingComponent.getEasingTimer().getFactor() > 0.0F) {
            float animationTimers = (float)settingComponent.getAnimationTimers().stream().mapToDouble(settingControl -> settingControl.getHeight() * settingControl.getBoxHeight()).sum();
            settingComponent.setHeight(20.0F + animationTimers * settingComponent.getEasingTimer().getFactor());
         }

         if (settingComponent.getY() + settingComponent.getHeight() > computedY && settingComponent.getY() < computedAmount) {
            settingComponent.render(amount, inputAmount, firstAmount);
         }

         secondAmount += settingComponent.getHeight() + 3.0F;
      }

      ComponentLayoutHelper.popLayoutScissor();
   }

   public void setActiveSettingComponent(SettingComponent inputActiveSettingComponent) {
      this.activeSettingComponent = inputActiveSettingComponent;
   }

   public boolean isMouseOverContent(float amount, float inputAmount) {
      float computedY = this.getY() + 24.0F;
      float computedAmount = this.getHeight() - 28.0F;
      return amount >= this.getX() && amount <= this.getX() + this.getWidth() && inputAmount >= computedY && inputAmount <= computedY + computedAmount;
   }

   public static int getAlpha() {
      int count = GlowGradientTable.multiplyAlpha(ThemeColorRegistry.getRawColor(ThemePalette.MAIN), 1.0F);
      int count2 = ThemeColorRegistry.getRawColor(ThemePalette.HEADER_RECT);
      return GlowGradientTable.interpolateColor(count, GlowGradientTable.multiplyAlpha(count2, 1.0F), GlowGradientTable.getAlpha(count2) / 255.0F);
   }
}
