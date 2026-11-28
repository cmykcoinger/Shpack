package fun.shpak.module.misc;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.player.AuctionLoreParser;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.setting.KeybindSetting;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;

public class AutoSellModule extends Module {
   public static final AutoSellModule INSTANCE = new AutoSellModule();
   public final fun.shpak.setting.KeybindSetting sellAllKeybind = new fun.shpak.setting.KeybindSetting("Кнопка продажи всего", -1);
   public final fun.shpak.setting.KeybindSetting sellSingleKeybind = new fun.shpak.setting.KeybindSetting("Кнопка продажи 1 предмета", -1);
   public final SliderSetting discountSetting = new SliderSetting("Скидка %", 15.0F, 1.0F, 50.0F, 1.0F);
   public final SliderSetting stepDelaySetting = new SliderSetting("Задержка шагов (тики)", 6.0F, 2.0F, 20.0F, 1.0F);

   public static final Map<String, String> itemPriceMap = new HashMap<>();
   public AutoSellModule.State sellState = AutoSellModule.State.IDLE;
   public int stepDelayTicks;
   public int sellSlotIndex;
   public boolean sellingInProgress;
   public int currentSellSlot = -1;
   public Item sellingItem;
   public String sellingItemName;
   public int elementId;
   public long sellStepTimer;
   public final Set<String> soldItems = new HashSet<>();

   public AutoSellModule() {
      super("AutoSell", "Автопродажа инвентаря на аукционе", Category.MISC);
      this.addSettings(this.sellAllKeybind, this.sellSingleKeybind, this.discountSetting, this.stepDelaySetting);
   }

   static {
      itemPriceMap.put("netherite_sword", "меч крушителя");
      itemPriceMap.put("netherite_helmet", "шлем крушителя");
      itemPriceMap.put("netherite_chestplate", "нагрудник крушителя");
      itemPriceMap.put("netherite_leggings", "поножи крушителя");
      itemPriceMap.put("netherite_boots", "ботинки крушителя");
      itemPriceMap.put("phantom_membrane", "божья аура");
      itemPriceMap.put("ender_eye", "дезориентация");
      itemPriceMap.put("netherite_scrap", "трапка");
      itemPriceMap.put("fire_charge", "огненный смерч");
      itemPriceMap.put("kelp", "пласт");
      itemPriceMap.put("dried_kelp", "пласт");
      itemPriceMap.put("snowball", "снежок заморозка");
      itemPriceMap.put("sugar", "явная пыль");
      itemPriceMap.put("golden_apple", "золотое яблоко");
   }

   public boolean isEmpty(ItemStack itemStack) {
      String item = formatItemPrice(itemStack.getItem());
      return item.endsWith("shulker_box") ? true : itemStack.isOf(Items.TOTEM_OF_UNDYING) || itemStack.isOf(Items.ELYTRA);
   }

   public void sellAllItems() {
      PlayerInventory inventory = IMinecraft.mc.player.getInventory();
      int computedCurrentSellSlot = -1;

      for (int index = 0; index < 36; index++) {
         ItemStack stack = inventory.getStack(index);
         if (!stack.isEmpty() && !this.isEmpty(stack) && !this.soldItems.contains(this.getSearchName(stack))) {
            computedCurrentSellSlot = index;
            break;
         }
      }

      if (computedCurrentSellSlot < 0) {
         this.resetState();
         ChatUtil.sendMessage("AutoSell: готово, продаваемых предметов больше нет.");
      } else {
         this.startSellingSlot(computedCurrentSellSlot);
      }
   }

   public String getSearchName(ItemStack itemStack) {
      String item = formatItemPrice(itemStack.getItem());
      String name = itemPriceMap.get(item);
      String desc = name != null ? name : itemStack.getName().getString();
      String text = cleanPriceString(desc);
      if (text.isEmpty()) {
         text = cleanPriceString(itemStack.getItem().getName().getString());
      }

      return text;
   }

   public void tickSell() {
      if (this.isAuctionGuiOpen()) {
         this.closeScreen();
         this.stepDelayTicks = this.getStepDelay();
      } else {
         ItemStack mainHandStack = IMinecraft.mc.player.getMainHandStack();
         if (!mainHandStack.isEmpty() && mainHandStack.getItem() == this.sellingItem) {
            IMinecraft.mc.player.networkHandler.sendChatCommand("ah sell " + this.sellStepTimer);
            this.sellState = AutoSellModule.State.COOLDOWN;
            this.stepDelayTicks = this.getStepDelay() * 3;
         } else {
            this.soldItems.add(this.sellingItemName);
            this.sellState = AutoSellModule.State.COOLDOWN;
            this.stepDelayTicks = this.getStepDelay();
         }
      }
   }

