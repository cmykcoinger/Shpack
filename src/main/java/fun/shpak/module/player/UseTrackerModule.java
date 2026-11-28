package fun.shpak.module.player;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.EntityESPModule;
import fun.shpak.util.system.TextFormatParser;
import fun.shpak.event.EventAttack;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.system.AlertTimer;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.ClientLogger;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.particle.EntityEffectParticleEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class UseTrackerModule extends Module {
   public static final UseTrackerModule INSTANCE = new UseTrackerModule();
   public final fun.shpak.setting.MultiToggleSetting trackMode = new fun.shpak.setting.MultiToggleSetting(
      "Отслеживать использования", new BooleanSetting("Тотема", true), new BooleanSetting("Зелья", true), new BooleanSetting("Предмета", true)
   );
   public long lastPotionNotificationMillis;
   public final Map<Integer, Long> intMap = new HashMap<>();

   public UseTrackerModule() {
      super("UseTracker", "Отслеживает выбранные использования и уведомляет о них", Category.PLAYER);
      this.addSettings(this.trackMode);
   }

   public static String formatItemTrackerName(ItemStack itemStack) {
      return hasDefaultName(itemStack) ? getDefaultTrackerLabel() + itemStack.getName().getString() : toRgbMarkup(itemStack.getName());
   }

   public static String formatTime() {
      return TextFormatParser.formatColor(ArmorStatusOverlay.getSecondaryTextColor(1.0F));
   }

   public ItemStack findPlayerTotem(PlayerEntity player) {
      if (player == null) {
         return null;
      }

      if (player.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
         return player.getMainHandStack();
      }

      if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
         return player.getOffHandStack();
      }

      try {
         for (int index = 0; index < player.getInventory().size(); index++) {
            ItemStack inventory = player.getInventory().getStack(index);
            if (inventory.isOf(Items.TOTEM_OF_UNDYING)) {
               return inventory;
            }
         }
      } catch (Throwable exception) {
         ClientLogger.logException("totemScan", "Инвентарь не просканирован на тотем", exception);
      }

      return null;
   }

   public int getParticleRgb(EntityEffectParticleEffect entityEffectParticleEffect) {
      return Math.round(entityEffectParticleEffect.getRed() * 255.0F) << 16 | Math.round(entityEffectParticleEffect.getGreen() * 255.0F) << 8 | Math.round(entityEffectParticleEffect.getBlue() * 255.0F);
   }

   public void notifyNearbyAffectedPlayers(UseTrackerModule.TrackerType trackerType, Vec3d minY) {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         Box boundingBox = new Box(minY, minY).expand(5.0);

         for (PlayerEntity player : IMinecraft.mc.world.getEntitiesByClass(PlayerEntity.class, boundingBox, LivingEntity::isAlive)) {
            double amount = 1.0 - this.getDistanceToBox(minY, player.getBoundingBox()) / 4.0;
            if (!(amount <= 0.0)) {
               int index = (int)(amount * 100.0);
               String value = player == IMinecraft.mc.player ? "Вы" : toRgbMarkup(EntityESPModule.getProtectedPlayerName(player));
               String text = player == IMinecraft.mc.player ? "получили" : "получил";
               String trackerSummary = trackerType.getTrackerSummary();
               String computedText = TextFormatParser.resetColorTag();
               AlertTimer.showAlert(value + " " + formatTime() + text + " " + trackerSummary + " " + computedText + index + "%!", null);
               AlertTimer.playSound("gui_boolean3_enable.wav");
               MutableText computedValue = player == IMinecraft.mc.player
                  ? Text.literal("Вы получили эффекты от ").setStyle(Style.EMPTY.withColor(-3618616))
                  : EntityESPModule.getProtectedPlayerName(player).copy().append(Text.literal(" получил эффекты от ").setStyle(Style.EMPTY.withColor(-3618616)));
               ChatUtil.sendMessage(
                  computedValue.append(trackerType.getFormattedTrackerText()).append(Text.literal(" (" + index + "%)").setStyle(Style.EMPTY.withColor(-3618616)))
               );
               if (player == IMinecraft.mc.player) {
                  for (Entry entry : trackerType.getEffects()) {
                     int firstValue = Math.max(0, MathHelper.floor(((int[])entry.getValue())[0] * amount + 0.5));
                     if (firstValue > 20) {
                        int computedIndex = firstValue / 20;
                        ChatUtil.sendMessage(
                           "- "
                              + ((StatusEffect)((RegistryEntry)entry.getKey()).value()).getName().getString()
                              + " "
                              + this.formatAmplifier(((int[])entry.getValue())[1])
                              + " ("
                              + computedIndex / 60
                              + ":"
                              + String.format(Locale.ROOT, "%02d", computedIndex % 60)
                              + ")"
                        );
                     }
                  }
               }
            }
         }
      }
   }

   public void notifyTotemUse(PlayerEntity player) {
      if (player != null && this.trackMode.get("Тотема")) {
         long currentTimeMillis = System.currentTimeMillis();
         Long id = this.intMap.get(player.getId());
         if (id == null || currentTimeMillis - id >= 100L) {
            this.intMap.put(player.getId(), currentTimeMillis);
            ItemStack value = this.findPlayerTotem(player);
            Text empty = value != null && !value.isEmpty() ? value.getName() : Items.TOTEM_OF_UNDYING.getName();
            String computedValue = player == IMinecraft.mc.player ? "Вы" : toRgbMarkup(EntityESPModule.getProtectedPlayerName(player));
            String text = player == IMinecraft.mc.player ? "потеряли" : "потерял";
            String computedEmpty = value != null && !value.isEmpty() ? formatItemTrackerName(value) : getDefaultTrackerLabel() + empty.getString();
            String computedText = TextFormatParser.resetColorTag();
            AlertTimer.showAlert(computedValue + " " + formatTime() + text + " " + computedEmpty + computedText + "!", null);
            AlertTimer.playSound("gui_boolean3_disable.wav");
            MutableText firstValue = player == IMinecraft.mc.player ? Text.literal("Вы") : EntityESPModule.getProtectedPlayerName(player).copy();
            String firstText = player == IMinecraft.mc.player ? " потеряли " : " потерял ";
            MutableText secondText = value != null && value.hasGlint()
               ? Text.literal("зачарован").styled(style -> style.withColor(5635925))
               : Text.literal("не зачарован").styled(inputStyle -> inputStyle.withColor(16733525));
            MutableText thirdText = firstValue.append(Text.literal(firstText).setStyle(Style.EMPTY.withColor(-3618616)))
               .append(empty.copy())
               .append(Text.literal(", ").setStyle(Style.EMPTY.withColor(-3618616)))
               .append(secondText);
            ChatUtil.sendMessage(thirdText);
         }
      }
   }

   public static String getDefaultTrackerLabel() {
      return TextFormatParser.formatColor(NumberFormatUtil.colorWithAlpha(1.0F));
   }

   public double getDistanceToBox(Vec3d vec3d, Box box) {
      double dx = vec3d.x - MathHelper.clamp(vec3d.x, box.minX, box.maxX);
      double dy = vec3d.y - MathHelper.clamp(vec3d.y, box.minY, box.maxY);
      double dz = vec3d.z - MathHelper.clamp(vec3d.z, box.minZ, box.maxZ);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE) {
         if (IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
            if (this.trackMode.get("Тотема") && event.getPacket() instanceof EntityStatusS2CPacket entityStatusS2CPacket && entityStatusS2CPacket.getStatus() == 35) {
               IMinecraft.mc.execute(() -> {
                  if (IMinecraft.mc.world != null) {
                     if (entityStatusS2CPacket.getEntity(IMinecraft.mc.world) instanceof PlayerEntity player) {
                        this.notifyTotemUse(player);
                     }
                  }
               });
            } else if (this.trackMode.get("Зелья")) {
               if (event.getPacket() instanceof WorldEventS2CPacket worldEventS2CPacket) {
                  if (worldEventS2CPacket.getEventId() == 2002 || worldEventS2CPacket.getEventId() == 2007) {
                     UseTrackerModule.TrackerType data = UseTrackerModule.TrackerType.fromPotionColor(worldEventS2CPacket.getData());
                     if (data != null) {
                        Vec3d minY = Vec3d.ofCenter(worldEventS2CPacket.getPos());
                        IMinecraft.mc.execute(() -> this.notifyNearbyAffectedPlayers(data, minY));
                     }
                  }
               } else if (event.getPacket() instanceof ParticleS2CPacket particleS2CPacket) {
                  if (particleS2CPacket.getParameters() instanceof EntityEffectParticleEffect entityEffectParticleEffect) {
                     UseTrackerModule.TrackerType trackerType = UseTrackerModule.TrackerType.fromPotionColor(this.getParticleRgb(entityEffectParticleEffect));
                     if (trackerType != null) {
                        long computedTimer = System.currentTimeMillis();
                        if (computedTimer - this.lastPotionNotificationMillis >= 750L) {
                           this.lastPotionNotificationMillis = computedTimer;
                           Vec3d computedMinY = new Vec3d(particleS2CPacket.getX(), particleS2CPacket.getY(), particleS2CPacket.getZ());
                           IMinecraft.mc.execute(() -> this.notifyNearbyAffectedPlayers(trackerType, computedMinY));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null && this.trackMode.get("Предмета")) {
         for (Entity entity : IMinecraft.mc.world.getEntities()) {
            if (entity instanceof PlayerEntity player && player != IMinecraft.mc.player && player.getItemUseTimeLeft() == 1) {
               ItemStack activeItem = player.getActiveItem();
               if (this.isActive(activeItem)) {
                  String value = toRgbMarkup(EntityESPModule.getProtectedPlayerName(player));
                  String text = formatItemTrackerName(activeItem);
                  String computedText = TextFormatParser.resetColorTag();
                  AlertTimer.showAlert(value + " " + formatTime() + "использовал " + text + computedText + "!", null);
                  AlertTimer.playSound("gui_boolean3_enable.wav");
               }
            }
         }
      }
   }

   public boolean isActive(ItemStack itemStack) {
      return itemStack.getItem() instanceof PotionItem || itemStack.get(DataComponentTypes.FOOD) != null || itemStack.isOf(Items.MILK_BUCKET);
   }

   @EventHandler
   public void onAttack(fun.shpak.event.EventAttack event) {
      if (this.trackMode.get("Тотема")) {
         this.notifyTotemUse(event.getTarget());
      }
   }

   public String formatAmplifier(int index) {
      String[] textArray = new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
      return index >= 0 && index < textArray.length ? textArray[index] : String.valueOf(index + 1);
   }

   public static String toRgbMarkup(Text text) {
      if (text == null) {
         return "";
      }

      StringBuilder builder = new StringBuilder();
      int[] intValues = new int[]{Integer.MIN_VALUE};
      text.asOrderedText().accept((index, style, inputIndex) -> {
         int color = style.getColor() == null ? 16777215 : style.getColor().getRgb() & 16777215;
         if (intValues[0] != color) {
            builder.append(TextFormatParser.rgbTag(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF));
            intValues[0] = color;
         }

         builder.appendCodePoint(inputIndex);
         return true;
      });
      return builder.isEmpty() ? text.getString() : builder.toString();
   }

   public static boolean hasDefaultName(ItemStack itemStack) {
      return !itemStack.contains(DataComponentTypes.CUSTOM_NAME) && itemStack.getComponentChanges().get(DataComponentTypes.ITEM_NAME) == null;
   }

   public enum TrackerType {
      POPPER(
         List.of(
            Map.entry(StatusEffects.SLOWNESS, new int[]{200, 9}),
            Map.entry(StatusEffects.SPEED, new int[]{300, 4}),
            Map.entry(StatusEffects.BLINDNESS, new int[]{100, 9}),
            Map.entry(StatusEffects.GLOWING, new int[]{3600, 0})
         ),
         "[★] Хлопушка",
         new int[]{16738740},
         new int[]{16711765, 16727869, 16743972, 16760076, 14410269, 9628759, 4846994, 65484}
      ),
      HOLY_WATER(
         List.of(
            Map.entry(StatusEffects.REGENERATION, new int[]{900, 1}),
            Map.entry(StatusEffects.INVISIBILITY, new int[]{12000, 1}),
            Map.entry(StatusEffects.INSTANT_HEALTH, new int[]{0, 2})
         ),
         "[★] Святая вода",
         new int[]{16777215},
         new int[]{16777163, 16777148, 16777132, 16777117, 16777102, 16777087, 16776815, 16776800, 16776785, 16776769, 16776754}
      ),
      RAGE(
         List.of(Map.entry(StatusEffects.STRENGTH, new int[]{600, 4}), Map.entry(StatusEffects.SLOWNESS, new int[]{600, 3})),
         "[★] Зелье Гнева",
         new int[]{10040115},
         new int[]{9109504, 10620416, 12131328, 13707520, 15218432, 16729344, 16732928, 16736512, 16740352, 16743936, 16747520}
      ),
      PALLADIN(
         List.of(
            Map.entry(StatusEffects.RESISTANCE, new int[]{12000, 0}),
            Map.entry(StatusEffects.FIRE_RESISTANCE, new int[]{12000, 0}),
            Map.entry(StatusEffects.HEALTH_BOOST, new int[]{1200, 2}),
            Map.entry(StatusEffects.INVISIBILITY, new int[]{18000, 2})
         ),
         "[★] Зелье Палладина",
         new int[]{65535},
         new int[]{
            13762395,
            14090092,
            14417789,
            14745486,
            15007648,
            15335345,
            15663042,
            15990739,
            15663042,
            15335345,
            15007648,
            14745486,
            14417789,
            14090092,
            13762395
         }
      ),
      ASSASSIN(
         List.of(
            Map.entry(StatusEffects.STRENGTH, new int[]{1200, 3}),
            Map.entry(StatusEffects.SPEED, new int[]{6000, 2}),
            Map.entry(StatusEffects.HASTE, new int[]{1200, 0}),
            Map.entry(StatusEffects.INSTANT_DAMAGE, new int[]{0, 1})
         ),
         "[★] Зелье Ассасина",
         new int[]{3355443},
         new int[]{4277061, 4603456, 4929850, 5256245, 5516848, 5843242, 6169637, 6496032, 6822427, 7148821, 7409424, 7735819, 8062213, 8388608}
      ),
      RADIATION(
         List.of(
            Map.entry(StatusEffects.POISON, new int[]{1200, 1}),
            Map.entry(StatusEffects.WITHER, new int[]{1200, 1}),
            Map.entry(StatusEffects.SLOWNESS, new int[]{1800, 2}),
            Map.entry(StatusEffects.HUNGER, new int[]{1200, 4}),
            Map.entry(StatusEffects.GLOWING, new int[]{2400, 0})
         ),
         "[★] Зелье Радиации",
         new int[]{3329330},
         new int[]{16774970, 16250192, 15659878, 15135100, 14545043, 14020265, 13429951, 12905919, 12382378, 11858836, 11269759, 10746217, 10222676, 9699134}
      ),
      SLEEPING_PILL(
         List.of(
            Map.entry(StatusEffects.WEAKNESS, new int[]{1800, 1}),
            Map.entry(StatusEffects.MINING_FATIGUE, new int[]{200, 1}),
            Map.entry(StatusEffects.WITHER, new int[]{1800, 2}),
            Map.entry(StatusEffects.BLINDNESS, new int[]{200, 0})
         ),
         "[★] Снотворное",
         new int[]{255, 4737096},
         new int[]{4132250, 3219615, 2306725, 1394090, 481455, 812728, 2322884, 3833041, 5408733, 6918889}
      );

      public final List<Entry<RegistryEntry<StatusEffect>, int[]>> effects;
      public final String displayName;
      public final int[] potionColors;
      public final int[] gradientColors;

      private TrackerType(List<Entry<RegistryEntry<StatusEffect>, int[]>> effects, String displayName, int[] potionColors, int[] gradientColors) {
         this.effects = effects;
         this.displayName = displayName;
         this.potionColors = potionColors;
         this.gradientColors = gradientColors;
      }

      public static UseTrackerModule.TrackerType fromPotionColor(int inputIndex) {
         int index = inputIndex & 16777215;

         for (UseTrackerModule.TrackerType tracker : values()) {
            for (int color : tracker.potionColors) {
               if ((color & 16777215) == index) {
                  return tracker;
               }
            }
         }

         return null;
      }

      public String getTrackerSummary() {
         int index = this.displayName.indexOf(32) + 1;
         StringBuilder builder = new StringBuilder();
         int[] intValues = new int[]{Integer.MIN_VALUE};

         for (int characterIndex = 0; characterIndex < this.displayName.length(); characterIndex++) {
            int computedIndex = characterIndex < index ? this.gradientColors[0] : this.gradientColors[Math.min(characterIndex - index, this.gradientColors.length - 1)];
            int firstIndex = computedIndex & 16777215;
            if (intValues[0] != firstIndex) {
               builder.append(TextFormatParser.rgbTag(firstIndex >> 16 & 0xFF, firstIndex >> 8 & 0xFF, firstIndex & 0xFF));
               intValues[0] = firstIndex;
            }

            builder.append(this.displayName.charAt(characterIndex));
         }

         return builder.toString();
      }

      public List<Entry<RegistryEntry<StatusEffect>, int[]>> getEffects() {
         return this.effects;
      }

      public MutableText getFormattedTrackerText() {
         int computedIndex = this.displayName.indexOf(32) + 1;
         MutableText text = Text.literal("");

         for (int characterIndex = 0; characterIndex < this.displayName.length(); characterIndex++) {
            int index = characterIndex < computedIndex ? this.gradientColors[0] : this.gradientColors[Math.min(characterIndex - computedIndex, this.gradientColors.length - 1)];
            text.append(Text.literal(String.valueOf(this.displayName.charAt(characterIndex))).setStyle(Style.EMPTY.withColor(index).withBold(true)));
         }

         return text;
      }

      public String getDisplayName() {
         return this.displayName;
      }
   }
}
