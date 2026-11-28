package fun.shpak.module.misc;

import fun.shpak.mixin.HandledScreenAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.player.AuctionLoreParser;
import fun.shpak.setting.ColorSetting;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.Slot;

public class AucHelperModule extends Module {
   public static final AucHelperModule INSTANCE = new AucHelperModule();
   public final SliderSetting maxPriceSlider = new SliderSetting("Кол-во слотов", 3.0F, 1.0F, 9.0F, 1.0F);
   public final BooleanSetting ignoreThornsSetting = new BooleanSetting("Игнорировать шипы", false);
   public final fun.shpak.setting.ColorSetting highlightColorSetting = new fun.shpak.setting.ColorSetting("Цвет подсветки", -1605107968);

   public AucHelperModule() {
      super("AucHelper", "Подсвечивает самые дешёвые лоты на аукционе", Category.MISC);
      this.addSettings(this.maxPriceSlider, this.ignoreThornsSetting, this.highlightColorSetting);
   }

   public long getUnitPrice(ItemStack itemStack) {
      if (!this.ignoreThornsSetting.get() || !isArmorItem(itemStack) || hasEnchantment(itemStack, Enchantments.MENDING) && !hasEnchantment(itemStack, Enchantments.THORNS)) {
         long value = AuctionLoreParser.getItemPrice(itemStack);
         if (value <= 0L) {
            return -1L;
         }

         int count = Math.max(1, itemStack.getCount());
         return value / count;
      } else {
         return -1L;
      }
   }

   public static boolean hasEnchantment(ItemStack itemStack, RegistryKey<Enchantment> registryKey) {
      ItemEnchantmentsComponent itemEnchantmentsComponent = (ItemEnchantmentsComponent)itemStack.get(DataComponentTypes.ENCHANTMENTS);
      if (itemEnchantmentsComponent != null && !itemEnchantmentsComponent.isEmpty()) {
         for (RegistryEntry registryEntry : itemEnchantmentsComponent.getEnchantments()) {
            if (registryEntry.matchesKey(registryKey)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isArmorItem(ItemStack itemStack) {
      String item = itemStack.getItem().getTranslationKey();
      return item.contains("helmet") || item.contains("chestplate") || item.contains("leggings") || item.contains("boots");
   }

   public void renderPriceHighlights(HandledScreen<?> handledScreen, DrawContext drawContext) {
      if (this.isEnabled() && handledScreen != null && IMinecraft.mc.player != null) {
         int value = Math.max(1, Math.min(9, (int)this.maxPriceSlider.getValue()));
         ArrayList<AucPrice> entries = new ArrayList<>();

         for (Slot slot : handledScreen.getScreenHandler().slots) {
            if (slot.inventory != IMinecraft.mc.player.getInventory()) {
               ItemStack stack = slot.getStack();
               if (!stack.isEmpty()) {
                  long price = this.getUnitPrice(stack);
                  if (price > 0L) {
                     entries.add(new AucHelperModule.AucPrice(slot, price));
                  }
               }
            }
         }

         if (!entries.isEmpty()) {
            entries.sort(Comparator.comparingLong(aucPrice -> aucPrice.price));
            int x = ((HandledScreenAccessor)handledScreen).shpak$getX();
            int y = ((HandledScreenAccessor)handledScreen).shpak$getY();
            int colorValue = this.highlightColorSetting.getColorValue();
            int size = Math.min(value, entries.size());

            for (int index = 0; index < size; index++) {
               Slot computedSlot = ((AucHelperModule.AucPrice)entries.get(index)).slot;
               drawContext.fill(x + computedSlot.x, y + computedSlot.y, x + computedSlot.x + 16, y + computedSlot.y + 16, colorValue);
            }
         }
      }
   }

   public record AucPrice(Slot slot, long price) {
   }
}