   public boolean hasAuctionPrice() {
      return !(IMinecraft.mc.currentScreen instanceof HandledScreen) ? false : this.findLowestUnitPrice() > 0.0;
   }

   public void tickWaitGui() {
      this.sellSlotIndex = this.sellSlotIndex + this.getStepDelay();
      if (this.hasAuctionPrice()) {
         this.sellState = AutoSellModule.State.READ;
         this.stepDelayTicks = 0;
      } else if (this.sellSlotIndex >= 100) {
         this.soldItems.add(this.sellingItemName);
         this.closeScreen();
         this.sellState = AutoSellModule.State.COOLDOWN;
         this.stepDelayTicks = this.getStepDelay();
      } else {
         this.stepDelayTicks = this.getStepDelay();
      }
   }

   public boolean isAuctionGuiOpen() {
      return IMinecraft.mc.currentScreen instanceof HandledScreen && !(IMinecraft.mc.currentScreen instanceof InventoryScreen);
   }

   public void closeScreen() {
      if (IMinecraft.mc.currentScreen != null) {
         if (IMinecraft.mc.player != null) {
            IMinecraft.mc.player.closeHandledScreen();
         }

         IMinecraft.mc.setScreen(null);
      }
   }

   public double findLowestUnitPrice() {
      if (!(IMinecraft.mc.currentScreen instanceof HandledScreen handledScreen)) {
         return -1.0;
      } else {
         double value = -1.0;

         for (Slot slot : handledScreen.getScreenHandler().slots) {
            if (slot.inventory != IMinecraft.mc.player.getInventory()) {
               ItemStack stack = slot.getStack();
               if (!stack.isEmpty() && stack.isOf(this.sellingItem)) {
                  long computedValue = AuctionLoreParser.getItemPrice(stack);
                  if (computedValue > 0L) {
                     int computedCount = Math.max(1, stack.getCount());
                     double amount = (double)computedValue / computedCount;
                     if (value < 0.0 || amount < value) {
                        value = amount;
                     }
                  }
               }
            }
         }

         return value;
      }
   }

   public void tickRead() {
      double value = this.findLowestUnitPrice();
      this.closeScreen();
      if (value <= 0.0) {
         this.soldItems.add(this.sellingItemName);
         this.sellState = AutoSellModule.State.COOLDOWN;
         this.stepDelayTicks = this.getStepDelay();
      } else {
         long computedSellStepTimer = Math.round(value * (1.0 - this.discountSetting.getValue() / 100.0) * this.elementId);
         if (computedSellStepTimer < 1L) {
            computedSellStepTimer = 1L;
         }

         this.sellStepTimer = computedSellStepTimer;
         this.sellState = AutoSellModule.State.MOVE;
         this.stepDelayTicks = this.getStepDelay();
      }
   }

   public void tickMove() {
      if (this.isAuctionGuiOpen()) {
         this.closeScreen();
         this.stepDelayTicks = this.getStepDelay();
      } else {
         PlayerInventory inventory = IMinecraft.mc.player.getInventory();
         int computedCurrentSellSlot = inventory.selectedSlot;
         ItemStack stack = inventory.getStack(this.currentSellSlot);
         if (!stack.isEmpty() && stack.getItem() == this.sellingItem) {
            if (this.currentSellSlot != computedCurrentSellSlot) {
               int index = this.currentSellSlot < 9 ? this.currentSellSlot + 36 : this.currentSellSlot;
               IMinecraft.mc
                  .interactionManager
                  .clickSlot(IMinecraft.mc.player.playerScreenHandler.syncId, index, computedCurrentSellSlot, SlotActionType.SWAP, IMinecraft.mc.player);
               this.currentSellSlot = computedCurrentSellSlot;
            }

            this.sellState = AutoSellModule.State.SELL;
            this.stepDelayTicks = this.getStepDelay();
         } else {
            this.sellState = AutoSellModule.State.COOLDOWN;
            this.stepDelayTicks = this.getStepDelay();
         }
      }
   }

