package fun.shpak.module.api;

public enum Category {
   COMBAT("Combat", "b"),
   MOVEMENT("Movement", "c"),
   RENDER("Render", "d"),
   MISC("Misc", "h"),
   PLAYER("Player", "e");

   public final String displayName;
   public final String icon;

   private Category(String inputDisplayName, String inputIcon) {
      this.displayName = inputDisplayName;
      this.icon = inputIcon;
   }

   public String getIcon() {
      return this.icon;
   }

   public String getDisplayName() {
      return this.displayName;
   }
}
