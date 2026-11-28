package fun.shpak.module.misc;
import fun.shpak.util.player.InventoryClickUtil;
import fun.shpak.util.player.SpecialItemRegistry;
import fun.shpak.module.misc.ServerHelperModule;
import fun.shpak.util.player.ItemActionFeedback;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.component.type.BundleContentsComponent;

import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventKey;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.util.system.TextFormatParser;
import fun.shpak.module.misc.ServerHelperModule.ServerItem;
import fun.shpak.util.render.RgbTextMarkup;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ItemActionTask;
import fun.shpak.util.player.ItemCooldownTracker;
import fun.shpak.util.player.ItemUsageManager;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.setting.KeybindSetting;
import fun.shpak.util.system.PhrasesManager;
import fun.shpak.util.system.WaypointData;
import fun.shpak.util.system.WaypointStorageManager;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Formatting;

public class ServerHelperModule extends Module {
   public static final ServerHelperModule INSTANCE = new ServerHelperModule();

   public final fun.shpak.setting.KeybindSetting disorientationKeybind = new fun.shpak.setting.KeybindSetting("Дезориентация", -1);
   public final fun.shpak.setting.KeybindSetting trapKeybind = new fun.shpak.setting.KeybindSetting("Трапка", -1);
   public final fun.shpak.setting.KeybindSetting platformKeybind = new fun.shpak.setting.KeybindSetting("Пласт", -1);
   public final fun.shpak.setting.KeybindSetting revealingDustKeybind = new fun.shpak.setting.KeybindSetting("Явная пыль", -1);
   public final fun.shpak.setting.KeybindSetting freezeSnowballKeybind = new fun.shpak.setting.KeybindSetting("Снег заморозки", -1);
   public final fun.shpak.setting.KeybindSetting divineAuraKeybind = new fun.shpak.setting.KeybindSetting("Божья аура", -1);
   public final fun.shpak.setting.KeybindSetting fireTornadoKeybind = new fun.shpak.setting.KeybindSetting("Огненный смерч", -1);
   public final fun.shpak.setting.KeybindSetting crossbowKeybind = new fun.shpak.setting.KeybindSetting("Арбалет", -1);
   public final fun.shpak.setting.KeybindSetting firecrackerKeybind = new fun.shpak.setting.KeybindSetting("Хлопушка", -1);
   public final fun.shpak.setting.KeybindSetting holyWaterKeybind = new fun.shpak.setting.KeybindSetting("Святая вода", -1);
   public final fun.shpak.setting.KeybindSetting furiousPotionKeybind = new fun.shpak.setting.KeybindSetting("Зелье гнева", -1);
   public final fun.shpak.setting.KeybindSetting paladinPotionKeybind = new fun.shpak.setting.KeybindSetting("Зелье Палладина", -1);
   public final fun.shpak.setting.KeybindSetting assassinPotionKeybind = new fun.shpak.setting.KeybindSetting("Зелье Ассасина", -1);
   public final fun.shpak.setting.KeybindSetting radiationPotionKeybind = new fun.shpak.setting.KeybindSetting("Зелье радиации", -1);
   public final fun.shpak.setting.KeybindSetting sleepPotionKeybind = new fun.shpak.setting.KeybindSetting("Снотворное", -1);
   public final fun.shpak.setting.KeybindSetting jumpPotionKeybind = new fun.shpak.setting.KeybindSetting("Зелье прыгучести", -1);
   public final BooleanSetting throwUnderSelfSetting = new BooleanSetting("Кидать под себя", false);
   public final BooleanSetting throwFromBundleSetting = new BooleanSetting("Кидать из мешка", true);
   public final BooleanSetting notificationsSetting = new BooleanSetting("Уведомления", true);
   public final BooleanSetting autoWaypointSetting = new BooleanSetting("Авто-метка на ивент", false);
   public volatile int waypointDelayTicks = -1;
   public volatile int serverTicks;
   public volatile String lastServerMessage;
   public WaypointData currentWaypoint;
   public long waypointTimer;
   public long lastActionBarCooldownTime;

