package fun.shpak.ui.component;
import fun.shpak.util.system.*;

import fun.shpak.setting.ColorSetting;

public class ColorSettingControl extends fun.shpak.ui.component.SettingControl {
   public final fun.shpak.setting.ColorSetting colorSetting;

   public ColorSettingControl(final fun.shpak.setting.ColorSetting inputColorSetting) {
      this.colorSetting = inputColorSetting;
      this.setHeight(18.0F);
      final int defaultColor = inputColorSetting.getColorValue();
      this.applyTheme(new ThemeDescriptor() {
         @Override
         public void bind(int colorValue) {
            inputColorSetting.setColor(colorValue);
         }

         @Override
         public int getColor() {
            return inputColorSetting.getColorValue();
         }

         @Override
         public String getLabel() {
            return "";
         }

         @Override
         public int getDefaultColor() {
            return defaultColor;
         }

         @Override
         public boolean isVisible() {
            return inputColorSetting.isVisible();
         }
      });
   }

   @Override
   public void render(float amount, float inputAmount, float firstAmount) {
      super.render(amount, inputAmount, firstAmount);
      this.renderText(this.colorSetting.getLocalizedName(), this.getColor() - 4.0F, firstAmount);
      this.setBounds(this.getColor(), amount, inputAmount, firstAmount);
   }

   @Override
   public void charTyped(char character, int index) {
      this.handleCharTyped(character, index);
   }

   @Override
   public void keyPressed(int keyCode, int inputKeyCode, int firstKeyCode) {
      this.handleKeyPressed(keyCode, inputKeyCode, firstKeyCode);
   }

   @Override
   public void mouseClicked(float amount, float inputAmount, int index) {
      if (!this.handleMouseClick(this.getColor(), amount, inputAmount, index)) {
         super.mouseClicked(amount, inputAmount, index);
      }
   }

   @Override
   public void mouseReleased(float amount, float inputAmount, int index) {
      this.handleMouseRelease(amount, inputAmount, index);
      super.mouseReleased(amount, inputAmount, index);
   }

   public float getColor() {
      return this.getX() + this.getWidth() - 16.0F;
   }

   @Override
   public boolean isVisible() {
      return this.colorSetting.isVisible();
   }
}
