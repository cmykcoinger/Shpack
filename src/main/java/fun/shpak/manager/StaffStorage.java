package fun.shpak.manager;
import fun.shpak.util.system.*;

import java.util.ArrayList;
import java.util.List;

public class StaffStorage {
   public final List<String> staffNames = new ArrayList<>();

   public List<String> getStaffNames() {
      return this.staffNames;
   }

   public void add(String text) {
      if (!text.isEmpty()) {
         this.staffNames.add(text);
      }
   }

   public boolean contains(String text) {
      return this.staffNames.contains(text);
   }

   public void remove(String text) {
      this.staffNames.remove(text);
   }

   public boolean isEmpty() {
      return this.staffNames.isEmpty();
   }

   public void clear() {
      this.staffNames.clear();
   }
}