   public ServerHelperModule() {
      super("ServerHelper", "Помощник для серверов", Category.MISC);
      this.addSettings(
         this.disorientationKeybind,
         this.trapKeybind,
         this.platformKeybind,
         this.revealingDustKeybind,
         this.freezeSnowballKeybind,
         this.divineAuraKeybind,
         this.fireTornadoKeybind,
         this.crossbowKeybind,
         this.firecrackerKeybind,
         this.holyWaterKeybind,
         this.furiousPotionKeybind,
         this.paladinPotionKeybind,
         this.assassinPotionKeybind,
         this.radiationPotionKeybind,
         this.sleepPotionKeybind,
         this.jumpPotionKeybind,
         this.throwUnderSelfSetting,
         this.throwFromBundleSetting,
         this.notificationsSetting,
         this.autoWaypointSetting
      );
   }

   public List<ServerItem> getServerItems() {
      return this.createServerItems();
   }

   public static boolean isChargedCrossbow(ItemStack itemStack) {
      if (!itemStack.isOf(Items.CROSSBOW)) {
         return false;
      }

      ChargedProjectilesComponent chargedProjectilesComponent = (ChargedProjectilesComponent)itemStack.get(DataComponentTypes.CHARGED_PROJECTILES);
      return chargedProjectilesComponent != null && !chargedProjectilesComponent.isEmpty();
   }

   public static boolean hasPotionEffect(ItemStack itemStack, RegistryEntry<StatusEffect> registryEntry) {
      if (!itemStack.isOf(Items.SPLASH_POTION)) {
         return false;
      }

      PotionContentsComponent potionContentsComponent = (PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS);
      if (potionContentsComponent == null) {
         return false;
      }

      for (StatusEffectInstance statusEffectInstance : potionContentsComponent.getEffects()) {
         if (statusEffectInstance.getEffectType().equals(registryEntry)) {
            return true;
         }
      }

      return false;
   }

   @EventHandler
   public void handleActionBarPacket(EventPacket event) {
      if (IMinecraft.mc.player != null && event.getDirection() == EventPacket.Direction.RECEIVE) {
         if (event.getPacket() instanceof OverlayMessageS2CPacket overlayMessageS2CPacket && overlayMessageS2CPacket.text().getString().contains("будет доступн")) {
            Matcher string = PhrasesManager.ACTION_BAR_PATTERN.matcher(Formatting.strip(overlayMessageS2CPacket.text().getString()));
            if (string.matches() && System.currentTimeMillis() - this.lastActionBarCooldownTime >= 2000L) {
               this.lastActionBarCooldownTime = System.currentTimeMillis();
               IMinecraft.mc
                  .execute(
                     () -> {
                        render(
                           fun.shpak.util.render.RgbTextMarkup.colorTag(TextRenderHelper.getRainbowColor())
                              + "Кулдаун"
                              + fun.shpak.util.render.RgbTextMarkup.resetTag()
                              + " "
                              + string.group(1)
                              + string.group(2)
                              + string.group(3),
                           null
                        );
                        ItemCooldownTracker.notifyCooldown("Исцел/Святая вода", Items.SPLASH_POTION, Float.parseFloat(string.group(2).replace(',', '.')));
                     }
                  );
            }
         }
      }
   }

   public List<ServerItem> createServerItems() {
      return List.of(
         ServerItem.item("Дезориентация", Items.ENDER_EYE, this.disorientationKeybind, "дезориентации"),
         ServerItem.item("Трапка", Items.NETHERITE_SCRAP, this.trapKeybind, "трапки"),
         ServerItem.item("Пласт", Items.DRIED_KELP, this.platformKeybind, "пласта"),
         ServerItem.named("Явная пыль", Items.SUGAR, this.revealingDustKeybind, "явная пыль", "пыли"),
         ServerItem.item("Снег заморозки", Items.SNOWBALL, this.freezeSnowballKeybind, "снега"),
         ServerItem.item("Божья аура", Items.PHANTOM_MEMBRANE, this.divineAuraKeybind, "ауры"),
         ServerItem.item("Огненный смерч", Items.FIRE_CHARGE, this.fireTornadoKeybind, "смерча"),
         ServerItem.custom("Арбалет", Items.CROSSBOW, this.crossbowKeybind, "арбалета", ServerHelperModule::isChargedCrossbow),
         ServerItem.potion("Хлопушка", this.firecrackerKeybind, "хлопушк", "хлопушки", true, -38476),
         ServerItem.potion("Святая вода", this.holyWaterKeybind, "свят", "святой воды", true, -1),
         ServerItem.potion("Зелье гнева", this.furiousPotionKeybind, "гнев", "гнева", true, -7667712),
         ServerItem.potion("Зелье Палладина", this.paladinPotionKeybind, "паллад", "палладина", true, -16728065),
         ServerItem.potion("Зелье Ассасина", this.assassinPotionKeybind, "ассасин", "ассасина", true, -12566464),
         ServerItem.potion("Зелье радиации", this.radiationPotionKeybind, "радиац", "радиации", false, -8388864),
         ServerItem.potion("Снотворное", this.sleepPotionKeybind, "снотворн", "снотворного", false, -14796033),
         ServerItem.potionEffect("Зелье прыгучести", this.jumpPotionKeybind, StatusEffects.JUMP_BOOST, "прыгучести", -14483678)
      );
   }

