package fun.shpak.lang;

public enum Language {
   RUSSIAN("Русский"),
   ENGLISH("English"),
   UKRAINIAN("Українська");

   public final String displayName;

   private Language(String displayName) {
      this.displayName = displayName;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public Language next() {
      Language[] values = values();
      return values[(this.ordinal() + 1) % values.length];
   }
}
