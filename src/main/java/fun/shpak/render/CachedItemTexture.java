package fun.shpak.render;

import net.minecraft.item.ItemStack;

public final class CachedItemTexture {
   public int textureId;
   public ItemStack itemStack = ItemStack.EMPTY;
   public long lastAccessNanos;
   public long lastRenderNanos;
}