   public static void render(String original, String text) {
      if (INSTANCE != null && INSTANCE.notificationsSetting.get()) {
         AlertTimer.showAlert(original, null);
         if (text != null) {
            AlertTimer.playSound(text);
         }
      }
   }

   public boolean parseEventCoordinates(String text) {
      Matcher matcher = Pattern.compile("(-?\\d+)[\\s,;/]+(-?\\d+)[\\s,;/]+(-?\\d+)").matcher(text);
      Matcher computedMatcher = Pattern.compile("[xXхХ]\\s*[:=]?\\s*(-?\\d+).*?[zZ]\\s*[:=]?\\s*(-?\\d+)").matcher(text);
      int x;
      int y;
      int z;
      if (matcher.find()) {
         x = Integer.parseInt(matcher.group(1));
         y = Integer.parseInt(matcher.group(2));
         z = Integer.parseInt(matcher.group(3));
      } else {
         if (!computedMatcher.find()) {
            return false;
         }

         x = Integer.parseInt(computedMatcher.group(1));
         y = IMinecraft.mc.player.getBlockY();
         z = Integer.parseInt(computedMatcher.group(2));
      }

      WaypointStorageManager waypointStorageManager = Shpak.INSTANCE.waypointStorage;
      if (waypointStorageManager == null) {
         return false;
      }

      try {
         if (this.currentWaypoint != null) {
            waypointStorageManager.addWaypoint(this.currentWaypoint);
         }

         this.currentWaypoint = waypointStorageManager.getWaypoint(null, x, y, z);
         this.waypointTimer = System.currentTimeMillis();
      } catch (IllegalArgumentException | IllegalStateException exception) {
         return false;
      }

      render(
         fun.shpak.util.render.RgbTextMarkup.colorTag(TextRenderHelper.getRainbowColor())
            + "Ивент"
            + fun.shpak.util.render.RgbTextMarkup.resetTag()
            + " метка поставлена: "
            + x
            + ", "
            + y
            + ", "
            + z,
         "gui_boolean3_enable.wav"
      );
      return true;
   }

