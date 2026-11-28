package fun.shpak.util.system;

import fun.shpak.core.Shpak;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Locale;

public final class FpsClockOverlay implements DraggableOverlay {
   public final AnimationModel visibilityAnimation = new AnimationModel();
   public long lastClockMinute = Long.MIN_VALUE;
   public int lastFps = -1;
   public String fpsText = "0";
   public String timeText = "00:00";

   public FpsClockOverlay() {
      this.reset();
   }

   public void reset() {
      this.visibilityAnimation.setValue(0.0);
      this.lastClockMinute = Long.MIN_VALUE;
      this.lastFps = -1;
      this.fpsText = "0";
      this.timeText = "00:00";
   }

   public void render(HudElementAnchor hudElementAnchor) {
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null) {
         long elapsedMillis = StopwatchTimer.getElapsedMillis();
         if (this.lastClockMinute != elapsedMillis / 60000L) {
            this.lastClockMinute = elapsedMillis / 60000L;
            ZonedDateTime zonedDateTime = Instant.ofEpochMilli(elapsedMillis).atZone(ZoneId.systemDefault());
            this.timeText = String.format(Locale.ROOT, "%02d:%02d", zonedDateTime.getHour(), zonedDateTime.getMinute());
         }

         int computedPosX = Math.max(0, DraggableOverlay.client.getCurrentFps());
         if (this.lastFps != computedPosX) {
            this.lastFps = computedPosX;
            this.fpsText = Integer.toString(computedPosX);
         }

         String text = Shpak.INSTANCE.userProfile.getUsername();
         if (Fonts.SF_BOLD.getStringWidth(text, 6.5F) > 90.0F) {
            while (!text.isEmpty() && Fonts.SF_BOLD.getStringWidth(text + "…", 6.5F) > 90.0F) {
               text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
            }

            text = text + "…";
         }

         this.visibilityAnimation.advance();
         this.visibilityAnimation.animate(1.0, 0.28F, EasingFunctions.easeOutCubic, true);
         float alpha = Math.clamp(this.visibilityAnimation.getValue(), 0.0F, 1.0F);
         float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
         float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
         float height = 18.0F;
         float amount = y + height / 2.0F;
         int color = ArmorStatusOverlay.getTextColor(alpha);
         int computedColor = ArmorStatusOverlay.getSecondaryTextColor(alpha);
         int index = NumberFormatUtil.colorWithAlpha(alpha);
         float computedAmount = 7.0F;
         float textWidth = Fonts.SADNES_LOGO.getStringWidth("s", 7.0F);
         float computedTextWidth = Fonts.HUD_ICONS.getStringWidth("\ue101", 5.5F);
         float firstTextWidth = Fonts.SF_BOLD.getStringWidth(text, 6.5F);
         float secondTextWidth = Fonts.SADNES_LOGO.getStringWidth("\ue001", 6.0F);
         float thirdTextWidth = Fonts.SF_BOLD.getStringWidth(this.fpsText, 6.5F);
         float fourthTextWidth = Fonts.SF_BOLD.getStringWidth("fps", 6.5F);
         float fifthTextWidth = Fonts.SADNES_LOGO.getStringWidth("\ue002", 6.0F);
         float sixthTextWidth = Fonts.SF_BOLD.getStringWidth(this.timeText, 6.5F);
         float width = computedAmount + textWidth + 8.0F + computedTextWidth + 4.0F + firstTextWidth + 8.0F + secondTextWidth + 4.0F + thirdTextWidth + 2.0F + fourthTextWidth + 8.0F + fifthTextWidth + 4.0F + sixthTextWidth + computedAmount;
         hudElementAnchor.elementVisible = true;
         hudElementAnchor.elementSize.set(width, height);
         ArmorStatusOverlay.renderGlowRect(x, y, width, height, alpha, 4.5F);
         float computedY = Fonts.SF_BOLD.getRightAlignedX("0", amount, 6.5F);
         float computedX = x + computedAmount;
         Fonts.SADNES_LOGO.drawCenteredIcon("s", computedX + textWidth / 2.0F, Fonts.SADNES_LOGO.getRightAlignedX("s", amount, 7.0F), 7.0F, index);
         computedX += textWidth + 8.0F;
         Fonts.HUD_ICONS.drawCenteredIcon("\ue101", computedX + computedTextWidth / 2.0F, Fonts.HUD_ICONS.getRightAlignedX("\ue101", amount, 5.5F), 5.5F, index);
         computedX += computedTextWidth + 4.0F;
         Fonts.SF_BOLD.drawString(text, computedX, computedY, 6.5F, color);
         computedX += firstTextWidth + 8.0F;
         Fonts.SADNES_LOGO.drawCenteredIcon("\ue001", computedX + secondTextWidth / 2.0F, Fonts.SADNES_LOGO.getRightAlignedX("\ue001", amount, 6.0F), 6.0F, index);
         computedX += secondTextWidth + 4.0F;
         Fonts.SF_BOLD.drawString(this.fpsText, computedX, computedY, 6.5F, color);
         computedX += thirdTextWidth + 2.0F;
         Fonts.SF_BOLD.drawString("fps", computedX, computedY, 6.5F, computedColor);
         computedX += fourthTextWidth + 8.0F;
         Fonts.SADNES_LOGO.drawCenteredIcon("\ue002", computedX + fifthTextWidth / 2.0F, Fonts.SADNES_LOGO.getRightAlignedX("\ue002", amount, 6.0F), 6.0F, index);
         computedX += fifthTextWidth + 4.0F;
         Fonts.SF_BOLD.drawString(this.timeText, computedX, computedY, 6.5F, color);
      } else {
         this.reset();
         hudElementAnchor.elementVisible = false;
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
      }
   }
}
