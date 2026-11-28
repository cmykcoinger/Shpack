package fun.shpak.util.render;

import fun.shpak.event.EventRender2D;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.HudElementAnchor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

public final class HotbarOverlayRenderer implements DraggableOverlay {
   public static final Identifier HOTBAR_TEXTURE = Identifier.ofVanilla("hud/hotbar");
   public static final EquipmentSlot[] equipmentSlotArray = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };

   public void renderHotbarOverlay(HudElementAnchor hudElementAnchor, EventRender2D event) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         int scaledWidth = DraggableOverlay.client.getWindow().getScaledWidth();
         int scaledHeight = DraggableOverlay.client.getWindow().getScaledHeight();
         float amount = DraggableOverlay.client.player.getMainArm() == Arm.LEFT ? scaledWidth / 2.0F - 91.0F - 4.0F - 82.0F : scaledWidth / 2.0F + 91.0F + 4.0F;
         float computedAmount = scaledHeight - 22.0F;
         hudElementAnchor.targetPos.set(amount, computedAmount);
         hudElementAnchor.renderPos.set(amount, computedAmount);
         hudElementAnchor.elementSize.set(82.0F, 22.0F);
         hudElementAnchor.elementVisible = true;
         DrawContext drawContext = event.getDrawContext();
         int index = Math.round(amount);
         int computedIndex = Math.round(computedAmount);
         drawContext.drawGuiTexture(RenderLayer::getGuiTextured, HOTBAR_TEXTURE, 182, 22, 0, 0, index, computedIndex, 81, 22);
         drawContext.drawGuiTexture(RenderLayer::getGuiTextured, HOTBAR_TEXTURE, 182, 22, 181, 0, index + 81, computedIndex, 1, 22);

         for (int firstIndex = 0; firstIndex < 4; firstIndex++) {
            ItemStack equippedStack = DraggableOverlay.client.player.getEquippedStack(equipmentSlotArray[firstIndex]);
            int secondIndex = index + 3 + firstIndex * 20;
            int thirdIndex = computedIndex + 3;
            if (!equippedStack.isEmpty()) {
               drawContext.drawItem(equippedStack, secondIndex, thirdIndex);
               drawContext.drawStackOverlay(DraggableOverlay.client.textRenderer, equippedStack, secondIndex, thirdIndex);
            }
         }
      }
   }

   public void reset() {
   }
}
