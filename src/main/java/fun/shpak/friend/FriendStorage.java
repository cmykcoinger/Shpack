package fun.shpak.friend;

import java.util.ArrayList;
import java.util.List;

public class FriendStorage {
   public final List<String> friendNames = new ArrayList<>();

   public boolean isFriend(String text) {
      return this.friendNames.contains(text);
   }

   public void add(String text) {
      if (!text.isEmpty()) {
         this.friendNames.add(text);
      }
   }

   public void clear() {
      this.friendNames.clear();
   }

   public void remove(String text) {
      this.friendNames.remove(text);
   }

   public boolean isEmpty() {
      return this.friendNames.isEmpty();
   }

   public List<String> getFriendNames() {
      return this.friendNames;
   }
}
