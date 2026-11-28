package fun.shpak.util.player;
import fun.shpak.util.render.*;
import fun.shpak.util.player.SpecialItemRegistry;

import fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public final class SpecialItemRegistry {
   public static final Pattern TALISMAN_NAME_PATTERN = Pattern.compile(
      "(?i)(Сфера|Талисман) (Хаоса|Сатира|Бестии|Ареса|Гидры|Икара|Титана|Эрида|Крушителя|Раздора|Тирана|Ярости|Вихря|Мрака|Карателя|Демона)"
   );
   public static final Pattern FORMATTING_PATTERN = Pattern.compile("(?i)§#[0-9a-f]{6}|§x(§[0-9a-f]){6}|§.");
   public static final Pattern PARENTHETICAL_SUFFIX_PATTERN = Pattern.compile("\\s*\\(.*");

   public static final Map<String, fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry> specialItems = new HashMap<>();
   public static final Map<String, String> talismanAliases = new HashMap<>();
   public static final Map<String, String> tippedArrowAliases = new HashMap<>();
   public static final Map<String, String[]> potionLoreMarkers = new HashMap<>();
   public static final Map<String, String[]> itemLoreMarkers = new HashMap<>();

   public static void register(fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry specialItemEntry) {
      specialItems.put(specialItemEntry.id(), specialItemEntry);
   }

   public static List<String> getCleanLore(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         LoreComponent loreComponent = (LoreComponent)itemStack.get(DataComponentTypes.LORE);
         if (loreComponent != null && !loreComponent.lines().isEmpty()) {
            ArrayList result = new ArrayList();

            for (Text text : loreComponent.lines()) {
               if (text != null) {
                  result.add(formatColor(text.getString()).trim());
               }
            }

            return result;
         } else {
            return Collections.emptyList();
         }
      } else {
         return Collections.emptyList();
      }
   }

   public static boolean hasLoreMarker(ItemStack itemStack, String text) {
      if (text != null && !text.isEmpty()) {
         String computedText = text.toLowerCase(Locale.ROOT);

         for (String firstText : getCleanLore(itemStack)) {
            if (firstText.toLowerCase(Locale.ROOT).contains(computedText)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean hasAllLoreMarkers(ItemStack itemStack, String... textArray) {
      if (textArray != null && textArray.length != 0) {
         List<String> entries = getCleanLore(itemStack);

         for (String text : textArray) {
            byte byteValue = 0;
            String computedText = text.toLowerCase(Locale.ROOT);

            for (String firstText : entries) {
               if (firstText.toLowerCase(Locale.ROOT).contains(computedText)) {
                  byteValue = 1;
                  break;
               }
            }

            if (byteValue == 0) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static String getFormattedDisplayName(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         for (fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry specialItemEntry : specialItems.values()) {
            if (specialItemEntry.matches(itemStack)) {
               return specialItemEntry.canonicalFormatted();
            }
         }

         String text = getTalismanName(itemStack);
         if (!text.isEmpty()) {
            return "§#ffd700" + text;
         }

         String computedText = getPotionName(itemStack);
         if (!computedText.isEmpty()) {
            return "§#e67e22" + computedText;
         }

         String firstText = getTippedArrowName(itemStack);
         if (!firstText.isEmpty()) {
            return "§#00ffff" + firstText;
         }

         String secondText = getSpecialItemName(itemStack);
         return !secondText.isEmpty() ? "§#9b59b6" + secondText : "";
      } else {
         return "";
      }
   }

   public static String formatItemName(String text, Item item) {
      if (text != null) {
         String name = text.toLowerCase(Locale.ROOT);
         if (name.contains("дезориентаци")) {
            return "§#00e45d[§#00d971★§#00ce86]§#00c29a §#00b7aeД§#00acc2е§#00a1d7з§#0095ebо§#008affр§#1479f7и§#2868f0е§#3c56e8н§#5145e1т§#6534d9а§#7923d1ц§#8d11caи§#a100c2я";
         }

         if (name.contains("явная пыль") || name.contains("пыл")) {
            return "§#55ffff[§#55fff5★§#55ffec]§#55ffe2 §#55ffd9Я§#55ffcfв§#55ffc5н§#55ffbcа§#55ffb2я§#55ffa8 §#55ff9fп§#55ff95ы§#55ff8cл§#55ff82ь";
         }

         if (name.contains("снег") || name.contains("снежок")) {
            return "§#00ffc1[§#00fdc1★§#00fbc1]§#00fac1 §#00f8c1С§#00f6c2н§#00f4c2е§#00f2c2ж§#00f1c2о§#00efc2к§#01edc2 §#01ebc2з§#01eac2а§#01e8c2м§#01e6c2о§#01e4c3р§#01e2c3о§#01e1c3з§#01dfc3к§#01ddc3а";
         }

         if (name.contains("пласт")) {
            return "§#3d0072[§#450084★§#4d0095]§#5500a7 §#5e00b9П§#6600caл§#6e00dcа§#7600edс§#7e00ffт";
         }

         if (name.contains("трапк")) {
            return "§#5b0000[§#6d0000★§#7f0000]§#920000 §#a40000Т§#b60000р§#c80000а§#db0000п§#ed0000к§#ff0000а";
         }

         if (name.contains("аур")) {
            return "§#ffff55[§#ffee55★§#ffdd55]§#ffcd55 §#ffbc55Б§#ffab55о§#ff9a55ж§#fd8e5aь§#f98564я§#f57d6d §#f17477а§#ed6c81у§#e9638aр§#e55b94а";
         }

         if (name.contains("смерч")) {
            return "§#a50000[§#b00000★§#ba0000]§#c50000 §#cf0000О§#da0000г§#e50000н§#ef0000е§#fa0000н§#ff0700н§#ff1400ы§#ff2100й§#ff2e00 §#ff3b00с§#ff4800м§#ff5600е§#ff6300р§#ff7000ч";
         }

         if (name.contains("снотворн")) {
            return "§#3f0d9a§l[★]§#ffffff§l §#3f0d9a§lС§#31209f§lн§#2332a5§lо§#1545aa§lт§#0758af§lв§#0c66b8§lо§#2371c4§lр§#3a7cd1§lн§#5287dd§lо§#6992e9§lе";
         }

         if (name.contains("ассасин")) {
            return "§#414345§l[★]§#ffffff§l §#414345§lЗ§#463e40§lе§#4b393a§lл§#503435§lь§#542e30§lе§#59292a§l §#5e2425§lА§#631f20§lс§#681a1b§lс§#6d1515§lа§#710f10§lс§#760a0b§lи§#7b0505§lн§#800000§lа";
         }

         if (name.contains("свят")) {
            return "§#ffffcb§l[★]§#ffffff§l §#ffffcb§lС§#ffffbc§lв§#ffffac§lя§#ffff9d§lт§#ffff8e§lа§#ffff7f§lя§#fffe6f§l §#fffe60§lв§#fffe51§lо§#fffe41§lд§#fffe32§lа";
         }

         if (name.contains("гнев")) {
            return "§#8b0000§l[★]§#ffffff§l §#8b0000§lЗ§#a20e00§lе§#b91c00§lл§#d12900§lь§#e83700§lе§#ff4500§l §#ff5300§lГ§#ff6100§lн§#ff7000§lе§#ff7e00§lв§#ff8c00§lа";
         }

         if (name.contains("хлопушк")) {
            return "§#ff1493§l[★]§#ffffff§l §#ff0055§lХ§#ff3f3d§lл§#ff7e24§lо§#ffbd0c§lп§#dbe21d§lу§#92ec57§lш§#49f592§lк§#00ffcc§lа";
         }

         if (name.contains("паллад")) {
            return "§#d1ff5b§l[★]§#ffffff§l §#d1ff5b§lЗ§#d6ff6c§lе§#dbff7d§lл§#e0ff8e§lь§#e4ffa0§lе§#e9ffb1§l §#eeffc2§lП§#f3ffd3§lа§#eeffc2§lл§#e9ffb1§lл§#e4ffa0§lа§#e0ff8e§lд§#dbff7d§lи§#d6ff6c§lн§#d1ff5b§lа";
         }

         if (name.contains("радиац")) {
            return "§#7fff00§l[★]§#ffffff§l §#7fff00§lЗ§#73ea00§lе§#67d500§lл§#5bc000§lь§#4fab00§lе§#439600§l §#378100§lР§#2b6c00§lа§#1f5700§lд§#134200§lи§#072d00§lа§#001800§lц§#000300§lи§#000000§lи";
         }

         if (name.contains("прыгуч")) {
            return "§#22ff22§l[★]§#ffffff§l §#22ff22§lЗ§#26f526§lе§#2aeb2a§lл§#2ee12e§lь§#32d732§lе§#36cd36§l §#3ac33a§lП§#3eb93e§lр§#42af42§lы§#46a546§lг§#4a9b4a§lу§#4e914e§lч§#528752§lе§#567d56§lс§#5a735a§lт§#5e695e§lи";
         }

         if (name.contains("арбалет") || name.contains("crossbow")) {
            return "§#ffa500[★] Арбалет";
         }

         if (name.contains("ветер") || name.contains("ветра") || name.contains("wind")) {
            return "§#ffffff[★] Заряд ветра";
         }
      }

      if (item != null) {
         if (item == Items.ENDER_EYE) {
            return "§#00e45d[§#00d971★§#00ce86]§#00c29a §#00b7aeД§#00acc2е§#00a1d7з§#0095ebо§#008affр§#1479f7и§#2868f0е§#3c56e8н§#5145e1т§#6534d9а§#7923d1ц§#8d11caи§#a100c2я";
         }

         if (item == Items.SUGAR) {
            return "§#55ffff[§#55fff5★§#55ffec]§#55ffe2 §#55ffd9Я§#55ffcfв§#55ffc5н§#55ffbcа§#55ffb2я§#55ffa8 §#55ff9fп§#55ff95ы§#55ff8cл§#55ff82ь";
         }

         if (item == Items.SNOWBALL) {
            return "§#00ffc1[§#00fdc1★§#00fbc1]§#00fac1 §#00f8c1С§#00f6c2н§#00f4c2е§#00f2c2ж§#00f1c2о§#00efc2к§#01edc2 §#01ebc2з§#01eac2а§#01e8c2м§#01e6c2о§#01e4c3р§#01e2c3о§#01e1c3з§#01dfc3к§#01ddc3а";
         }

         if (item == Items.DRIED_KELP) {
            return "§#3d0072[§#450084★§#4d0095]§#5500a7 §#5e00b9П§#6600caл§#6e00dcа§#7600edс§#7e00ffт";
         }

         if (item == Items.NETHERITE_SCRAP) {
            return "§#5b0000[§#6d0000★§#7f0000]§#920000 §#a40000Т§#b60000р§#c80000а§#db0000п§#ed0000к§#ff0000а";
         }

         if (item == Items.PHANTOM_MEMBRANE) {
            return "§#ffff55[§#ffee55★§#ffdd55]§#ffcd55 §#ffbc55Б§#ffab55о§#ff9a55ж§#fd8e5aь§#f98564я§#f57d6d §#f17477а§#ed6c81у§#e9638aр§#e55b94а";
         }

         if (item == Items.FIRE_CHARGE) {
            return "§#a50000[§#b00000★§#ba0000]§#c50000 §#cf0000О§#da0000г§#e50000н§#ef0000е§#fa0000н§#ff0700н§#ff1400ы§#ff2100й§#ff2e00 §#ff3b00с§#ff4800м§#ff5600е§#ff6300р§#ff7000ч";
         }

         if (item == Items.CROSSBOW) {
            return "§#ffa500[★] Арбалет";
         }

         if (item == Items.WIND_CHARGE) {
            return "§#ffffff[★] Заряд ветра";
         }
      }

      return "";
   }

   public static String getTalismanName(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         String name = formatColor(itemStack.getName().getString());
         Matcher matcher = TALISMAN_NAME_PATTERN.matcher(name);
         if (matcher.find()) {
            return matcher.group(1).toLowerCase(Locale.ROOT) + " " + matcher.group(2);
         }

         for (Entry entry : talismanAliases.entrySet()) {
            if (name.contains((CharSequence)entry.getKey())) {
               return (String)entry.getValue();
            }
         }

         for (String text : getCleanLore(itemStack)) {
            for (Entry firstEntry : talismanAliases.entrySet()) {
               if (text.contains((CharSequence)firstEntry.getKey())) {
                  return (String)firstEntry.getValue();
               }
            }
         }

         return "";
      } else {
         return "";
      }
   }

   public static String getArrowEffectsKey(ItemStack itemStack) {
      if (itemStack != null && itemStack.isOf(Items.TIPPED_ARROW)) {
         ArrayList entries = new ArrayList();
         PotionContentsComponent potionContentsComponent = (PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS);
         if (potionContentsComponent != null) {
            for (StatusEffectInstance statusEffectInstance : potionContentsComponent.getEffects()) {
               String effectType = ((StatusEffect)statusEffectInstance.getEffectType().value()).getName().getString().replace("Мгновенное исцеление", "Исцеление");
               String text = new String[]{"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"}[Math.max(0, Math.min(9, statusEffectInstance.getAmplifier()))];
               entries.add(effectType + text);
            }
         }

         if (entries.isEmpty()) {
            for (String firstText : getCleanLore(itemStack)) {
               if (firstText.isEmpty()) {
                  break;
               }

               entries.add(PARENTHETICAL_SUFFIX_PATTERN.matcher(firstText).replaceAll(""));
            }
         }

         Collections.sort(entries);
         return String.join("\n", entries);
      } else {
         return "";
      }
   }

   public static String getTippedArrowName(ItemStack itemStack) {
      return tippedArrowAliases.getOrDefault(getArrowEffectsKey(itemStack), "");
   }

   public static String getPotionName(ItemStack itemStack) {
      for (Entry entry : potionLoreMarkers.entrySet()) {
         if (hasAllLoreMarkers(itemStack, (String[])entry.getValue())) {
            return (String)entry.getKey();
         }
      }

      return "";
   }

   public static String getSpecialItemName(ItemStack itemStack) {
      for (Entry entry : itemLoreMarkers.entrySet()) {
         if (hasAllLoreMarkers(itemStack, (String[])entry.getValue())) {
            return (String)entry.getKey();
         }
      }

      return "";
   }

   public static String formatColor(String text) {
      return text == null ? "" : FORMATTING_PATTERN.matcher(text).replaceAll("");
   }

   static {
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "desorientation",
            Items.ENDER_EYE,
            "§#00e45d[§#00d971★§#00ce86]§#00c29a §#00b7aeД§#00acc2е§#00a1d7з§#0095ebо§#008affр§#1479f7и§#2868f0е§#3c56e8н§#5145e1т§#6534d9а§#7923d1ц§#8d11caи§#a100c2я",
            "[★] Дезориентация",
            new String[]{"Звуковая волна", "Дезориентаци", "10 блоков", "Эффекты для противников"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "yavnaya_pyl",
            Items.SUGAR,
            "§#55ffff[§#55fff5★§#55ffec]§#55ffe2 §#55ffd9Я§#55ffcfв§#55ffc5н§#55ffbcа§#55ffb2я§#55ffa8 §#55ff9fп§#55ff95ы§#55ff8cл§#55ff82ь",
            "[★] Явная пыль",
            new String[]{"Световая вспышка", "Явная пыль", "Свечение", "10 блоков"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "sneg_zamorozka",
            Items.SNOWBALL,
            "§#00ffc1[§#00fdc1★§#00fbc1]§#00fac1 §#00f8c1С§#00f6c2н§#00f4c2е§#00f2c2ж§#00f1c2о§#00efc2к§#01edc2 §#01ebc2з§#01eac2а§#01e8c2м§#01e6c2о§#01e4c3р§#01e2c3о§#01e1c3з§#01dfc3к§#01ddc3а",
            "[★] Снежок заморозка",
            new String[]{"Ледяная сфера", "Снежок заморозка", "Заморозка", "7 блоков"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "plast",
            Items.DRIED_KELP,
            "§#3d0072[§#450084★§#4d0095]§#5500a7 §#5e00b9П§#6600caл§#6e00dcа§#7600edс§#7e00ffт",
            "[★] Пласт",
            new String[]{"Нерушимая стена", "Пласт", "Вертикальный", "Горизонтальный"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "trapka",
            Items.NETHERITE_SCRAP,
            "§#5b0000[§#6d0000★§#7f0000]§#920000 §#a40000Т§#b60000р§#c80000а§#db0000п§#ed0000к§#ff0000а",
            "[★] Трапка",
            new String[]{"Трапка", "Трапа", "Нерушимая ловушка"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "aura",
            Items.PHANTOM_MEMBRANE,
            "§#ffff55[§#ffee55★§#ffdd55]§#ffcd55 §#ffbc55Б§#ffab55о§#ff9a55ж§#fd8e5aь§#f98564я§#f57d6d §#f17477а§#ed6c81у§#e9638aр§#e55b94а",
            "[★] Божья аура",
            new String[]{"Божья аура", "Аура"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "fire_charge",
            Items.FIRE_CHARGE,
            "§#a50000[§#b00000★§#ba0000]§#c50000 §#cf0000О§#da0000г§#e50000н§#ef0000е§#fa0000н§#ff0700н§#ff1400ы§#ff2100й§#ff2e00 §#ff3b00с§#ff4800м§#ff5600е§#ff6300р§#ff7000ч",
            "[★] Огненный смерч",
            new String[]{"Огненный смерч", "Смерч"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "snotvornoe",
            Items.SPLASH_POTION,
            "§#3f0d9a§l[★]§#ffffff§l §#3f0d9a§lС§#31209f§lн§#2332a5§lо§#1545aa§lт§#0758af§lв§#0c66b8§lо§#2371c4§lр§#3a7cd1§lн§#5287dd§lо§#6992e9§lе",
            "[★] Снотворное",
            new String[]{"Снотворное", "снотворн"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "assassin",
            Items.SPLASH_POTION,
            "§#414345§l[★]§#ffffff§l §#414345§lЗ§#463e40§lе§#4b393a§lл§#503435§lь§#542e30§lе§#59292a§l §#5e2425§lА§#631f20§lс§#681a1b§lс§#6d1515§lа§#710f10§lс§#760a0b§lи§#7b0505§lн§#800000§lа",
            "[★] Зелье Ассасина",
            new String[]{"Зелье Ассасина", "ассасин"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "holy_water",
            Items.SPLASH_POTION,
            "§#ffffcb§l[★]§#ffffff§l §#ffffcb§lС§#ffffbc§lв§#ffffac§lя§#ffff9d§lт§#ffff8e§lа§#ffff7f§lя§#fffe6f§l §#fffe60§lв§#fffe51§lо§#fffe41§lд§#fffe32§lа",
            "[★] Святая вода",
            new String[]{"Святая вода", "свят"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "rage",
            Items.SPLASH_POTION,
            "§#8b0000§l[★]§#ffffff§l §#8b0000§lЗ§#a20e00§lе§#b91c00§lл§#d12900§lь§#e83700§lе§#ff4500§l §#ff5300§lГ§#ff6100§lн§#ff7000§lе§#ff7e00§lв§#ff8c00§lа",
            "[★] Зелье Гнева",
            new String[]{"Зелье Гнева", "гнев", "зелье гнева"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "hlopushka",
            Items.SPLASH_POTION,
            "§#ff1493§l[★]§#ffffff§l §#ff0055§lХ§#ff3f3d§lл§#ff7e24§lо§#ffbd0c§lп§#dbe21d§lу§#92ec57§lш§#49f592§lк§#00ffcc§lа",
            "[★] Хлопушка",
            new String[]{"Хлопушка", "хлопушк"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry(
            "palladin",
            Items.SPLASH_POTION,
            "§#d1ff5b§l[★]§#ffffff§l §#d1ff5b§lЗ§#d6ff6c§lе§#dbff7d§lл§#e0ff8e§lь§#e4ffa0§lе§#e9ffb1§l §#eeffc2§lП§#f3ffd3§lа§#eeffc2§lл§#e9ffb1§lл§#e4ffa0§lа§#e0ff8e§lд§#dbff7d§lи§#d6ff6c§lн§#d1ff5b§lа",
            "[★] Зелье Палладина",
            new String[]{"Зелье Палладина", "паллад", "зелье палладина"}
         )
      );
      register(
         new fun.shpak.util.player.SpecialItemRegistry.SpecialItemEntry("wind_charge", Items.WIND_CHARGE, "§#ffffff[★] Заряд ветра", "[★] Заряд ветра", new String[]{"Заряд ветра", "ветер", "порыв ветра"})
      );
      talismanAliases.put("Хаос искажает реальность", "сфера Хаоса");
      talismanAliases.put("Шёпот Сатира звучит", "сфера Сатира");
      talismanAliases.put("Звериная дикая мощь", "сфера Бестии");
      talismanAliases.put("Дух Ареса пылает внутри", "сфера Ареса");
      talismanAliases.put("Живучесть темных глубин", "сфера Гидры");
      talismanAliases.put("Хранит волю Икара", "сфера Икара");
      talismanAliases.put("Мощь Титанов крепка", "сфера Титана");
      talismanAliases.put("Холод Эриды вечен", "сфера Эрида");
      talismanAliases.put("Несокрушимая мощь", "талисман Крушителя");
      talismanAliases.put("Раздор жаждает хаоса", "талисман Раздора");
      talismanAliases.put("Тиран подавляет слабых", "талисман Тирана");
      talismanAliases.put("Чистая, дикая агрессия", "талисман Ярости");
      talismanAliases.put("Вихрь не знает покоя", "талисман Вихря");
      talismanAliases.put("Мрак сгущается рядом", "талисман Мрака");
      talismanAliases.put("Несёт строгий приговор", "талисман Карателя");
      talismanAliases.put("Печать разжигает ярость", "талисман Демона");
      talismanAliases.put("Иссушение III (0:05)", "Мучительная стрела");
      talismanAliases.put("Мучительная стрела", "Мучительная стрела");
      talismanAliases.put("Замедление III (0:03)", "Стрела Зевса");
      talismanAliases.put("Стрела Зевса", "Стрела Зевса");
      talismanAliases.put("Тошнота (0:05)", "Кровавая стрела");
      talismanAliases.put("Кровавая стрела", "Кровавая стрела");
      talismanAliases.put("Стрела обледенения", "Стрела обледенения");
      talismanAliases.put("Спешка III (0:05)", "Световая стрела");
      talismanAliases.put("Световая стрела", "Световая стрела");
      talismanAliases.put("Замедление V (0:07)", "Стрела терапии");
      talismanAliases.put("Стрела терапии", "Стрела терапии");
      tippedArrowAliases.put("Замедление III\nИссушение III\nОтравление III", "Мучительная стрела");
      tippedArrowAliases.put("Замедление III\nМоментальный урон II", "стрела Зевса");
      tippedArrowAliases.put("Слабость III\nСлепота\nТошнота\nУтомление", "Кровавая стрела");
      tippedArrowAliases.put("Скорость V\nСлепота\nСпешка III", "Световая стрела");
      tippedArrowAliases.put("Замедление V\nИсцеление\nСлабость", "стрела терапии");
      tippedArrowAliases.put("Замедление IX\nУтомление III", "стрела обледенения");
      tippedArrowAliases.put("Замедление potion.potency.8\nУтомление III", "стрела обледенения");
      potionLoreMarkers.put("Талисман Крушителя", new String[]{"+2 Твёрдость брони", "+2 Броня", "+4 Максимальное здоровье", "+3 Урон"});
      potionLoreMarkers.put("Талисман Карателя", new String[]{"+7 Урон", "+10% Скорость ходьбы", "-4 Максимальное здоровье"});
      potionLoreMarkers.put("Талисман Раздора", new String[]{"+10% Скорость", "+2 Максимальное здоровье", "+10% Скорость атаки", "-3 Броня", "+4 Урон"});
      potionLoreMarkers.put("Талисман Тирана", new String[]{"-4 Максимальное здоровье", "+2 Броня", "+2 Урон"});
      potionLoreMarkers.put("Талисман Ярости", new String[]{"-4 Максимальное здоровье", "+5 Урон"});
      potionLoreMarkers.put("Талисман Вихря", new String[]{"+15% Скорость", "+2 Максимальное здоровье", "+15% Скорость атаки"});
      potionLoreMarkers.put("Талисман Мрака", new String[]{"+1.5 Максимальное здоровье", "+1.5 Броня"});
      potionLoreMarkers.put("Талисман Демона", new String[]{"+10% Скорость атаки", "+2.5 Урон"});
      itemLoreMarkers.put("Меч Крушителя", new String[]{"Детекция III", "Окисление II", "Вампиризм II", "Опытный III", "Яд III"});
      itemLoreMarkers.put("Булава Крушителя", new String[]{"Опытный III", "Вампиризм II", "Окисление II", "Яд III", "Детекция III"});
      itemLoreMarkers.put("Кирка Крушителя", new String[]{"Паутина", "Магнит", "Пингер", "Опытный III", "Авто-Плавка", "Бульдозер II"});
      itemLoreMarkers.put(
         "Трезубец Крушителя",
         new String[]{
            "Детекция III", "Яд III", "Возвращение", "Вампиризм II", "Опытный III", "Окисление II", "Ступор III", "Притяжение II", "Подрывник", "Скаут III"
         }
      );
   }

public record SpecialItemEntry(String id, Item item, String canonicalFormatted, String cleanName, String[] loreMarkers) {

   public boolean matches(ItemStack itemStack) {
      if (itemStack == null || itemStack.isEmpty()) {
         return false;
      }

      if (this.item != null) {
         if (!itemStack.isOf(this.item)) {
            return false;
         }

         if (this.loreMarkers != null && this.loreMarkers.length != 0) {
            String name = itemStack.getName().getString().toLowerCase(Locale.ROOT);

            for (String text : this.loreMarkers) {
               if (fun.shpak.util.player.SpecialItemRegistry.hasLoreMarker(itemStack, text) || name.contains(text.toLowerCase(Locale.ROOT))) {
                  return true;
               }
            }

            return false;
         } else {
            return true;
         }
      } else {
         if (this.loreMarkers != null) {
            for (String firstText : this.loreMarkers) {
               if (fun.shpak.util.player.SpecialItemRegistry.hasLoreMarker(itemStack, firstText)) {
                  return true;
               }
            }
         }

         return false;
      }
   }
}
}
