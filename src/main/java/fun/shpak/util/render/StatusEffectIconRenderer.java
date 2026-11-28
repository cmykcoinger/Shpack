package fun.shpak.util.render;

import fun.shpak.util.system.DraggableOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public final class StatusEffectIconRenderer implements DraggableOverlay {
   public static void drawEffectIcon(DrawContext drawContext, Identifier texture, int index, int inputIndex, int firstIndex, int secondIndex, int thirdIndex) {
      String path = texture.getPath();
      Identifier computedTexture = null;
      if (texture.getNamespace().equals("minecraft") && path.startsWith("mob_effect/")) {
         Identifier firstTexture = Identifier.of("shpak", "sadnes/" + path + ".png");
         if (DraggableOverlay.client.getResourceManager().getResource(firstTexture).isPresent()) {
            computedTexture = firstTexture;
         }
      }

      if (computedTexture == null) {
         Identifier secondTexture = path.endsWith(".png") ? texture : texture.withPath("textures/" + path + ".png");
         if (DraggableOverlay.client.getResourceManager().getResource(secondTexture).isPresent()) {
            computedTexture = secondTexture;
         }
      }

      if (computedTexture == null) {
         drawContext.drawGuiTexture(RenderLayer::getGuiTextured, texture, index, inputIndex, firstIndex, secondIndex, thirdIndex);
      } else {
         drawContext.drawTexture(RenderLayer::getGuiTextured, computedTexture, index, inputIndex, 0.0F, 0.0F, firstIndex, secondIndex, 18, 18, 18, 18, thirdIndex);
      }
   }

   public static Identifier getEffectTexture(RegistryEntry<StatusEffect> registryEntry) {
      return registryEntry.getKey()
         .<Identifier>map(RegistryKey::getValue)
         .map(texture -> texture.withPrefixedPath("mob_effect/"))
         .orElseGet(MissingSprite::getMissingSpriteId);
   }
}
