package fun.shpak.util.player;

import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import lombok.Generated;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BedItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.NotNull;

public final class ItemSearcher
implements IMinecraft {
    public interface ItemPredicate {
   boolean matches(ItemStack itemStack);
}

    public static int foundSlotIndex = -1;

    public static int countItems(Item item) {
        if (IMinecraft.mc.player == null) {
            return 0;
        }
        int count = 0;
        for (int index = 0; index < IMinecraft.mc.player.getInventory().size(); ++index) {
            ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(index);
            if (!itemStack.isOf(item)) continue;
            count += itemStack.getCount();
        }
        return count;
    }

    @Deprecated
    public static FindItemResult getAxe() {
        return findAxe();
    }

    public static FindItemResult findAxe() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof AxeItem, false);
    }

        @Deprecated
    public static FindItemResult getHotbarAxe() {
        return findHotbarAxe();
    }

    public static FindItemResult findHotbarAxe() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof AxeItem, true);
    }

        @Deprecated
    public static FindItemResult getPickaxe() {
        return findPickaxe();
    }

    public static FindItemResult findPickaxe() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof PickaxeItem, false);
    }

        @Deprecated
    public static FindItemResult getHotbarPickaxeAlias() {
        return findHotbarPickaxeAlias();
    }

    public static FindItemResult findHotbarPickaxeAlias() {
        return ItemSearcher.findHotbarPickaxe();
    }

        @Deprecated
    public static FindItemResult getHotbarPickaxe() {
        return findHotbarPickaxe();
    }

    public static FindItemResult findHotbarPickaxe() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof PickaxeItem, true);
    }

        @Deprecated
    public static FindItemResult getSword() {
        return findSword();
    }

    public static FindItemResult findSword() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof SwordItem, false);
    }

        @Deprecated
    public static FindItemResult getHotbarSword() {
        return findHotbarSword();
    }

    public static FindItemResult findHotbarSword() {
        return ItemSearcher.findItem(itemStack -> itemStack.getItem() instanceof SwordItem, true);
    }

        @Deprecated
    public static FindItemResult getSkull() {
        return findSkull();
    }

    public static FindItemResult findSkull() {
        return ItemSearcher.findInHotbar(itemStack -> itemStack.isOf(Items.SKELETON_SKULL) || itemStack.isOf(Items.WITHER_SKELETON_SKULL) || itemStack.isOf(Items.CREEPER_HEAD) || itemStack.isOf(Items.PLAYER_HEAD) || itemStack.isOf(Items.ZOMBIE_HEAD));
    }

        @Deprecated
    public static int getUsableElytraSlot() {
        return findUsableElytraSlot();
    }

    public static int findUsableElytraSlot() {
        if (IMinecraft.mc.player == null) {
            return -1;
        }
        for (ItemStack itemStack : IMinecraft.mc.player.getInventory().armor) {
            if (!itemStack.isOf(Items.ELYTRA) || itemStack.getDamage() >= itemStack.getMaxDamage() - 1) continue;
            return -2;
        }
        for (int index = 0; index < 36; ++index) {
            ItemStack itemStack;
            itemStack = IMinecraft.mc.player.getInventory().getStack(index);
            if (!itemStack.isOf(Items.ELYTRA) || itemStack.getDamage() >= itemStack.getMaxDamage() - 1) continue;
            return index < 9 ? index + 36 : index;
        }
        return -1;
    }

        @Deprecated
    public static FindItemResult getHotbarPredicateMatch(ItemPredicate itemPredicate) {
        return findInHotbar(itemPredicate);
    }

    public static FindItemResult findInHotbar(ItemPredicate itemPredicate) {
        if (IMinecraft.mc.player != null) {
            if (itemPredicate.matches(IMinecraft.mc.player.getOffHandStack())) {
                return FindItemResult.inOffhand(IMinecraft.mc.player.getOffHandStack());
            }
            for (int slot = 0; slot < 9; ++slot) {
                ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(slot);
                if (!itemPredicate.matches(itemStack)) continue;
                return new FindItemResult(slot, true, itemStack);
            }
        }
        return FindItemResult.notFound();
    }

        @Deprecated
    public static FindItemResult getHotbarListMatch(List<Item> list) {
        return findInHotbar(list);
    }

    public static FindItemResult findInHotbar(List<Item> list) {
        return ItemSearcher.findInHotbar(itemStack -> list.contains(itemStack.getItem()));
    }

        @Deprecated
    public static FindItemResult getHotbarArrayMatch(Item ... items) {
        return findInHotbar(items);
    }

    public static FindItemResult findInHotbar(Item ... items) {
        return ItemSearcher.findInHotbar(Arrays.asList(items));
    }

        @Deprecated
    public static FindItemResult getInventoryPredicateMatch(ItemPredicate itemPredicate) {
        return findInInventory(itemPredicate);
    }

    public static FindItemResult findInInventory(ItemPredicate itemPredicate) {
        if (IMinecraft.mc.player != null) {
            for (int slot = 35; slot >= 0; --slot) {
                ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(slot);
                if (!itemPredicate.matches(itemStack)) continue;
                return new FindItemResult(slot, true, itemStack);
            }
        }
        return FindItemResult.notFound();
    }

        @Deprecated
    public static FindItemResult getInventoryListMatch(List<Item> list) {
        return findInInventory(list);
    }

    public static FindItemResult findInInventory(List<Item> list) {
        return ItemSearcher.findInInventory(itemStack -> list.contains(itemStack.getItem()));
    }

        @Deprecated
    public static FindItemResult getInventoryArrayMatch(Item ... items) {
        return findInInventory(items);
    }

    public static FindItemResult findInInventory(Item ... items) {
        return ItemSearcher.findInInventory(Arrays.asList(items));
    }

        @Deprecated
    public static FindItemResult getHotbarBlockListMatch(@NotNull List<Block> list) {
        return findBlocksInHotbar(list);
    }

    public static FindItemResult findBlocksInHotbar(@NotNull List<Block> list) {
        return ItemSearcher.findInHotbar(list.stream().map(Block::asItem).toList());
    }

        @Deprecated
    public static FindItemResult getHotbarBlockArrayMatch(Block ... blocks) {
        return findBlocksInHotbar(blocks);
    }

    public static FindItemResult findBlocksInHotbar(Block ... blocks) {
        return ItemSearcher.findInHotbar(Arrays.stream(blocks).map(Block::asItem).toList());
    }

        @Deprecated
    public static FindItemResult getInventoryBlockListMatch(@NotNull List<Block> list) {
        return findBlocksInInventory(list);
    }

    public static FindItemResult findBlocksInInventory(@NotNull List<Block> list) {
        return ItemSearcher.findInInventory(list.stream().map(Block::asItem).toList());
    }

        @Deprecated
    public static FindItemResult getInventoryBlockArrayMatch(Block ... blocks) {
        return findBlocksInInventory(blocks);
    }

    public static FindItemResult findBlocksInInventory(Block ... blocks) {
        return ItemSearcher.findInInventory(Arrays.stream(blocks).map(Block::asItem).toList());
    }

    public static void resetSearch() {
        if (IMinecraft.mc.player != null) {
            foundSlotIndex = IMinecraft.mc.player.getInventory().selectedSlot;
        }
    }

        @Deprecated
    public static void synchronizeSelectedSlot() {
        syncSelectedSlot();
    }

    public static void syncSelectedSlot() {
        if (foundSlotIndex != -1) {
            ItemSearcher.selectHotbarSlotDirect(foundSlotIndex);
        }
        foundSlotIndex = -1;
    }

        @Deprecated
    public static void selectSlot(int slotIndex) {
        selectHotbarSlot(slotIndex);
    }

    public static void selectHotbarSlot(int slotIndex) {
        ItemSearcher.resetSearch();
        ItemSearcher.selectHotbarSlotDirect(slotIndex);
    }

    @Deprecated
    public static void selectSlotDirect(int slotIndex) {
        selectHotbarSlotDirect(slotIndex);
    }

    public static void selectHotbarSlotDirect(int slotIndex) {
        if (IMinecraft.mc.player == null || IMinecraft.mc.getNetworkHandler() == null || slotIndex < 0 || slotIndex > 8) {
            return;
        }
        if (IMinecraft.mc.player.getInventory().selectedSlot == slotIndex) {
            return;
        }
        IMinecraft.mc.player.getInventory().selectedSlot = slotIndex;
        IMinecraft.mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(slotIndex));
    }

    public static void searchSlot(int slotIndex) {
        if (IMinecraft.mc.player == null || IMinecraft.mc.getNetworkHandler() == null || slotIndex < 0 || slotIndex > 8) {
            return;
        }
        IMinecraft.mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(slotIndex));
    }

        @Deprecated
    public static FindItemResult getBestWeapon() {
        return findBestWeapon();
    }

    public static FindItemResult findBestWeapon() {
        if (IMinecraft.mc.player == null) {
            return FindItemResult.notFound();
        }
        Item item = IMinecraft.mc.player.getMainHandStack().getItem();
        if (item instanceof SwordItem || item instanceof PickaxeItem || item instanceof AxeItem || item instanceof ShovelItem) {
            return new FindItemResult(IMinecraft.mc.player.getInventory().selectedSlot, true, IMinecraft.mc.player.getMainHandStack());
        }
        return ItemSearcher.findInHotbar(itemStack -> itemStack.getItem() instanceof SwordItem || itemStack.getItem() instanceof PickaxeItem || itemStack.getItem() instanceof AxeItem || itemStack.getItem() instanceof ShovelItem);
    }

        @Deprecated
    public static float estimatePlayerDamage(@NotNull ItemStack itemStack, PlayerEntity playerEntity) {
        return calculateShieldBreakChance(itemStack, playerEntity);
    }

    public static float calculateShieldBreakChance(@NotNull ItemStack itemStack, PlayerEntity playerEntity) {
        if (IMinecraft.mc.player == null || IMinecraft.mc.world == null) {
            return 0.0f;
        }
        float attackDamage = ItemSearcher.getAttackDamage(itemStack);
        if (IMinecraft.mc.player.fallDistance > 0.0f) {
            attackDamage += attackDamage / 2.0000f;
        }
        if (IMinecraft.mc.player.hasStatusEffect(StatusEffects.STRENGTH)) {
            int count = Objects.requireNonNull(IMinecraft.mc.player.getStatusEffect(StatusEffects.STRENGTH)).getAmplifier() + 1;
            attackDamage += 3.0000f * (float)count;
        }
        return DamageUtil.getDamageLeft((LivingEntity)playerEntity, (float)attackDamage, (DamageSource)IMinecraft.mc.world.getDamageSources().generic(), (float)playerEntity.getArmor(), (float)((float)playerEntity.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS)));
    }

        @Deprecated
    public static FindItemResult getHotbarBed() {
        return findHotbarBed();
    }

    public static FindItemResult findHotbarBed() {
        return ItemSearcher.findInHotbar(itemStack -> itemStack.getItem() instanceof BedItem);
    }

        @Deprecated
    public static FindItemResult getInventoryBed() {
        return findInventoryBed();
    }

    public static FindItemResult findInventoryBed() {
        return ItemSearcher.findInInventory(itemStack -> itemStack.getItem() instanceof BedItem);
    }

        @Deprecated
    public static Item lookupItemByName(String text) {
        return getItemByName(text);
    }

    public static Item getItemByName(String text) {
        if (text == null) {
            return Items.AIR;
        }
        String name = text.toLowerCase();
        for (Block block : Registries.BLOCK) {
            if (!block.getTranslationKey().replace("block.minecraft.", "").equals(name)) continue;
            return Item.fromBlock((Block)block);
        }
        for (Item item : Registries.ITEM) {
            if (!item.getTranslationKey().replace("item.minecraft.", "").equals(name)) continue;
            return item;
        }
        return Items.DIRT;
    }

        @Deprecated
    public static int getEmptySlotCount() {
        return findEmptySlot();
    }

    public static int findEmptySlot() {
        if (IMinecraft.mc.player == null) {
            return 0;
        }
        int count = 0;
        for (int index = 0; index < IMinecraft.mc.player.getInventory().size(); ++index) {
            ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(index);
            if (!(itemStack.getItem() instanceof BedItem)) continue;
            count += itemStack.getCount();
        }
        return count;
    }

        @Deprecated
    public static FindItemResult searchItem(ItemPredicate itemPredicate, boolean enabled) {
        return findItem(itemPredicate, enabled);
    }

    public static FindItemResult findItem(ItemPredicate itemPredicate, boolean enabled) {
        if (IMinecraft.mc.player == null) {
            return FindItemResult.notFound();
        }
        int bestSlot = -1;
        float maxDamage = 0.0f;
        int maxSlot = enabled ? 8 : 35;
        for (int index = 0; index <= maxSlot; ++index) {
            float dmg;
            ItemStack itemStack = IMinecraft.mc.player.getInventory().getStack(index);
            if (!itemPredicate.matches(itemStack) || !((dmg = ItemSearcher.getAttackDamage(itemStack)) > maxDamage)) continue;
            maxDamage = dmg;
            bestSlot = index;
        }
        return bestSlot == -1 ? FindItemResult.notFound() : new FindItemResult(bestSlot, true, IMinecraft.mc.player.getInventory().getStack(bestSlot));
    }

    public static float getAttackDamage(ItemStack itemStack) {
        AttributeModifiersComponent attributeModifiersComponent = (AttributeModifiersComponent)itemStack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, (Object)AttributeModifiersComponent.DEFAULT);
        double attackDamage = 1;
        for (AttributeModifiersComponent.Entry entry : attributeModifiersComponent.modifiers()) {
            if (!entry.attribute().equals((Object)EntityAttributes.ATTACK_DAMAGE)) continue;
            attackDamage += entry.modifier().value();
        }
        return (float)attackDamage;
    }

    public static boolean isHeldInEitherHand(Item item) {
        return (IMinecraft.mc.player != null && (IMinecraft.mc.player.getMainHandStack().isOf(item) || IMinecraft.mc.player.getOffHandStack().isOf(item)));
    }

        @Deprecated
    public static Hand getHoldingHand(Item item) {
        return getHandHoldingItem(item);
    }

    public static Hand getHandHoldingItem(Item item) {
        if (IMinecraft.mc.player == null) {
            return null;
        }
        if (IMinecraft.mc.player.getOffHandStack().isOf(item)) {
            return Hand.OFF_HAND;
        }
        if (IMinecraft.mc.player.getMainHandStack().isOf(item)) {
            return Hand.MAIN_HAND;
        }
        return null;
    }

    @Generated
    public ItemSearcher() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
