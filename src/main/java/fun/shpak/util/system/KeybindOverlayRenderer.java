package fun.shpak.util.system;

import fun.shpak.module.api.Module;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.ScissorUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.InputUtil.Type;

public final class KeybindOverlayRenderer {
   public final Map<Module, KeybindOverlayRenderer.KeybindEntry> keybindEntryMap = new LinkedHashMap<>();
   public final List<Module> activeModules = new ArrayList<>();
   public final List<KeybindOverlayRenderer.KeybindEntry> visibleEntries = new ArrayList<>();
   public final AnimationModel widthAnimation = new AnimationModel();
   public final AnimationModel heightAnimation = new AnimationModel();
   public final AnimationModel alphaAnimation = new AnimationModel();
   public Collection<Module> modules;
   public boolean visible;
   public boolean empty;

   public void reset() {
      this.keybindEntryMap.clear();
      this.activeModules.clear();
      this.visibleEntries.clear();
      this.widthAnimation.setValue(0.0);
      this.heightAnimation.setValue(23.0);
      this.alphaAnimation.setValue(0.0);
      this.empty = false;
      this.modules = null;
      this.visible = false;
   }

   public void render(HudElementAnchor hudElementAnchor) {
      this.collectActiveModules();

      for (Module module : this.activeModules) {
         KeybindOverlayRenderer.KeybindEntry keybindEntry = this.keybindEntryMap.get(module);
         if (keybindEntry != null) {
            keybindEntry.active = false;
         }
      }

      for (Module firstModule : this.activeModules) {
         if (firstModule.isEnabled()) {
            int count = firstModule.getKey();
            if (count >= 0) {
               KeybindOverlayRenderer.KeybindEntry computedKeybindEntry = this.keybindEntryMap.computeIfAbsent(firstModule, KeybindOverlayRenderer.KeybindEntry::new);
               computedKeybindEntry.active = true;
               computedKeybindEntry.setKeyCode(count);
            }
         }
      }

      this.animateEntries();
      boolean enabled = MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
      int index = !enabled && this.visibleEntries.isEmpty() ? 0 : 1;
      this.alphaAnimation.advance();
      this.alphaAnimation
         .animate(index != 0 ? 1.0 : 0.0, index != 0 ? 0.2F : 0.14F, index != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
      float alpha = Math.clamp(this.alphaAnimation.getValue(), 0.0F, 1.0F);
      hudElementAnchor.elementVisible = ((((index == 0 && !this.alphaAnimation.isAnimating() && !(alpha > 0.01F) ? 0 : 1)) & 1) != 0);
      if (!hudElementAnchor.elementVisible) {
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
         this.empty = false;
      } else {
         float currentValue = 90.0F;

         for (KeybindOverlayRenderer.KeybindEntry firstKeybindEntry : this.visibleEntries) {
            float textWidth = Fonts.SF_BOLD.getStringWidth(firstKeybindEntry.module.getName(), 5.6F);
            float computedTextWidth = Fonts.SF_BOLD.getStringWidth(firstKeybindEntry.keyText, 5.6F);
            currentValue = Math.max(currentValue, 32.0F + textWidth + computedTextWidth);
         }

         if (!this.visible) {
            this.widthAnimation.setValue(currentValue);
            this.visible = true;
         } else {
            this.widthAnimation.advance();
            if (Math.abs(this.widthAnimation.getTargetValue() - currentValue) > 0.1F) {
               this.widthAnimation.animateEasing(currentValue, 0.15F, EasingFunctions.easeOutCubic);
            }
         }

         for (int computedIndex = 0; computedIndex < this.visibleEntries.size(); computedIndex++) {
            KeybindOverlayRenderer.KeybindEntry secondKeybindEntry = this.visibleEntries.get(computedIndex);
            if (!secondKeybindEntry.initialized) {
               secondKeybindEntry.yAnim.setValue(computedIndex * 11.0F);
               secondKeybindEntry.initialized = true;
            } else {
               secondKeybindEntry.yAnim.animate(computedIndex * 11.0F, 0.18F, EasingFunctions.easeOutCubic, true);
            }
         }

         if (!this.empty) {
            this.heightAnimation.setValue(23.0);
            this.empty = true;
         }

         this.heightAnimation.advance();
         this.heightAnimation.animate(23.0F + this.visibleEntries.size() * 11.0F, 0.2F, EasingFunctions.easeOutCubic, true);
         float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
         float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
         float width = this.widthAnimation.getValue();
         float height = this.heightAnimation.getValue();
         hudElementAnchor.elementSize.set(width, height);
         ArmorStatusOverlay.renderWatermarkBackground(x, y, width, height, alpha);
         int color = ArmorStatusOverlay.getTextColor(alpha);
         int computedColor = NumberFormatUtil.colorWithAlpha(alpha);
         Fonts.SF_BOLD.drawString("Keybinds", x + 6.0F, y + 6.0F, 6.2F, color);
         Fonts.fontBold2.drawString("\ue201", x + width - 11.5F, y + 6.2F, 6.5F, computedColor);
         if (!this.visibleEntries.isEmpty()) {
            ScissorUtil.pushRoundedScissor(x + 4.0F, y + 18.0F, width - 8.0F, Math.max(0.0F, height - 20.0F), 2.0F);

            try {
               for (KeybindOverlayRenderer.KeybindEntry thirdKeybindEntry : this.visibleEntries) {
                  float computedAlpha = alpha * Math.clamp(thirdKeybindEntry.alphaAnim.getValue(), 0.0F, 1.0F);
                  if (!(computedAlpha <= 0.001F)) {
                     float value = Math.clamp(thirdKeybindEntry.slideAnim.getValue(), 0.0F, 1.0F);
                     float amount = 4.5F * (1.0F - value);
                     float computedValue = y + 18.0F + thirdKeybindEntry.yAnim.getValue();
                     int firstColor = ArmorStatusOverlay.getTextColor(computedAlpha);
                     int secondColor = ArmorStatusOverlay.getSecondaryTextColor(computedAlpha);
                     int thirdColor = NumberFormatUtil.colorWithAlpha(computedAlpha);
                     float computedAmount = x + width - 11.5F;
                     float firstAmount = computedAmount - 3.5F;
                     float firstTextWidth = Fonts.SF_BOLD.getStringWidth(thirdKeybindEntry.keyText, 5.6F);
                     Fonts.SF_BOLD.drawString(thirdKeybindEntry.module.getName(), x + 6.0F - amount, computedValue + 4.0F, 5.6F, firstColor);
                     Fonts.SF_BOLD.drawString(thirdKeybindEntry.keyText, firstAmount - 2.5F - firstTextWidth + amount, computedValue + 4.0F, 5.6F, secondColor);
                     Render2D.drawQuad(firstAmount + amount, computedValue + 6.4F, 0.5F, 2.0F, ArmorStatusOverlay.calculatePulseAlpha(computedAlpha));
                     Fonts.fontBold2.drawString(thirdKeybindEntry.iconText, computedAmount + amount, computedValue + 4.375F, 6.5F, thirdColor);
                  }
               }
            } finally {
               ScissorUtil.popScissor();
            }
         }
      }
   }

   public void collectActiveModules() {
      ObjectArrayList<Module> computedModules = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules();
      if (this.modules != computedModules) {
         this.modules = computedModules;
         this.activeModules.clear();
         this.keybindEntryMap.clear();
         this.visibleEntries.clear();
         this.visible = false;

         for (Module module : computedModules) {
            if (!(module instanceof InterfaceModule)) {
               this.activeModules.add(module);
            }
         }
      }
   }

   public void animateEntries() {
      this.visibleEntries.clear();
      int index = 0;
      long elapsedMillis = StopwatchTimer.getElapsedMillis();
      Iterator iterator = this.keybindEntryMap.values().iterator();

      while (iterator.hasNext()) {
         KeybindOverlayRenderer.KeybindEntry keybindEntry = (KeybindOverlayRenderer.KeybindEntry)iterator.next();
         keybindEntry.alphaAnim.advance();
         keybindEntry.slideAnim.advance();
         keybindEntry.yAnim.advance();
         if (keybindEntry.active != keybindEntry.prevActive) {
            keybindEntry.prevActive = keybindEntry.active;
            keybindEntry.pendingHide = keybindEntry.active;
            if (keybindEntry.active) {
               long value = keybindEntry.alphaAnim.getValue() > 0.01F ? 0L : Math.min(index++ * 20L, 70L);
               keybindEntry.hideTimer = elapsedMillis + value;
            } else {
               keybindEntry.alphaAnim.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
               keybindEntry.slideAnim.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
            }
         }

         if (keybindEntry.pendingHide && elapsedMillis >= keybindEntry.hideTimer) {
            keybindEntry.pendingHide = false;
            keybindEntry.alphaAnim.animateEasing(1.0, 0.15F, EasingFunctions.easeOutCubic);
            keybindEntry.slideAnim.animateEasing(1.0, 0.22F, EasingFunctions.easeOutQuint);
         }

         if (!keybindEntry.active && !keybindEntry.alphaAnim.isAnimating() && !keybindEntry.slideAnim.isAnimating() && keybindEntry.alphaAnim.getValue() <= 0.01F) {
            iterator.remove();
         } else {
            this.visibleEntries.add(keybindEntry);
         }
      }
   }

   public static String getKeyName(int keyCode) {
      try {
         String fromCode = Type.KEYSYM.createFromCode(keyCode).getLocalizedText().getString();
         if (fromCode != null && !fromCode.isBlank()) {
            return fromCode.length() == 1 ? fromCode.toUpperCase(Locale.ROOT) : fromCode;
         } else {
            return "Key " + keyCode;
         }
      } catch (RuntimeException exception) {
         return "Key " + keyCode;
      }
   }

   public static String formatCompactKeyName(int index) {
      boolean enabled = KeyNameUtil.isEnabled(index);
      int computedIndex = enabled ? KeyNameUtil.getMouseButton(index) : index;
      return formatKeyName(computedIndex, enabled)
         .replace("Backspace", "Back")
         .replace("Delete", "Del")
         .replace("Insert", "Ins")
         .replace("Page Down", "PgDn")
         .replace("Page Up", "PgUp")
         .toUpperCase(Locale.ROOT);
   }

   public static String formatKeyName(int keyCode, boolean enabled) {
      if (keyCode < 0) {
         return "None";
      }

      if (enabled) {
         return "Mouse " + (keyCode + 1);
      }

      if (keyCode >= 65 && keyCode <= 90) {
         return Character.toString((char)(65 + keyCode - 65));
      }

      if (keyCode >= 48 && keyCode <= 57) {
         return Character.toString((char)(48 + keyCode - 48));
      }

      if (keyCode >= 290 && keyCode <= 314) {
         return "F" + (keyCode - 290 + 1);
      }

      return switch (keyCode) {
         case 32 -> "Space";
         case 256 -> "Esc";
         case 257, 335 -> "Enter";
         case 258 -> "Tab";
         case 259 -> "Backspace";
         case 260 -> "Insert";
         case 261 -> "Delete";
         case 262 -> "Right";
         case 263 -> "Left";
         case 264 -> "Down";
         case 265 -> "Up";
         case 266 -> "Page Up";
         case 267 -> "Page Down";
         case 268 -> "Home";
         case 269 -> "End";
         case 280 -> "Caps Lock";
         case 281 -> "Scroll Lock";
         case 282 -> "Num Lock";
         case 283 -> "Printscreen";
         case 284 -> "Pause";
         case 340 -> "LShift";
         case 341 -> "LCtrl";
         case 342 -> "LAlt";
         case 343 -> "LWin";
         case 344 -> "RShift";
         case 345 -> "RCtrl";
         case 346 -> "RAlt";
         case 347 -> "RWin";
         default -> getKeyName(keyCode);
      };
   }

   public static final class KeybindEntry {
      public final Module module;
      public final String iconText;
      public final AnimationModel alphaAnim = new AnimationModel();
      public final AnimationModel slideAnim = new AnimationModel();
      public final AnimationModel yAnim = new AnimationModel();
      public String keyText = "";
      public int keyCode = Integer.MIN_VALUE;
      public boolean active;
      public boolean prevActive;
      public boolean pendingHide;
      public boolean initialized;
      public long hideTimer;

      public KeybindEntry(Module inputModule) {
         this.module = inputModule;

         this.iconText = switch (inputModule.getCategory()) {
            case COMBAT -> "\ue202";
            case MOVEMENT -> "\ue203";
            case PLAYER -> "\ue204";
            case MISC -> "\ue205";
            case RENDER -> "\ue206";
         };
         this.alphaAnim.setValue(0.0);
         this.slideAnim.setValue(0.0);
         this.yAnim.setValue(0.0);
      }

      public void setKeyCode(int count) {
         if (this.keyCode != count) {
            this.keyCode = count;
            this.keyText = KeybindOverlayRenderer.formatCompactKeyName(count);
         }
      }
   }
}
