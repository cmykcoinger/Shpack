package fun.shpak.setting;

import java.util.function.Supplier;

public class ActionSetting extends Setting {
   public String buttonName;
   public Runnable action;

   public ActionSetting(String inputName, Runnable runnable) {
      this(inputName, "Click", runnable);
   }

   public ActionSetting(String inputName, String name, Runnable runnable) {
      super(inputName);
      this.buttonName = name;
      this.action = runnable;
   }

   public void run() {
      if (this.action != null) {
         this.action.run();
      }
   }

   public Runnable getAction() {
      return this.action;
   }

   public void setAction(Runnable runnable) {
      this.action = runnable;
   }

   public fun.shpak.setting.ActionSetting visible(Supplier<Boolean> inputVisibility) {
      super.visibility = inputVisibility;
      return this;
   }

   public String getButtonName() {
      return this.buttonName;
   }

   public void setButtonName(String inputButtonName) {
      this.buttonName = inputButtonName;
   }
}