   public boolean shouldProcessItem(ServerItem serverItem) {
      return this.throwUnderSelfSetting.get() && serverItem.item == Items.SPLASH_POTION && serverItem.allowThrowDown;
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.player.networkHandler != null) {
         if (this.currentWaypoint != null && System.currentTimeMillis() - this.waypointTimer >= 600000L) {
            WaypointStorageManager waypointStorageManager = Shpak.INSTANCE.waypointStorage;

            try {
               if (waypointStorageManager != null) {
                  waypointStorageManager.addWaypoint(this.currentWaypoint);
               }
            } catch (IllegalArgumentException | IllegalStateException exception) {
            }

            this.currentWaypoint = null;
         }

         if (this.autoWaypointSetting.get()) {
            if (this.waypointDelayTicks > 0 && --this.waypointDelayTicks == 0) {
               this.waypointDelayTicks = -1;
               IMinecraft.mc.player.networkHandler.sendChatCommand("event delay");
               this.serverTicks = 100;
               this.lastServerMessage = null;
            } else if (this.serverTicks > 0) {
               String computedLastServerMessage = this.lastServerMessage;
               this.lastServerMessage = null;
               if (computedLastServerMessage != null && this.parseEventCoordinates(computedLastServerMessage)) {
                  this.serverTicks = 0;
               } else {
                  this.serverTicks--;
               }
            }
         }
      }
   }

   @EventHandler
   public void handleChatMessagePacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE && this.autoWaypointSetting.get()) {
         if (!(event.getPacket() instanceof GameJoinS2CPacket) && !(event.getPacket() instanceof PlayerRespawnS2CPacket)) {
            if (this.serverTicks > 0 && event.getPacket() instanceof GameMessageS2CPacket gameMessageS2CPacket && !gameMessageS2CPacket.overlay()) {
               this.lastServerMessage = Formatting.strip(gameMessageS2CPacket.content().getString());
            }
         } else {
            this.waypointDelayTicks = 40;
            this.serverTicks = 0;
         }
      }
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

   public static String formatItemName(Item item) {
      if (InterfaceModule.interfaceModule != null && InterfaceModule.interfaceModule.getCooldownOverlay() != null) {
         float cooldown = InterfaceModule.interfaceModule.getCooldownOverlay().getRemainingCooldownSeconds(item);
         if (cooldown >= 0.0F) {
            return ItemCooldownTracker.formatDurationDescription(cooldown);
         }
      }

      return "0.1 сек";
   }

   @EventHandler
   public void onKey(EventKey event) {
      if (IMinecraft.mc.currentScreen == null && !ItemUsageManager.isBusy()) {
         for (ServerItem serverItem : this.getServerItems()) {
            if (serverItem.bind.getKeyCode() == event.getKeyCode()) {
               ItemUsageManager.useItem(this.createItemAction(serverItem));
               return;
            }
         }
      }
   }

   public ItemActionTask createItemAction(ServerItem serverItem) {
      return ItemActionTask.of(serverItem.name, serverItem::matches, serverItem)
         .searchBundle(this.throwFromBundleSetting.get())
         .throwDown(this.shouldProcessItem(serverItem))
         .bypassMove(true)
         .cooldownMs(100L);
   }

   @Override
   public void onDisable() {
      ItemUsageManager.cancelCurrentTask();
      super.onDisable();
   }

