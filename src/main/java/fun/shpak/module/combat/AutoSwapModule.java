package fun.shpak.module.combat;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.event.EventMovementInput;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.system.TextFormatParser;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.AutoSwapQueueController;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.InventoryGridHelper;
import fun.shpak.setting.KeybindSetting;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class AutoSwapModule extends Module {
   public static final AutoSwapModule INSTANCE = new AutoSwapModule();
   public final fun.shpak.setting.SingleModeSetting swapItemMode = new fun.shpak.setting.SingleModeSetting("Первый предмет", "Руна", "Руна", "Тотем", "Шар", "Гепл", "Щит");
   public final fun.shpak.setting.SingleModeSetting returnItemMode = new fun.shpak.setting.SingleModeSetting("Второй предмет", "Тотем", "Руна", "Тотем", "Шар", "Гепл", "Щит");
   public final fun.shpak.setting.KeybindSetting swapKeybind = new fun.shpak.setting.KeybindSetting("Кнопка свапа", -98);
   public final fun.shpak.setting.KeybindSetting returnKeybind = new fun.shpak.setting.KeybindSetting("Кнопка вихря", -1);
   public final BooleanSetting checkInventorySetting = new BooleanSetting("Только зачарованные", false);
   public int swapSlot;
   public final InventoryGridHelper inventoryGridHelper = new InventoryGridHelper();
   public int swapDelay;
   public int swapCooldown = -1;
   public boolean swapped = false;
   public boolean swapPending = false;

   public AutoSwapModule() {
      super("AutoSwap", "Быстрая смена предметов в офф-хенде", Category.COMBAT);
      this.addSettings(this.swapItemMode, this.returnItemMode, this.swapKeybind, this.returnKeybind, this.checkInventorySetting);
   }

   public int findItemSlot(Item item) {
      if (item == Items.AIR) {
         return -1;
      }

      for (int itemSlot = 9; itemSlot < 45; itemSlot++) {
         ItemStack slot = IMinecraft.mc.player.playerScreenHandler.getSlot(itemSlot).getStack();
         if (slot.getItem() == item && !isWhirlwindItem(slot) && !AutoTotemModule.INSTANCE.isPreservedTotem(slot) && this.isValidSwapItem(slot)) {
            return itemSlot;
         }
      }

      return -1;
   }

   public Item itemForMode(String text) {
      return switch (text) {
         case "Руна" -> Items.FIREWORK_STAR;
         case "Тотем" -> Items.TOTEM_OF_UNDYING;
         case "Шар" -> Items.PLAYER_HEAD;
         case "Гепл" -> Items.GOLDEN_APPLE;
         case "Щит" -> Items.SHIELD;
         default -> Items.AIR;
      };
   }

   @EventHandler
   public void onMovementInput(EventMovementInput event) {
      if (this.swapSlot > 0) {
         if (IMinecraft.mc.player == null) {
            return;
         }

         IMinecraft.mc.player.setSprinting(false);
         event.setForward(0.0F);
         event.setStrafe(0.0F);
         event.setJump(false);
         event.setSneak(false);
      }
   }

   public static String normalizeItemName(String text) {
      String name = Normalizer.normalize(Formatting.strip(text), Form.NFKC);
      StringBuilder stringBuilder = new StringBuilder(name.length());
      name.codePoints().forEach(index -> {
         int computedIndex = switch (index) {
            case 51 -> 1079;
            case 65, 97, 7424 -> 1072;
            case 66, 665 -> 1074;
            case 67, 99, 7428 -> 1089;
            case 69, 101, 7431 -> 1077;
            case 72, 668 -> 1085;
            case 75, 107, 7435 -> 1082;
            case 77, 7437 -> 1084;
            case 79, 111, 7439 -> 1086;
            case 80, 112, 7448 -> 1088;
            case 84, 7451 -> 1090;
            case 85, 117, 7438 -> 1080;
            case 88, 120 -> 1093;
            case 89, 121, 655 -> 1091;
            case 98 -> 1100;
            default -> Character.toLowerCase(index);
         };
         if (Character.isLetter(computedIndex)) {
            stringBuilder.appendCodePoint(computedIndex);
         }
      });
      return stringBuilder.toString();
   }

   public boolean isValidSwapItem(ItemStack itemStack) {
      if (!this.checkInventorySetting.get()) {
         return true;
      } else {
         return itemStack.getItem() != Items.TOTEM_OF_UNDYING ? true : EnchantmentHelper.hasEnchantments(itemStack);
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.swapDelay > 0) {
            this.swapDelay--;
         }

         if (this.swapSlot > 0) {
            IMinecraft.mc.player.setSprinting(false);
            this.swapSlot--;
            if (this.swapSlot == 1) {
               this.showSwapNotification();
            }

            if (this.swapSlot == 0) {
               this.inventoryGridHelper.clearGrid();
            }
         } else {
            if (this.swapPending && this.swapCooldown == -1) {
               this.swapPending = false;
               this.swapped = false;
               if (!isWhirlwindItem(IMinecraft.mc.player.getOffHandStack())) {
                  int computedSwapCooldown = this.findWhirlwindItemSlot();
                  if (computedSwapCooldown == -1) {
                     AlertTimer.sendAlert("Талисман вихря не найден!");
                     return;
                  }

                  this.swapCooldown = computedSwapCooldown;
                  this.inventoryGridHelper.updateSlots();
                  this.swapSlot = 2;
                  this.swapDelay = 2;
                  return;
               }

               this.swapped = true;
            }

            if (this.swapped && this.swapCooldown == -1) {
               this.swapped = false;
               ItemStack offHandStack = IMinecraft.mc.player.getOffHandStack();
               Item item = isWhirlwindItem(offHandStack) ? Items.AIR : offHandStack.getItem();
               Item value = this.itemForMode(this.swapItemMode.getCurrentMode());
               Item computedValue = this.itemForMode(this.returnItemMode.getCurrentMode());
               int itemSlot = this.findItemSlot(value);
               int computedItemSlot = this.findItemSlot(computedValue);
               if (itemSlot == -1 && computedItemSlot == -1) {
                  AlertTimer.sendAlert("Предмет для свапа не найден!");
                  return;
               }

               int firstSwapCooldown;
               if (item == value && computedItemSlot != -1) {
                  firstSwapCooldown = computedItemSlot;
               } else if (itemSlot != -1) {
                  firstSwapCooldown = itemSlot;
               } else {
                  firstSwapCooldown = computedItemSlot;
               }

               if (firstSwapCooldown == -1) {
                  AlertTimer.sendAlert("Предмет для свапа не найден!");
                  return;
               }

               this.swapCooldown = firstSwapCooldown;
               this.inventoryGridHelper.updateSlots();
               this.swapSlot = 2;
               this.swapDelay = 2;
            }
         }
      }
   }

   public static boolean isWhirlwindItem(ItemStack itemStack) {
      return itemStack != null && !itemStack.isEmpty() ? normalizeItemName(itemStack.getName().getString()).contains("вихр") : false;
   }

   public static String getFormattedItemName(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         StringBuilder builder = new StringBuilder();
         int[] intValues = new int[]{Integer.MIN_VALUE};
         itemStack.getName().asOrderedText().accept((index, style, inputIndex) -> {
            int color = style.getColor() == null ? 16777215 : style.getColor().getRgb();
            if (intValues[0] != color) {
               builder.append(TextFormatParser.rgbTag(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF));
               intValues[0] = color;
            }

            builder.appendCodePoint(inputIndex);
            return true;
         });
         return builder.isEmpty() ? itemStack.getName().getString() : builder.toString();
      } else {
         return "";
      }
   }

   public void showSwapNotification() {
      if (this.swapCooldown != -1) {
         ItemStack slot = IMinecraft.mc.player.playerScreenHandler.getSlot(this.swapCooldown).getStack();
         String text = getFormattedItemName(slot);
         if (text.isEmpty()) {
            text = slot != null && !slot.isEmpty() ? slot.getName().getString() : "Предмет";
         }

         AutoSwapQueueController.INSTANCE.tick(this.swapCooldown, 40);
         String computedText = TextFormatParser.resetColorTag();
         AlertTimer.sendAlert(text + " " + computedText + "успешно свапнут!");
         this.swapCooldown = -1;
      }
   }

   public int findWhirlwindItemSlot() {
      for (int index = 9; index < 45; index++) {
         if (isWhirlwindItem(IMinecraft.mc.player.playerScreenHandler.getSlot(index).getStack())) {
            return index;
         }
      }

      return -1;
   }

   public boolean isAutoTotemSwapping() {
      return AutoTotemModule.INSTANCE.isEnabled() && AutoTotemModule.INSTANCE.swapActive;
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.currentScreen == null) {
         if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
            int index = event.getKeyCode() == this.swapKeybind.getKeyCode() ? 1 : 0;
            int computedIndex = this.returnKeybind.getKeyCode() != -1 && event.getKeyCode() == this.returnKeybind.getKeyCode() ? 1 : 0;
            if (index != 0 || computedIndex != 0) {
               if (this.isAutoTotemSwapping()) {
                  event.cancel();
                  ChatUtil.sendMessage(Text.literal("Свап запрещен").formatted(Formatting.RED));
               } else {
                  if (this.swapDelay == 0) {
                     if (computedIndex != 0) {
                        this.swapPending = true;
                     } else {
                        this.swapped = true;
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onDisable() {
      this.swapSlot = 0;
      this.swapDelay = 0;
      this.swapped = false;
      this.swapPending = false;
      this.swapCooldown = -1;
      this.inventoryGridHelper.clearGrid();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.swapped = false;
      this.swapPending = false;
      this.swapCooldown = -1;
      this.swapSlot = 0;
      this.swapDelay = 0;
      super.onEnable();
   }
}
