package fun.shpak.util.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public final class ArmorEvaluationUtil {
   public static final MinecraftClient client = MinecraftClient.getInstance();

   public static int findItemOrEquippedArmorSlot(Item item) {
      if (client.player == null) {
         return -1;
      }

      for (ItemStack itemStack : client.player.getArmorItems()) {
         if (itemStack.getItem() == item) {
            return -2;
         }
      }

      int result = -1;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = client.player.getInventory().getStack(index);
         if (inventory.getItem() == item) {
            result = index;
            break;
         }
      }

      if (result < 9 && result != -1) {
         result += 36;
      }

      return result;
   }

   public static int getEnchantmentLevel(ItemStack itemStack, RegistryKey<Enchantment> registryKey) {
      ItemEnchantmentsComponent orDefault = (ItemEnchantmentsComponent)itemStack.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);

      for (RegistryEntry registryEntry : orDefault.getEnchantments()) {
         if (registryEntry.matchesKey(registryKey)) {
            return orDefault.getLevel(registryEntry);
         }
      }

      return 0;
   }

   public static int findBestElytraSlot() {
      if (client.player == null) {
         return -1;
      }

      int result = -1;
      double amount = -1.0;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = client.player.getInventory().getStack(index);
         if (inventory.getItem() == Items.ELYTRA) {
            int computedIndex = getEnchantmentLevel(inventory, Enchantments.PROTECTION);
            int firstIndex = getEnchantmentLevel(inventory, Enchantments.UNBREAKING);
            int secondIndex = getEnchantmentLevel(inventory, Enchantments.MENDING);
            int maxDamage = inventory.getMaxDamage();
            int damage = inventory.getDamage();
            double computedAmount = maxDamage == 0 ? 1.0 : (double)(maxDamage - damage) / maxDamage;
            double firstAmount = computedIndex * 100 + firstIndex * 10 + (secondIndex > 0 ? 1 : 0) + computedAmount * 10.0;
            if (firstAmount > amount) {
               amount = firstAmount;
               result = index;
            }
         }
      }

      return result;
   }

   public static int getEquippedArmorScore() {
      if (client.player == null) {
         return -1;
      }

      int equippedArmorScore = -1;
      double amount = -1.0;

      for (int index = 0; index < 36; index++) {
         ItemStack inventory = client.player.getInventory().getStack(index);
         if (!inventory.isEmpty()) {
            EquippableComponent equippableComponent = (EquippableComponent)inventory.get(DataComponentTypes.EQUIPPABLE);
            if (equippableComponent != null && equippableComponent.slot() == EquipmentSlot.CHEST || isEmpty(inventory.getItem())) {
               int computedIndex = getEnchantmentLevel(inventory, Enchantments.PROTECTION);
               int firstIndex = getEnchantmentLevel(inventory, Enchantments.UNBREAKING);
               int secondIndex = getEnchantmentLevel(inventory, Enchantments.MENDING);
               int item = getArmorProtectionValue(inventory.getItem());
               int maxDamage = inventory.getMaxDamage();
               int damage = inventory.getDamage();
               double computedAmount = maxDamage == 0 ? 1.0 : (double)(maxDamage - damage) / maxDamage;
               double firstAmount = item * 10000.0 + computedIndex * 100.0 + firstIndex * 10.0 + (secondIndex > 0 ? 1 : 0) + computedAmount * 10.0;
               if (firstAmount > amount) {
                  amount = firstAmount;
                  equippedArmorScore = index;
               }
            }
         }
      }

      return equippedArmorScore;
   }

   public static boolean isEmpty(Item item) {
      return item == Items.NETHERITE_CHESTPLATE
         || item == Items.DIAMOND_CHESTPLATE
         || item == Items.IRON_CHESTPLATE
         || item == Items.GOLDEN_CHESTPLATE
         || item == Items.CHAINMAIL_CHESTPLATE
         || item == Items.LEATHER_CHESTPLATE;
   }

   public static int getArmorProtectionValue(Item item) {
      if (item == Items.NETHERITE_CHESTPLATE) {
         return 5;
      } else if (item == Items.DIAMOND_CHESTPLATE) {
         return 4;
      } else if (item == Items.IRON_CHESTPLATE) {
         return 3;
      } else if (item == Items.GOLDEN_CHESTPLATE) {
         return 2;
      } else if (item == Items.CHAINMAIL_CHESTPLATE) {
         return 2;
      } else {
         return item == Items.LEATHER_CHESTPLATE ? 1 : 0;
      }
   }

   public static int findItemSlotReverse(Item item, int index, int inputIndex) {
      if (client.player != null) {
         for (int value = inputIndex; value >= index; value--) {
            if (client.player.currentScreenHandler.syncId != 0 && client.player.currentScreenHandler.getSlot(value).getStack().getItem() == item) {
               return value;
            }

            if (client.player.currentScreenHandler.syncId == 0 && client.player.getInventory().getStack(value).getItem() == item) {
               return value;
            }
         }
      }

      return -1;
   }

   public static void useInventoryItem(Item item) {
      if (client.player != null && client.interactionManager != null) {
         int index = findItemSlotReverse(item, 9, 45);
         int computedIndex = findItemSlotReverse(item, 0, 8);
         int firstIndex = client.player.getInventory().selectedSlot;
         boolean usingItem = client.player.isUsingItem();
         if (client.player.getMainHandStack().getItem() == item) {
            if (!usingItem) {
               client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            }
         } else if (client.player.getOffHandStack().getItem() == item) {
            client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
         } else if (usingItem) {
            if (computedIndex != -1) {
               client.interactionManager.clickSlot(0, 36 + computedIndex, 40, SlotActionType.SWAP, client.player);
               client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
               client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
               client.interactionManager.clickSlot(0, 36 + computedIndex, 40, SlotActionType.SWAP, client.player);
               client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
            } else if (index != -1) {
               client.interactionManager.clickSlot(0, index, 40, SlotActionType.SWAP, client.player);
               client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
               client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
               client.interactionManager.clickSlot(0, index, 40, SlotActionType.SWAP, client.player);
               client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
            }
         } else if (computedIndex != -1) {
            client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(computedIndex));
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(firstIndex));
         } else {
            if (index != -1) {
               int secondIndex = -1;

               for (int thirdIndex = 0; thirdIndex < 8; thirdIndex++) {
                  ItemStack inventory = client.player.getInventory().getStack(thirdIndex);
                  if (inventory.isEmpty()) {
                     secondIndex = thirdIndex;
                     break;
                  }

                  UseAction useAction = inventory.getUseAction();
                  if (useAction == UseAction.NONE) {
                     secondIndex = thirdIndex;
                  }
               }

               if (client.player.isSprinting()) {
                  client.player.setSprinting(false);
                  if (ModuleCategoryRegistry.sprintModule != null && !ModuleCategoryRegistry.sprintModule.isEnabled()) {
                     client.options.sprintKey.setPressed(false);
                  }
               }

               if (secondIndex == -1) {
                  client.interactionManager.clickSlot(0, index, 8, SlotActionType.SWAP, client.player);
                  client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
                  client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(8));
                  client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                  client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(firstIndex));
               } else {
                  client.interactionManager.clickSlot(0, index, secondIndex, SlotActionType.SWAP, client.player);
                  client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
                  client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(secondIndex));
                  client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                  client.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(firstIndex));
                  client.interactionManager.clickSlot(0, index, secondIndex, SlotActionType.SWAP, client.player);
                  client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(0));
               }
            }
         }
      }
   }
}
