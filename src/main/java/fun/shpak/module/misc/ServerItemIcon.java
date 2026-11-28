package fun.shpak.module.misc;

import fun.shpak.setting.KeybindSetting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public record ServerItemIcon(String name, Item item, fun.shpak.setting.KeybindSetting bind, ItemStack icon) {
}