public record ServerItem(
   String name,
   Item item,
   fun.shpak.setting.KeybindSetting bind,
   String query,
   String cooldownName,
   Predicate<ItemStack> customMatch,
   boolean allowThrowDown,
   int iconColor
) implements ItemActionFeedback {

   public boolean matches(ItemStack itemStack) {
      if (itemStack == null || itemStack.isEmpty()) {
         return false;
      } else if (this.customMatch != null) {
         return this.customMatch.test(itemStack);
      } else {
         return itemStack.getItem() != this.item ? false : this.query == null || itemStack.getName().getString().toLowerCase(Locale.ROOT).contains(this.query);
      }
   }

   public static ServerItem item(String inputName, Item inputItem, fun.shpak.setting.KeybindSetting inputBind, String inputCooldownName) {
      return new ServerItem(inputName, inputItem, inputBind, null, inputCooldownName, null, false, 0);
   }

   public static ServerItem named(String inputName, Item inputItem, fun.shpak.setting.KeybindSetting inputBind, String inputQuery, String inputCooldownName) {
      return new ServerItem(inputName, inputItem, inputBind, inputQuery, inputCooldownName, null, false, 0);
   }

   @Override
   public void missing() {
      this.reportMissing();
   }

   public static ServerItem custom(String inputName, Item inputItem, fun.shpak.setting.KeybindSetting inputBind, String inputCooldownName, Predicate<ItemStack> inputCustomMatch) {
      return new ServerItem(inputName, inputItem, inputBind, null, inputCooldownName, inputCustomMatch, false, 0);
   }

   @Override
   public void used(ItemStack itemStack) {
      this.reportSuccess(itemStack);
   }

   public ItemStack icon() {
      ItemStack result = new ItemStack(this.item);
      if (this.iconColor != 0) {
         result.set(
            DataComponentTypes.POTION_CONTENTS,
            new PotionContentsComponent(Optional.empty(), Optional.of(this.iconColor & 16777215), List.of(), Optional.empty())
         );
      }

      return result;
   }

   public void reportMissing() {
      String text = this.fallbackFormattedName();
      if (text.isEmpty()) {
         text = this.name;
      }

      String computedText = Formatting.RESET.toString();
      ServerHelperModule.render(Formatting.WHITE + "Предмет " + text + " " + computedText + Formatting.RED + "не найден!", "gui_boolean3_disable.wav");
   }

   public static ServerItem potion(String inputName, fun.shpak.setting.KeybindSetting inputBind, String inputQuery, String inputCooldownName, boolean inputAllowThrowDown, int inputIconColor) {
      return new ServerItem(inputName, Items.SPLASH_POTION, inputBind, inputQuery, inputCooldownName, null, inputAllowThrowDown, inputIconColor);
   }

   public static ServerItem potionEffect(String inputName, fun.shpak.setting.KeybindSetting inputBind, RegistryEntry<StatusEffect> registryEntry, String inputCooldownName, int inputIconColor) {
      return new ServerItem(inputName, Items.SPLASH_POTION, inputBind, null, inputCooldownName, itemStack -> ServerHelperModule.hasPotionEffect(itemStack, registryEntry), true, inputIconColor);
   }

   @Override
   public void cooling() {
      this.reportCooldown();
   }

   @Override
   public void noSpace() {
      String text = Formatting.RESET.toString();
      ServerHelperModule.render("Мешок: " + text + Formatting.RED + "нет свободного слота под предмет из мешка", "gui_boolean3_disable.wav");
   }

   public void reportCooldown() {
      String text = this.fallbackFormattedName();
      if (text.isEmpty()) {
         text = this.name;
      }

      String computedText = Formatting.RESET.toString();
      String firstText = ServerHelperModule.formatItemName(this.item);
      ServerHelperModule.render(Formatting.WHITE + "Предмет " + text + " " + computedText + Formatting.YELLOW + "в кулдауне еще " + firstText, null);
   }

   public void reportSuccess(ItemStack itemStack) {
      String text = "";
      if (itemStack != null && !itemStack.isEmpty()) {
         text = fun.shpak.util.player.SpecialItemRegistry.getFormattedDisplayName(itemStack);
         if (text.isEmpty()) {
            text = fun.shpak.util.player.SpecialItemRegistry.formatItemName(this.name, this.item);
         }

         if (text.isEmpty()) {
            text = ServerHelperModule.getFormattedItemName(itemStack);
         }
      } else {
         text = this.fallbackFormattedName();
      }

      if (text.isEmpty()) {
         text = this.name;
      }

      String computedText = Formatting.RESET.toString();
      ServerHelperModule.render(Formatting.WHITE + "Предмет " + text + " " + computedText + Formatting.GREEN + "успешно использован!", "gui_boolean3_enable.wav");
   }

   public String fallbackFormattedName() {
      String result = fun.shpak.util.player.SpecialItemRegistry.formatItemName(this.name, this.item);
      if (!result.isEmpty()) {
         return result;
      }

      if (IMinecraft.mc.player != null) {
         int slot = InventoryClickUtil.findSlot(this::matches);
         if (slot != -1) {
            ItemStack inventory = IMinecraft.mc.player.getInventory().getStack(slot);
            if (!inventory.isEmpty()) {
               String computedResult = fun.shpak.util.player.SpecialItemRegistry.getFormattedDisplayName(inventory);
               if (!computedResult.isEmpty()) {
                  return computedResult;
               }

               return ServerHelperModule.getFormattedItemName(inventory);
            }
         }

         int value2 = InventoryClickUtil.findMatchingBundleSlot(this::matches);
         if (value2 != -1) {
            ItemStack computedInventory = IMinecraft.mc.player.getInventory().getStack(value2);
            int value3 = InventoryClickUtil.bundleContainsMatchingItem(computedInventory, this::matches);
            if (value3 != -1) {
               BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)computedInventory.get(DataComponentTypes.BUNDLE_CONTENTS);
               if (bundleContentsComponent != null && value3 < bundleContentsComponent.size()) {
                  ItemStack itemStack = bundleContentsComponent.get(value3);
                  String firstResult = fun.shpak.util.player.SpecialItemRegistry.getFormattedDisplayName(itemStack);
                  if (!firstResult.isEmpty()) {
                     return firstResult;
                  }

                  return ServerHelperModule.getFormattedItemName(itemStack);
               }
            }
         }
      }

      if (this.iconColor != 0) {
         return TextFormatParser.formatColor(this.iconColor) + this.name;
      }

      String text = ServerHelperModule.getFormattedItemName(this.icon());
      return text.isEmpty() ? this.name : text;
   }
}

}
