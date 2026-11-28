package fun.shpak.module.api;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventManager;
import fun.shpak.setting.Setting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.animation.FloatInterpolator;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.EasingFunctions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public abstract class Module implements IMinecraft {
   public String name;
   public String desc;
   public int bindKey;
   public Category category;
   public boolean expanded;
   public boolean enabled;
   public boolean hidden;
   public final List<Setting> settings = new ArrayList<>();
   public final fun.shpak.util.animation.FloatInterpolator animation = new fun.shpak.util.animation.FloatInterpolator(60.0F, 11.0F, EasingFunctions.linear);
   public final fun.shpak.util.animation.FloatInterpolator toggleAnimation = new fun.shpak.util.animation.FloatInterpolator(0.0F, 11.0F, EasingFunctions.linear);

   public Module(String inputName, String name, Category category) {
      this.name = inputName;
      this.desc = name;
      this.category = category;
      this.bindKey = -1;
   }

   public Module(String inputName, Category category) {
      this.name = inputName;
      this.desc = "NULLABLE";
      this.category = category;
      this.bindKey = -1;
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public String getLocalizedName() {
      return Shpak.INSTANCE.languageManager == null ? this.name : Shpak.INSTANCE.languageManager.translate(this.name);
   }

   public String getLocalizedDesc() {
      return Shpak.INSTANCE.languageManager == null ? this.desc : Shpak.INSTANCE.languageManager.translate(this.desc);
   }

   public fun.shpak.util.animation.FloatInterpolator getAnimation() {
      return this.animation;
   }

   public String getName() {
      return this.name;
   }

   public Category getCategory() {
      return this.category;
   }

   public void onDisable() {
      this.enabled = false;
      EventManager.unregister(this);
      this.animation.setTarget(0.0F);
      AlertTimer.showAlert(this.name, this.category.getIcon(), false);
   }

   public void setState(boolean enabled) {
      boolean wasEnabled = this.enabled;
      this.enabled = enabled;

      try {
         if (enabled) {
            this.onEnable();
         } else if (wasEnabled) {
            this.onDisable();
         }
      } catch (Exception exception) {
         this.enabled = false;
         this.onDisable();
      }
   }

   public void onEnable() {
      this.enabled = true;
      EventManager.register(this);
      this.animation.setTarget(1.0F);
      AlertTimer.showAlert(this.name, this.category.getIcon(), true);
   }

   public void toggle() {
      this.enabled = ((((!this.enabled ? 1 : 0)) & 1) != 0);
      if (this.enabled) {
         this.onEnable();
      } else {
         this.onDisable();
      }
   }

   public String getDesc() {
      return this.desc;
   }

   public boolean isHidden() {
      return this.hidden;
   }

   public void addSettings(Setting... settingArray) {
      if (settingArray != null && settingArray.length != 0) {
         Arrays.stream(settingArray).filter(Objects::nonNull).forEach(this.settings::add);
      }
   }

   public fun.shpak.util.animation.FloatInterpolator getToggleAnimation() {
      return this.toggleAnimation;
   }

   public void setName(String inputName) {
      this.name = inputName;
   }

   public int getKey() {
      return this.bindKey;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setDesc(String inputDesc) {
      this.desc = inputDesc;
   }

   public void setKey(int key) {
      this.bindKey = key;
   }

   public void setCategory(Category category) {
      this.category = category;
   }

   public void setHidden(boolean hidden) {
      this.hidden = hidden;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public void setExpanded(boolean enabled) {
      this.expanded = enabled;
   }
}
