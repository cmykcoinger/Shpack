package fun.shpak.util.system;

import java.io.Serializable;

public class SerializableDataContainer implements Serializable {
   public final String name;
   public final String label;

   public static SerializableDataContainer createButton(String inputLabel, String name) {
      inputLabel = inputLabel.substring(0, Math.min(inputLabel.length(), 31));
      return new SerializableDataContainer(inputLabel, name);
   }

   public SerializableDataContainer(String inputLabel, String name) {
      this.label = inputLabel;
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   public String getText() {
      return this.label;
   }
}
