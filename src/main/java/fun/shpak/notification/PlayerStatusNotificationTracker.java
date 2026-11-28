package fun.shpak.notification;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.util.Identifier;

import fun.shpak.util.player.EquipmentSlotLookup;
import fun.shpak.util.player.NotificationData.Type;
import fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning;
import fun.shpak.util.player.NotificationData;
import fun.shpak.util.render.StatusEffectIconRenderer;
import fun.shpak.util.system.DraggableOverlay;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

public final class PlayerStatusNotificationTracker implements DraggableOverlay {

   public static final EquipmentSlot[] equipmentSlotArray = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };
   public final Set<RegistryEntry<StatusEffect>> beneficialEffects = new HashSet<>();
   public final Set<RegistryEntry<StatusEffect>> harmfulEffects = new HashSet<>();
   public final Map<EquipmentSlot, fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning> armorWarningMap = new EnumMap<>(EquipmentSlot.class);
   public final Map<EquipmentSlot, ItemStack> equipmentMap = new EnumMap<>(EquipmentSlot.class);
   public ClientPlayerEntity clientPlayerEntity;
   public ClientWorld clientWorld;

   public void updateNotifications(boolean boxDimensions, boolean boxExpanded, float amount) {
      if (this.refreshPlayerContext()) {
         this.updateArmorWarnings(boxDimensions, amount);
         this.updateStatusEffectNotifications(boxExpanded);
      }
   }

   public void reset() {
      this.beneficialEffects.clear();
      this.harmfulEffects.clear();
      this.armorWarningMap.clear();
      this.equipmentMap.clear();
      this.clientPlayerEntity = null;
      this.clientWorld = null;
   }
   public void updateArmorWarnings(boolean boxDimensions, float amount) {
      if (!boxDimensions) {
         this.armorWarningMap.clear();
         this.equipmentMap.clear();
      } else {
         for (EquipmentSlot equipmentSlot : equipmentSlotArray) {
            ItemStack equippedStack = DraggableOverlay.client.player.getEquippedStack(equipmentSlot);
            ItemStack itemStack = this.equipmentMap.get(equipmentSlot);
            if (equippedStack.isEmpty()) {
               if (itemStack != null && !itemStack.isEmpty() && itemStack.isDamageable() && getDurabilityPercent(itemStack) <= 30) {
                  NotificationData.notifyArmorWarning(getEquipmentSlotLabel(equipmentSlot) + " сломан", itemStack.copy(), 0, true, 6000L);
                  this.playWarningSound(amount, 1.05F);
               }

               this.armorWarningMap.remove(equipmentSlot);
               this.equipmentMap.remove(equipmentSlot);
            } else if (equippedStack.isDamageable() && equippedStack.getMaxDamage() > 0) {
               int index = getDurabilityPercent(equippedStack);
               fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning armorWarning = classifyDurability(index);
               fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning orDefault = this.armorWarningMap.getOrDefault(equipmentSlot, fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.NONE);
               if (armorWarning.ordinal() > orDefault.ordinal()) {
                  String title = switch (armorWarning.ordinal()) {
                     case 1 -> getEquipmentSlotLabel(equipmentSlot) + ": осталось " + index + "%";
                     case 2 -> getEquipmentSlotLabel(equipmentSlot) + " почти сломан";
                     case 3 -> getEquipmentSlotLabel(equipmentSlot) + " вот-вот сломается";
                     default -> "";
                  };
                  if (armorWarning != fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.CRITICAL && armorWarning != fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.IMMINENT) {
                     NotificationData.notifyItemFor(title, Type.WARNING, equippedStack.copy(), 4000L);
                  } else {
                     NotificationData.notifyArmorWarning(title, equippedStack.copy(), index, false, armorWarning == fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.IMMINENT ? 5500L : 4500L);
                     if (armorWarning == fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.IMMINENT) {
                        this.playWarningSound(amount, 1.15F);
                     }
                  }
               }

               this.armorWarningMap.put(equipmentSlot, armorWarning);
               this.setEquipmentSlotStack(equipmentSlot, equippedStack);
            } else {
               this.armorWarningMap.remove(equipmentSlot);
               this.setEquipmentSlotStack(equipmentSlot, equippedStack);
            }
         }
      }
   }

   public static int getDurabilityPercent(ItemStack itemStack) {
      float value = 1.0F - (float)itemStack.getDamage() / itemStack.getMaxDamage();
      return Math.round(MathHelper.clamp(value, 0.0F, 1.0F) * 100.0F);
   }

   public boolean refreshPlayerContext() {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         if (this.clientPlayerEntity != DraggableOverlay.client.player || this.clientWorld != DraggableOverlay.client.world) {
            this.reset();
            this.clientPlayerEntity = DraggableOverlay.client.player;
            this.clientWorld = DraggableOverlay.client.world;
         }

         return true;
      } else {
         this.reset();
         return false;
      }
   }

   public void setEquipmentSlotStack(EquipmentSlot equipmentSlot, ItemStack itemStack) {
      ItemStack itemStack3 = this.equipmentMap.get(equipmentSlot);
      if (itemStack3 == null || itemStack3.getCount() != itemStack.getCount() || !ItemStack.areItemsAndComponentsEqual(itemStack3, itemStack)) {
         this.equipmentMap.put(equipmentSlot, itemStack.copy());
      }
   }

   public static fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning classifyDurability(int index) {
      if (index <= 5) {
         return fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.IMMINENT;
      } else if (index <= 15) {
         return fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.CRITICAL;
      } else {
         return index <= 30 ? fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.LOW : fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning.NONE;
      }
   }

   public void playWarningSound(float amount, float speed) {
      DraggableOverlay.client.player.playSound(SoundEvents.ENTITY_ITEM_BREAK, MathHelper.clamp(amount * 0.65F, 0.08F, 0.65F), speed);
   }
   public static String getEquipmentSlotLabel(EquipmentSlot equipmentSlot) {
      return switch (fun.shpak.util.player.EquipmentSlotLookup.SLOT_CASES[equipmentSlot.ordinal()]) {
         case 1 -> "Шлем";
         case 2 -> "Нагрудник";
         case 3 -> "Поножи";
         case 4 -> "Ботинки";
         default -> "Броня";
      };
   }

   public static boolean hasStatusEffect(RegistryEntry<StatusEffect> registryEntry) {
      return registryEntry == null
         ? false
         : registryEntry.equals(StatusEffects.SPEED)
            || registryEntry.equals(StatusEffects.STRENGTH)
            || registryEntry.equals(StatusEffects.RESISTANCE)
            || registryEntry.equals(StatusEffects.ABSORPTION);
   }

   public void updateStatusEffectNotifications(boolean boxExpanded) {
      if (boxExpanded && DraggableOverlay.client.player != null && !DraggableOverlay.client.player.isDead()) {
         this.harmfulEffects.clear();

         for (StatusEffectInstance statusEffectInstance : DraggableOverlay.client.player.getStatusEffects()) {
            if (statusEffectInstance.isInfinite() || statusEffectInstance.getDuration() > 0) {
               RegistryEntry effectType = statusEffectInstance.getEffectType();
               if (hasStatusEffect(effectType)) {
                  this.harmfulEffects.add(effectType);
               }
            }
         }

         for (RegistryEntry registryEntry : this.beneficialEffects) {
            if (!this.harmfulEffects.contains(registryEntry)) {
               String name = ((StatusEffect)registryEntry.value()).getName().getString();
               NotificationData.addNotificationWithIconDuration("Эффект \"" + name + "\" закончился!", Type.EFFECT, StatusEffectIconRenderer.getEffectTexture(registryEntry), 3500L);
            }
         }

         this.beneficialEffects.clear();
         this.beneficialEffects.addAll(this.harmfulEffects);
      } else {
         this.beneficialEffects.clear();
         this.harmfulEffects.clear();
      }
   }

    public enum ArmorWarning {
      NONE,
      LOW,
      CRITICAL,
      IMMINENT;
      public static fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning[] declaredWarnings() {
         return new fun.shpak.notification.PlayerStatusNotificationTracker.ArmorWarning[]{NONE, LOW, CRITICAL, IMMINENT};
      }
   }
}
