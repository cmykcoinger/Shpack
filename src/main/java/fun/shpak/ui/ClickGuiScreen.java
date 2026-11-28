package fun.shpak.ui;

import fun.shpak.core.Shpak;
import fun.shpak.module.api.Module;
import fun.shpak.ui.ClickGuiCategory;
import fun.shpak.ui.GuiScaleController;
import fun.shpak.util.render.GlowOutlineBatchRenderer;
import fun.shpak.util.render.Render2D;
import fun.shpak.ui.component.SettingControl;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.ui.component.TextInputStyle;
import fun.shpak.util.system.ColorPalettePicker;
import fun.shpak.util.system.ComponentLayoutHelper;
import fun.shpak.util.system.DeltaTimeHelper;
import fun.shpak.util.system.EasingTimer;
import fun.shpak.ui.component.EditableTextInput;
import fun.shpak.util.system.GlowGradientTable;
import fun.shpak.util.system.KeyNameUtil;
import fun.shpak.util.system.ListComponent;
import fun.shpak.util.system.MathPrecisionHelper;
import fun.shpak.ui.component.ThemeColorSwatch;
import fun.shpak.util.system.ModuleComponent;
import fun.shpak.ui.component.SingleModeSettingControl;
import fun.shpak.ui.component.SliderSettingControl;
import fun.shpak.util.system.SettingComponent;
import fun.shpak.ui.component.KeybindSettingControl;
import fun.shpak.ui.component.RangeSettingControl;
import fun.shpak.util.system.ThemeColorRegistry;
import fun.shpak.util.system.ThemeConfigManager;
import fun.shpak.util.system.ThemeManagerPanel;
import fun.shpak.util.system.ThemePalette;
import fun.shpak.ui.UiFonts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ClickGuiScreen extends Screen {
   public static final List<ModuleComponent> moduleComponents = new ArrayList<>();
   public final fun.shpak.ui.component.EditableTextInput searchInputTimer;
   public final ThemeManagerPanel themePanel = new ThemeManagerPanel();
   public final EasingTimer yAnim = new EasingTimer();
   public boolean dragging;

   public ClickGuiScreen() {
      super(Text.literal("ClickGui"));
      this.searchInputTimer = new fun.shpak.ui.component.EditableTextInput(0.0F, 0.0F, 140.0F, 20.0F, fun.shpak.ui.component.TextInputStyle.GUI);
      fun.shpak.ui.component.ThemeColorSwatch.setOnColorChanged(this::collapseDropdowns);
      this.initModuleComponents();
   }

   public boolean mouseReleased(double amount, double inputAmount, int index) {
      if (this.dragging) {
         return true;
      }

      float speed = fun.shpak.ui.GuiScaleController.getSpeed();
      float refreshRate = fun.shpak.ui.GuiScaleController.getRefreshRate();
      this.themePanel.applyCurrentTheme();

      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
               if (settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch) {
                  themeColorSwatch.mouseReleased(speed, refreshRate, index);
               }

               if (settingControl.getModeDropdown() != null) {
                  settingControl.getModeDropdown().mouseReleased(speed, refreshRate, index);
               }
            }
         }

         moduleComponent.mouseReleased(speed, refreshRate, index);
      }

      return super.mouseReleased(amount, inputAmount, index);
   }

   public boolean mouseScrolled(double amount, double inputAmount, double firstAmount, double secondAmount) {
      if (this.dragging) {
         return true;
      }

      float speed = fun.shpak.ui.GuiScaleController.getSpeed();
      float refreshRate = fun.shpak.ui.GuiScaleController.getRefreshRate();
      if (this.themePanel.handleScroll(speed, refreshRate, secondAmount)) {
         return true;
      }

      for (ModuleComponent moduleComponent : moduleComponents) {
         if (MathPrecisionHelper.isHovered(speed, refreshRate, moduleComponent.getX(), moduleComponent.getY(), moduleComponent.getWidth(), moduleComponent.getHeight())) {
            this.closeAllPopups();
            moduleComponent.setComponentAlpha(moduleComponent.getComponentAlpha() + (float)(secondAmount * 20.0));
         }
      }

      return super.mouseScrolled(amount, inputAmount, firstAmount, secondAmount);
   }

   public boolean mouseClicked(double amount, double inputAmount, int index) {
      if (this.dragging) {
         return true;
      }

      float speed = fun.shpak.ui.GuiScaleController.getSpeed();
      float refreshRate = fun.shpak.ui.GuiScaleController.getRefreshRate();
      if (this.handleExpandedDropdownClick(speed, refreshRate, index)) {
         return true;
      }

      if (this.handleColorPickerClick(speed, refreshRate, index)) {
         return true;
      }

      if (this.searchInputTimer.focusAtMousePosition(speed, refreshRate)) {
         return true;
      }

      for (SettingComponent settingComponent : this.getAllSettingComponents()) {
         if (settingComponent.isHovered() && index >= 1) {
            settingComponent.getModule().setKey(KeyNameUtil.normalizeKeyCode(index));
            settingComponent.setHovered(false);
            return true;
         }
      }

      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent firstSettingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : firstSettingComponent.getAnimationTimers()) {
               if (settingControl instanceof fun.shpak.ui.component.KeybindSettingControl keybindSettingControl && keybindSettingControl.isListeningForKey() && index >= 1) {
                  keybindSettingControl.getKeybindHolder().setKeyCode(KeyNameUtil.normalizeKeyCode(index));
                  keybindSettingControl.setListeningForKey(false);
                  return true;
               }
            }
         }
      }

      if (this.themePanel.onMouseClick(speed, refreshRate, index)) {
         return true;
      }

      for (ModuleComponent firstModuleComponent : moduleComponents) {
         firstModuleComponent.mouseClicked(speed, refreshRate, index);
      }

      return super.mouseClicked(amount, inputAmount, index);
   }

   public boolean charTyped(char character, int index) {
      if (this.dragging) {
         return true;
      }

      this.themePanel.handleCharInput(character);

      for (ModuleComponent moduleComponent : moduleComponents) {
         moduleComponent.charTyped(character, index);
      }

      if (this.searchInputTimer.isFocused()) {
         this.searchInputTimer.onCharacterTyped(character);
         return true;
      } else {
         return super.charTyped(character, index);
      }
   }

   public boolean mouseDragged(double amount, double inputAmount, int index, double firstAmount, double secondAmount) {
      if (this.dragging) {
         return true;
      }

      float speed = fun.shpak.ui.GuiScaleController.getSpeed();
      float refreshRate = fun.shpak.ui.GuiScaleController.getRefreshRate();
      this.themePanel.scrollPanel(refreshRate);

      for (ModuleComponent moduleComponent : moduleComponents) {
         if (MathPrecisionHelper.isHovered(speed, refreshRate, moduleComponent.getX(), moduleComponent.getY(), moduleComponent.getWidth(), moduleComponent.getHeight())
            && moduleComponent.mouseScrolled(speed, refreshRate, index, firstAmount, secondAmount)) {
            return true;
         }
      }

      return this.searchInputTimer.handleMouseClick(speed, index) || super.mouseDragged(amount, inputAmount, index, firstAmount, secondAmount);
   }

   public void renderBackground(DrawContext drawContext, int mouseX, int mouseY, float delta) {
      if (this.client != null && this.client.world == null) {
         super.renderBackground(drawContext, mouseX, mouseY, delta);
      }
   }

   public boolean keyPressed(int bindKey, int keyCode, int inputKeyCode) {
      if (this.dragging) {
         return true;
      }

      if (this.themePanel.onKeyPressed(bindKey)) {
         return true;
      }

      if (this.searchInputTimer.isFocused()) {
         this.searchInputTimer.onKeyPressed(bindKey);
         return true;
      }

      for (SettingComponent settingComponent : this.getAllSettingComponents()) {
         if (settingComponent.isHovered() && (bindKey == 256 || bindKey == 261)) {
            settingComponent.getModule().setKey(-1);
            settingComponent.setHovered(false);
            return true;
         }
      }

      if (bindKey != 256 && bindKey != 261) {
         for (ModuleComponent moduleComponent : moduleComponents) {
            moduleComponent.keyPressed(bindKey, keyCode, inputKeyCode);
         }

         return super.keyPressed(bindKey, keyCode, inputKeyCode);
      } else {
         for (ModuleComponent firstModuleComponent : moduleComponents) {
            for (SettingComponent firstSettingComponent : firstModuleComponent.getSettingComponents()) {
               for (fun.shpak.ui.component.SettingControl settingControl : firstSettingComponent.getAnimationTimers()) {
                  if (settingControl instanceof fun.shpak.ui.component.KeybindSettingControl keybindSettingControl && keybindSettingControl.isListeningForKey()) {
                     keybindSettingControl.setListeningForKey(false);
                     keybindSettingControl.getKeybindHolder().setKeyCode(-1);
                     return true;
                  }

                  if (settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch) {
                     themeColorSwatch.getColorPalettePicker().stopDragging();
                  }
               }
            }
         }

         if (bindKey == 256) {
            this.close();
            this.searchInputTimer.setText("");
         }

         return bindKey == 256;
      }
   }

   public void close() {
      if (!this.dragging) {
         this.dragging = true;
         this.collapseDropdowns();

         for (ModuleComponent moduleComponent : moduleComponents) {
            for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
               for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
                  if (settingControl instanceof fun.shpak.ui.component.SliderSettingControl sliderSettingControl) {
                     sliderSettingControl.setSliderDragging(false);
                  }

                  if (settingControl instanceof fun.shpak.ui.component.RangeSettingControl rangeSettingControl) {
                     rangeSettingControl.setThumbActive(false);
                  }

                  if (settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch) {
                     themeColorSwatch.getColorPalettePicker().stopDragging();
                     themeColorSwatch.setColorPickerOpened(false);
                  }

                  if (settingControl.getModeDropdown() != null) {
                     settingControl.getModeDropdown().getColorPalettePicker().stopDragging();
                     settingControl.getModeDropdown().setColorPickerOpened(false);
                  }
               }
            }
         }

         ThemeConfigManager.saveTheme();

         try {
            Shpak.INSTANCE.configManager.saveConfig();
         } catch (Exception exception) {
            ClientLogger.logWarn("Конфиг не сохранён при закрытии ClickGui", exception);
         }
      }
   }

   public void collapseDropdowns() {
      for (ModuleComponent modComp : moduleComponents) {
         for (SettingComponent setComp : modComp.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl timer : setComp.getAnimationTimers()) {
               if (timer instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl) {
                  singleModeSettingControl.setExpanded();
               }

               if (timer instanceof ListComponent listComponent) {
                  listComponent.setExpanded();
               }
            }
         }
      }
   }

   public void initModuleComponents() {
      if (moduleComponents.isEmpty()) {
         for (fun.shpak.ui.ClickGuiCategory clickGuiCategory : fun.shpak.ui.ClickGuiCategory.values()) {
            moduleComponents.add(new ModuleComponent(clickGuiCategory));
         }
      }
   }

   public void renderGuiContent() {
      float value = this.getAnimationScale();
      GlowOutlineBatchRenderer.drawRoundedRect(
         0.0F, 0.0F, fun.shpak.ui.GuiScaleController.getAlpha(), fun.shpak.ui.GuiScaleController.getRefreshAlpha(), 0.0F, GlowGradientTable.multiplyAlpha(0, 0.35F * value)
      );
      GlowOutlineBatchRenderer.setOutlineAlpha(value);
      this.renderPanels();
   }

   public void updateDropdownAnimations() {
      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
               if (settingControl instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl) {
                  singleModeSettingControl.updateDropdownAnimation();
               }

               if (settingControl instanceof ListComponent listComponent) {
                  listComponent.toggleListExpansion();
               }
            }
         }
      }
   }

   public float getAnimationScale() {
      float factor = MathPrecisionHelper.clamp(this.yAnim.getFactor(), 0.0F, 1.0F);
      float speed = 1.0F - factor;
      return 1.0F - speed * speed * speed;
   }

   public void renderPanels() {
      float alpha = fun.shpak.ui.GuiScaleController.getAlpha();
      float refreshAlpha = fun.shpak.ui.GuiScaleController.getRefreshAlpha();
      float speed = fun.shpak.ui.GuiScaleController.getSpeed();
      float refreshRate = fun.shpak.ui.GuiScaleController.getRefreshRate();
      float amount = 140.0F;
      float computedAmount = 6.0F;
      float panelHeight = 350.0F;
      int size = moduleComponents.size();
      float firstAmount = size * amount + Math.max(0, size - 1) * computedAmount;
      float secondAmount = (alpha - firstAmount) / 2.0F;
      float scrollOffset = (refreshAlpha - panelHeight) / 2.0F;

      for (ModuleComponent moduleComponent : moduleComponents) {
         moduleComponent.setX(secondAmount + moduleComponent.getCategory().ordinal() * (amount + computedAmount));
         moduleComponent.setTargetY(scrollOffset);
         moduleComponent.render(speed, refreshRate, 1.0F);
      }

      float posX = secondAmount + (firstAmount - this.searchInputTimer.getInputWidth()) / 2.0F;
      float posY = scrollOffset + panelHeight + 5.0F;
      this.searchInputTimer.setX(posX);
      this.searchInputTimer.setPosY(posY);
      this.searchInputTimer.render();
      this.renderModuleTooltip(speed, refreshRate);
      this.filterModulesBySearch();
      GlowOutlineBatchRenderer.flush();

      for (ModuleComponent firstModuleComponent : moduleComponents) {
         this.renderExpandedPopups(speed, refreshRate, firstModuleComponent);
      }

      GlowOutlineBatchRenderer.prepareRender();
      this.themePanel.setThemeScroll(10.0F, scrollOffset, 125.0F, panelHeight);
      this.themePanel.render(speed, refreshRate);
   }

   public static String getModuleTooltipText(Module module) {
      String desc = module.getDesc();
      return desc != null && !desc.isEmpty() && !desc.equals("NULLABLE") ? module.getLocalizedDesc() : "";
   }

   public List<SettingComponent> getAllSettingComponents() {
      ArrayList arrayList = new ArrayList();

      for (ModuleComponent modComp : moduleComponents) {
         arrayList.addAll(modComp.getModules());
      }

      return arrayList;
   }

   public boolean isPopupHovered(float amount, float inputAmount) {
      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
               if (settingControl instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl && singleModeSettingControl.isMouseOverDropdown(amount, inputAmount)) {
                  return true;
               }

               if (settingControl instanceof ListComponent listComponent && listComponent.isMouseOverList(amount, inputAmount)) {
                  return true;
               }

               fun.shpak.ui.component.ThemeColorSwatch modeDropdown = settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch ? themeColorSwatch : settingControl.getModeDropdown();
               if (modeDropdown != null && modeDropdown.isColorPickerOpened()) {
                  ColorPalettePicker colorPalettePicker = modeDropdown.getColorPalettePicker();
                  if (MathPrecisionHelper.isHovered(amount, inputAmount, colorPalettePicker.getPickerX(), colorPalettePicker.getPickerY(), colorPalettePicker.getColor() + 14, colorPalettePicker.getPickerHeight())) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public void renderExpandedPopups(float amount, float inputAmount, ModuleComponent moduleComponent) {
      fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl = null;
      ListComponent listComponent = null;

      for (SettingComponent settingComp : moduleComponent.getSettingComponents()) {
         for (fun.shpak.ui.component.SettingControl settingControl : settingComp.getAnimationTimers()) {
            if (settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch dropdown) {
               this.renderColorPickerPopup(settingComp, dropdown, amount, inputAmount);
            }

            if (settingControl.getModeDropdown() != null) {
               this.renderColorPickerPopup(settingComp, settingControl.getModeDropdown(), amount, inputAmount);
            }

            if (settingControl instanceof fun.shpak.ui.component.SingleModeSettingControl inputSingleModeSettingControl) {
               if (!settingComp.getModule().isExpanded()) {
                  inputSingleModeSettingControl.setDropdownExpanded(false);
               } else if (inputSingleModeSettingControl.isExpanded()) {
                  singleModeSettingControl = inputSingleModeSettingControl;
               } else if (settingComp.getModule().isExpanded()) {
                  inputSingleModeSettingControl.drawDropdownBackground(amount, inputAmount);
               }
            }

            if (settingControl instanceof ListComponent firstListComponent) {
               if (!settingComp.getModule().isExpanded()) {
                  firstListComponent.setDropdownExpanded(false);
               } else if (firstListComponent.isExpanded()) {
                  listComponent = firstListComponent;
               } else if (settingComp.getModule().isExpanded()) {
                  firstListComponent.drawDropdownBackground(amount, inputAmount);
               }
            }
         }
      }

      if (singleModeSettingControl != null) {
         GlowOutlineBatchRenderer.prepareRender();
         singleModeSettingControl.drawDropdownBackground(amount, inputAmount);
      }

      if (listComponent != null) {
         GlowOutlineBatchRenderer.prepareRender();
         listComponent.drawDropdownBackground(amount, inputAmount);
      }
   }

   public void renderModuleTooltip(float amount, float inputAmount) {
      if (!this.isPopupHovered(amount, inputAmount)) {
         for (ModuleComponent moduleComponent : moduleComponents) {
            float y = moduleComponent.getY() + 28.0F;
            float computedAmount = y + moduleComponent.getHeight() - 28.0F;
            if (!(inputAmount < y) && !(inputAmount > computedAmount)) {
               for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
                  if (MathPrecisionHelper.isHovered(amount, inputAmount, settingComponent.getX(), settingComponent.getY(), settingComponent.getWidth(), settingComponent.getHeight())) {
                     float computedY = settingComponent.getY();
                     float height = computedY + settingComponent.getHeight();
                     if (height > y && computedY < computedAmount) {
                        String text = getModuleTooltipText(settingComponent.getModule());
                        if (text != null && !text.isEmpty()) {
                           float fontSize = 12.0F;
                           int x = (int)((fun.shpak.ui.GuiScaleController.getAlpha() - fun.shpak.ui.UiFonts.REGULAR.getStringWidth(text, fontSize)) / 2.0);
                           fun.shpak.ui.UiFonts.REGULAR.drawCenteredString(text, x, moduleComponent.getY() - 35.0F, ThemeColorRegistry.getColor(ThemePalette.TOOLTIP), fontSize);
                        }

                        return;
                     }
                  }
               }
            }
         }
      }
   }

   public void filterModulesBySearch() {
      String text = this.searchInputTimer.getText().toLowerCase();
      byte byteValue = 0;

      for (ModuleComponent moduleComponent : moduleComponents) {
         if (text.isEmpty()) {
            if (moduleComponent.getSettingComponents().size() != moduleComponent.getModules().size()) {
               byteValue = 1;
            }

            moduleComponent.setSettingComponents(new ArrayList<>(moduleComponent.getModules()));
         } else {
            List settingComponents = moduleComponent.getModules()
               .stream()
               .filter(settingComponent -> settingComponent.getModule().getLocalizedName().toLowerCase().contains(text) || settingComponent.getModule().getName().toLowerCase().contains(text))
               .collect(Collectors.toList());
            if (moduleComponent.getSettingComponents().size() != settingComponents.size()) {
               byteValue = 1;
            }

            moduleComponent.setSettingComponents(settingComponents);
         }
      }

      if (byteValue != 0) {
         this.collapseDropdowns();
      }
   }

   public boolean handleColorPickerClick(float amount, float inputAmount, int index) {
      byte byteValue = 0;
      byte computedByteValue = 0;

      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
               fun.shpak.ui.component.ThemeColorSwatch modeDropdown = settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch ? themeColorSwatch : settingControl.getModeDropdown();
               if (modeDropdown != null && modeDropdown.isColorPickerOpened()) {
                  byteValue = 1;
                  ColorPalettePicker colorPalettePicker = modeDropdown.getColorPalettePicker();
                  if (MathPrecisionHelper.isHovered(amount, inputAmount, colorPalettePicker.getPickerX() + 7.0F, colorPalettePicker.getPickerY(), colorPalettePicker.getColor(), colorPalettePicker.getPickerHeight())) {
                     modeDropdown.mouseClicked(amount, inputAmount, index);
                     computedByteValue = 1;
                  }
               }
            }
         }
      }

      if (byteValue != 0 && computedByteValue == 0) {
         this.closeAllPopups();
         return true;
      } else {
         return (((computedByteValue) & 1) != 0);
      }
   }

   public void forEachDropdown(Consumer<fun.shpak.ui.component.ThemeColorSwatch> consumer) {
      for (ModuleComponent moduleComponent : moduleComponents) {
         for (SettingComponent settingComponent : moduleComponent.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl settingControl : settingComponent.getAnimationTimers()) {
               if (settingControl instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch) {
                  consumer.accept(themeColorSwatch);
               }

               if (settingControl.getModeDropdown() != null) {
                  consumer.accept(settingControl.getModeDropdown());
               }
            }
         }
      }
   }

   public boolean handleExpandedDropdownClick(float amount, float speed, int count) {
      for (ModuleComponent modComp : moduleComponents) {
         for (SettingComponent setComp : modComp.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl timer : setComp.getAnimationTimers()) {
               if (timer instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl && singleModeSettingControl.isExpanded()) {
                  singleModeSettingControl.mouseClicked(amount, speed, count);
                  return true;
               }

               if (timer instanceof ListComponent listComponent && listComponent.isExpanded()) {
                  listComponent.mouseClicked(amount, speed, count);
                  return true;
               }
            }
         }
      }

      return false;
   }

   public void closeAllPopups() {
      for (ModuleComponent modComp : moduleComponents) {
         for (SettingComponent setComp : modComp.getSettingComponents()) {
            for (fun.shpak.ui.component.SettingControl timer : setComp.getAnimationTimers()) {
               if (timer instanceof fun.shpak.ui.component.ThemeColorSwatch themeColorSwatch && themeColorSwatch.isColorPickerOpened()) {
                  themeColorSwatch.setColorPickerOpened(false);
               }

               if (timer.getModeDropdown() != null && timer.getModeDropdown().isColorPickerOpened()) {
                  timer.getModeDropdown().setColorPickerOpened(false);
               }

               if (timer instanceof fun.shpak.ui.component.SingleModeSettingControl singleModeSettingControl) {
                  singleModeSettingControl.setDropdownExpanded(false);
               }

               if (timer instanceof ListComponent listComponent) {
                  listComponent.setDropdownExpanded(false);
               }
            }
         }
      }
   }

   public void renderColorPickerPopup(SettingComponent settingComp, fun.shpak.ui.component.ThemeColorSwatch dropdown, float amount, float speed) {
      if (!settingComp.getModule().isExpanded() && dropdown.isColorPickerOpened()) {
         dropdown.setColorPickerOpened(false);
      }

      ColorPalettePicker picker = dropdown.getColorPalettePicker();
      picker.getProgressAnim().setExpanded(dropdown.isColorPickerOpened() && settingComp.getModule().isExpanded());
      picker.getProgressAnim().setSpeed(0.26F);
      if (picker.getProgressAnim().getProgress() > 0.0F) {
         GlowOutlineBatchRenderer.prepareRender();
         picker.renderAt(dropdown.getX() + dropdown.getWidth(), dropdown.getY());
         picker.beginAnimatedTransform(amount, speed);
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext drawContext, int mouseX, int mouseY, float delta) {
      this.yAnim.setExpanded(!this.dragging);
      this.yAnim.setSpeed(0.3F);
      if (this.dragging && this.yAnim.getFactor() <= 0.0F) {
         super.close();
      } else {
         this.renderBackground(drawContext, mouseX, mouseY, delta);
         DeltaTimeHelper.resetDelta();
         fun.shpak.ui.GuiScaleController.updateGuiScale();
         this.updateDropdownAnimations();
         Render2D.beginOverlayFrame(drawContext);

         try {
            fun.shpak.ui.GuiScaleController.applyGuiScale();
            this.renderGuiContent();
         } finally {
            GlowOutlineBatchRenderer.setOutlineAlpha(1.0F);
            ComponentLayoutHelper.resetScissor();
            Render2D.endRender();
            Render2D.resetRenderScale();
         }
      }
   }
}
