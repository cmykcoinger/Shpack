package fun.shpak.util.player;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.item.ItemConvertible;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemCooldownTracker.CooldownState;
import fun.shpak.util.system.ClientLogger;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.ItemCooldownManager.Entry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public final class ItemCooldownTracker implements IMinecraft {
   public final Map<Item, Float> cacheMap = new HashMap<>();
   public final Map<Item, Integer> intMap = new HashMap<>();
   public final Map<Item, Integer> intMap2 = new HashMap<>();
   public static final Map<Item, CooldownState> cacheMap2 = new LinkedHashMap<>();

   public static String formatDurationDescription(float amount) {
      if (amount <= 0.05F) {
         return "0.1 сек";
      } else if (amount >= 60.0F) {
         int index = (int)amount / 60;
         int computedIndex = (int)amount % 60;
         return index + ":" + (computedIndex < 10 ? "0" + computedIndex : String.valueOf(computedIndex));
      } else {
         return String.format(Locale.ROOT, "%.1f сек", amount);
      }
   }

   public static void notifyCooldown(String text, Item item, float posX) {
      CooldownState cooldownState = cacheMap2.get(item);
      if (cooldownState == null || !((float)(System.currentTimeMillis() - cooldownState.milliTimer) < cooldownState.durationMillis * 1000.0F)) {
         CooldownState computedCooldownState = cacheMap2.computeIfAbsent(item, inputItem -> new CooldownState());
         computedCooldownState.milliTimer = System.currentTimeMillis();
         computedCooldownState.durationMillis = posX;
      }
   }

   public static float getTrackedRemainingMillis(Item item) {
      CooldownState cooldownState = cacheMap2.get(item);
      return cooldownState == null ? 0.0F : Math.max(0.0F, cooldownState.durationMillis - (float)(System.currentTimeMillis() - cooldownState.milliTimer) / 1000.0F);
   }

   public float getRemainingSeconds(Item item) {
      if (IMinecraft.mc.player != null) {
         ItemCooldownManager itemCooldownManager = IMinecraft.mc.player.getItemCooldownManager();
         ItemStack itemStack = new ItemStack(item);
         if (!itemCooldownManager.isCoolingDown(itemStack)) {
            return 0.0F;
         }

         try {
            Identifier group = itemCooldownManager.getGroup(itemStack);
            Entry entry = (Entry)itemCooldownManager.entries.get(group);
            if (entry != null) {
               int index = Math.max(0, entry.endTick - itemCooldownManager.tick);
               return index / 20.0F;
            }
         } catch (Throwable exception) {
            ClientLogger.logException("cooldownEntry", "Кулдаун предмета не прочитан", exception);
         }
      }

      Integer integer = this.intMap2.get(item);
      return integer != null && integer > 0 ? this.getItemCooldown(item) * integer.intValue() / 20.0F : -1.0F;
   }

   public boolean isCoolingDown(Item item) {
      return IMinecraft.mc.player != null && IMinecraft.mc.player.getItemCooldownManager().isCoolingDown(new ItemStack(item));
   }

   public void updateCooldownEstimate(Item item) {
      if (IMinecraft.mc.player != null) {
         float itemCooldown = this.getItemCooldown(item);
         int index = IMinecraft.mc.player.age;
         Integer integer = this.intMap.get(item);
         Float floatValue = this.cacheMap.get(item);
         if (integer != null && floatValue != null) {
            int computedIndex = index - integer;
            float amount = floatValue - itemCooldown;
            if (computedIndex > 0 && amount > 1.0E-5F) {
               this.intMap2.put(item, Math.max(1, Math.round(computedIndex / amount)));
            }
         }

         this.cacheMap.put(item, itemCooldown);
         this.intMap.put(item, index);
      }
   }

   public static String formatDurationClock(float amount) {
      if (amount < 0.0F) {
         return "...";
      }

      int count = Math.max(0, (int)amount);
      if (count > 1200) {
         return "**:**";
      }

      int count2 = count / 60;
      int count3 = count % 60;
      return count2 + ":" + (count3 < 10 ? "0" + count3 : String.valueOf(count3));
   }

   public void syncCooldowns(Set<Item> set) {
      this.cacheMap.keySet().retainAll(set);
      this.intMap.keySet().retainAll(set);
      this.intMap2.keySet().retainAll(set);
   }

   public float getItemCooldown(Item item) {
      return IMinecraft.mc.player == null ? 0.0F : IMinecraft.mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(item), 0.0F);
   }

    public static final class CooldownState {
      public long milliTimer;
      public float durationMillis;
   }
}
