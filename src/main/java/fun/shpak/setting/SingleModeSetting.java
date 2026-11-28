package fun.shpak.setting;

import fun.shpak.core.Shpak;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public class SingleModeSetting extends Setting {
   public List<String> modesList;
   public String currentMode;
   public int modeIndex;

   public SingleModeSetting(String inputName, String name, String... stringArray) {
      super(inputName);
      this.modesList = Arrays.asList(stringArray);
      this.modeIndex = this.modesList.indexOf(name);
      if (this.modeIndex < 0) {
         this.modeIndex = 0;
      }

      this.currentMode = this.modesList.get(this.modeIndex);
   }

   public fun.shpak.setting.SingleModeSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public void setModeIndex(int count) {
      this.modeIndex = count;
   }

   public void setModesList(List<String> list) {
      this.modesList = list;
   }

   public void setCurrentMode(String inputCurrentMode) {
      this.currentMode = inputCurrentMode;
   }

   public String getLocalizedMode(String result) {
      return Shpak.INSTANCE.languageManager == null ? result : Shpak.INSTANCE.languageManager.translate(result);
   }

   public int getModeIndex() {
      return this.modeIndex;
   }

   public List<String> getModesList() {
      return this.modesList;
   }

   public String getCurrentLocalizedMode() {
      return this.getLocalizedMode(this.currentMode);
   }

   public boolean is(String text) {
      return this.currentMode.equals(text);
   }

   public String getCurrentMode() {
      return this.currentMode;
   }

   public void setMode(String inputCurrentMode) {
      int computedModeIndex = this.modesList.indexOf(inputCurrentMode);
      if (computedModeIndex >= 0) {
         this.currentMode = inputCurrentMode;
         this.modeIndex = computedModeIndex;
      }
   }
}
