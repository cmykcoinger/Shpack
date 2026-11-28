package fun.shpak.ui;

import fun.shpak.module.api.Category;

public enum ClickGuiCategory {
   Combat(Category.COMBAT, "\ue202"),
   Movement(Category.MOVEMENT, "\ue203"),
   Render(Category.RENDER, "\ue206"),
   Player(Category.PLAYER, "\ue204"),
   Misc(Category.MISC, "\ue205");

   public final Category category;
   public final String icon;

   private ClickGuiCategory(Category inputCategory, String inputIcon) {
      this.category = inputCategory;
      this.icon = inputIcon;
   }

   public String getIcon() {
      return this.icon;
   }
}
