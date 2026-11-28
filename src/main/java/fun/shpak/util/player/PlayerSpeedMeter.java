package fun.shpak.util.player;

import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.DraggableOverlay;
import fun.shpak.util.system.HudElementAnchor;
import net.minecraft.client.network.ClientPlayerEntity;

public final class PlayerSpeedMeter implements DraggableOverlay {
   public ClientPlayerEntity clientPlayerEntity;
   public float movementSpeed;
   public long speedCalculationTimer;

   public void render(HudElementAnchor hudElementAnchor) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         double x = DraggableOverlay.client.player.getX() - DraggableOverlay.client.player.prevX;
         double z = DraggableOverlay.client.player.getZ() - DraggableOverlay.client.player.prevZ;
         float computedMovementSpeed = (float)(Math.hypot(x, z) * 20.0);
         long computedSpeedCalculationTimer = System.nanoTime();
         if (this.clientPlayerEntity == DraggableOverlay.client.player && this.speedCalculationTimer != 0L) {
            float amount = Math.min((float)(computedSpeedCalculationTimer - this.speedCalculationTimer) / 1.0E9F, 0.05F);
            this.movementSpeed = this.movementSpeed + (computedMovementSpeed - this.movementSpeed) * (1.0F - (float)Math.exp(-10.0F * amount));
         } else {
            this.clientPlayerEntity = DraggableOverlay.client.player;
            this.movementSpeed = computedMovementSpeed;
         }

         this.speedCalculationTimer = computedSpeedCalculationTimer;
         String text = DraggableOverlay.client.player.getBlockX()
            + "x "
            + DraggableOverlay.client.player.getBlockY()
            + "y "
            + DraggableOverlay.client.player.getBlockZ()
            + "z";
         long timestamp = Math.max(0L, (long)Math.floor(this.movementSpeed * 10.0 + 0.5));
         String computedText = timestamp / 10L + "." + timestamp % 10L + "bps";
         float computedAmount = 6.0F;
         float height = 16.0F;
         float computedX = hudElementAnchor.targetPos.x;
         float y = hudElementAnchor.targetPos.y;
         float firstAmount = y + height / 2.0F;
         float textWidth = Fonts.HUD_ICONS.getStringWidth("\ue105", 5.5F);
         float computedTextWidth = Fonts.SF_BOLD.getStringWidth(text, 5.6F);
         float firstTextWidth = Fonts.HUD_ICONS.getStringWidth("\ue106", 5.5F);
         float secondTextWidth = Fonts.SF_BOLD.getStringWidth(computedText, 5.6F);
         float width = computedAmount + textWidth + 4.0F + computedTextWidth + 8.0F + firstTextWidth + 4.0F + secondTextWidth + computedAmount;
         hudElementAnchor.elementVisible = true;
         hudElementAnchor.elementSize.set(width, height);
         ArmorStatusOverlay.renderBorder(computedX, y, width, height, 1.0F, 4.0F);
         float computedY = Fonts.SF_BOLD.getRightAlignedX("0", firstAmount, 5.6F);
         int color = ArmorStatusOverlay.getTextColor(1.0F);
         int index = NumberFormatUtil.colorWithAlpha(1.0F);
         float firstX = computedX + computedAmount;
         Fonts.HUD_ICONS.drawCenteredIcon("\ue105", firstX + textWidth / 2.0F, Fonts.HUD_ICONS.getRightAlignedX("\ue105", firstAmount, 5.5F), 5.5F, index);
         firstX += textWidth + 4.0F;
         Fonts.SF_BOLD.drawString(text, firstX, computedY, 5.6F, color);
         firstX += computedTextWidth + 8.0F;
         Fonts.HUD_ICONS.drawCenteredIcon("\ue106", firstX + firstTextWidth / 2.0F, Fonts.HUD_ICONS.getRightAlignedX("\ue106", firstAmount, 5.5F), 5.5F, index);
         firstX += firstTextWidth + 4.0F;
         Fonts.SF_BOLD.drawString(computedText, firstX, computedY, 5.6F, color);
      } else {
         this.reset();
         hudElementAnchor.elementVisible = false;
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
      }
   }

   public void reset() {
      this.clientPlayerEntity = null;
      this.movementSpeed = 0.0F;
      this.speedCalculationTimer = 0L;
   }
}