   public void tickCooldown() {
      if (this.sellingInProgress) {
         this.resetState();
      } else {
         this.sellAllItems();
      }
   }

   public void startSellingSlot(int count) {
      ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(count);
      this.currentSellSlot = count;
      this.sellingItem = itemStack.getItem();
      this.sellingItemName = this.getSearchName(itemStack);
      this.elementId = itemStack.getCount();
      this.sellStepTimer = 0L;
      IMinecraft.mc.player.networkHandler.sendChatCommand("ah search " + this.sellingItemName);
      this.sellSlotIndex = 0;
      this.sellState = AutoSellModule.State.WAIT_GUI;
      this.stepDelayTicks = this.getStepDelay();
   }

   public static String formatItemPrice(Item item) {
      Identifier identifier = Registries.ITEM.getId(item);
      return identifier == null ? "" : identifier.getPath();
   }

   public static String cleanPriceString(String text) {
      StringBuilder stringBuilder = new StringBuilder();
      byte byteValue = 0;

      for (int characterIndex = 0; characterIndex < text.length(); characterIndex++) {
         char character = text.charAt(characterIndex);
         if (Character.isLetter(character)) {
            stringBuilder.append(character);
            byteValue = 0;
         } else if (character == '-') {
            if (stringBuilder.length() > 0 && Character.isLetter(stringBuilder.charAt(stringBuilder.length() - 1))) {
               stringBuilder.append('-');
               byteValue = 0;
            }
         } else if (Character.isWhitespace(character) && stringBuilder.length() > 0 && byteValue == 0) {
            stringBuilder.append(' ');
            byteValue = 1;
         }
      }

      int length = stringBuilder.length();

      while (length > 0 && (stringBuilder.charAt(length - 1) == ' ' || stringBuilder.charAt(length - 1) == '-')) {
         length--;
      }

      stringBuilder.setLength(length);
      return stringBuilder.toString().trim();
   }

   public void resetState() {
      this.sellState = AutoSellModule.State.IDLE;
      this.stepDelayTicks = 0;
      this.currentSellSlot = -1;
      this.sellingInProgress = false;
   }

   public int getStepDelay() {
      return Math.max(2, (int)this.stepDelaySetting.getValue());
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.currentScreen == null) {
         int keyCode = event.getKeyCode();
         if (this.sellAllKeybind.getKeyCode() != -1 && keyCode == this.sellAllKeybind.getKeyCode()) {
            if (this.sellState == AutoSellModule.State.IDLE) {
               this.soldItems.clear();
               this.sellAllItems();
            } else {
               this.resetState();
               ChatUtil.sendMessage("AutoSell: остановлено вручную.");
            }
         } else {
            if (this.sellSingleKeybind.getKeyCode() != -1 && keyCode == this.sellSingleKeybind.getKeyCode()) {
               if (this.sellState == AutoSellModule.State.IDLE) {
                  this.soldItems.clear();
                  this.sellingInProgress = true;
                  this.sellCurrentItem();
               } else {
                  this.resetState();
               }
            }
         }
      }
   }

   public void sellCurrentItem() {
      PlayerInventory inventory = IMinecraft.mc.player.getInventory();
      int computedCurrentSellSlot = inventory.selectedSlot;
      ItemStack stack = inventory.getStack(computedCurrentSellSlot);
      if (!stack.isEmpty() && !this.isEmpty(stack)) {
         this.startSellingSlot(computedCurrentSellSlot);
      } else {
         this.resetState();
         ChatUtil.sendMessage("AutoSell: в руке нечего продавать.");
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (this.sellState != AutoSellModule.State.IDLE) {
            if (this.stepDelayTicks > 0) {
               this.stepDelayTicks--;
            } else {
               switch (this.sellState) {
                  case WAIT_GUI:
                     this.tickWaitGui();
                     break;
                  case READ:
                     this.tickRead();
                     break;
                  case MOVE:
                     this.tickMove();
                     break;
                  case SELL:
                     this.tickSell();
                     break;
                  case COOLDOWN:
                     this.tickCooldown();
               }
            }
         }
      } else {
         if (this.sellState != AutoSellModule.State.IDLE) {
            this.resetState();
         }
      }
   }

   @Override
   public void onDisable() {
      this.resetState();
      super.onDisable();
   }

   public enum State {
      IDLE,
      WAIT_GUI,
      READ,
      MOVE,
      SELL,
      COOLDOWN;
   }
}
