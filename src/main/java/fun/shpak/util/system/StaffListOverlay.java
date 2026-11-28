package fun.shpak.util.system;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.world.EmptyBlockView;
import net.minecraft.world.gen.heightprovider.TrapezoidHeightProvider;

import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.ScissorUtil;
import fun.shpak.util.system.StaffListOverlay.StaffPrefix;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

public final class StaffListOverlay implements DraggableOverlay {
   public final Map<UUID, StaffListOverlay.StaffEntry> staffEntriesMap = new LinkedHashMap<>();
   public final List<StaffListOverlay.StaffEntry> staffEntries = new ArrayList<>();
   public final Set<UUID> onlineStaffIds = new HashSet<>();
   public final AnimationModel yAnim = new AnimationModel();
   public final AnimationModel yAnim2 = new AnimationModel();
   public final Pattern STAFF_PREFIX_PATTERN = Pattern.compile(
      "(?iu)(?<![\\p{L}\\p{N}_])(?:helper|хелпер|помощник|moderator|moder|mod|модератор|модер|мод|administrator|admin|администратор|админ|curator|куратор|owner|владелец|создатель|support|поддержка|trainee|стаж[её]р|staff)(?:\\+)?(?![\\p{L}\\p{N}_])"
   );
   public ClientPlayNetworkHandler clientPlayNetworkHandler;
   public ClientWorld clientWorld;
   public int lastStaffCheckTick = -1;
   public boolean staffListEmpty;

   public void reset() {
      this.staffEntriesMap.clear();
      this.staffEntries.clear();
      this.onlineStaffIds.clear();
      this.yAnim.setValue(23.0);
      this.yAnim2.setValue(0.0);
      this.staffListEmpty = false;
      this.clientPlayNetworkHandler = null;
      this.clientWorld = null;
      this.lastStaffCheckTick = -1;
   }

   public void collectOnlineStaff() {
      ClientPlayNetworkHandler computedClientPlayNetworkHandler = DraggableOverlay.client.getNetworkHandler();
      if (DraggableOverlay.client.player != null && DraggableOverlay.client.world != null && computedClientPlayNetworkHandler != null) {
         if (computedClientPlayNetworkHandler != this.clientPlayNetworkHandler || DraggableOverlay.client.world != this.clientWorld) {
            this.reset();
            this.clientPlayNetworkHandler = computedClientPlayNetworkHandler;
            this.clientWorld = DraggableOverlay.client.world;
         }

         if (this.lastStaffCheckTick < 0
            || DraggableOverlay.client.player.age < this.lastStaffCheckTick
            || DraggableOverlay.client.player.age - this.lastStaffCheckTick >= 4) {
            this.lastStaffCheckTick = DraggableOverlay.client.player.age;
            this.staffEntriesMap.values().forEach(staffEntry -> staffEntry.active = false);
            this.onlineStaffIds.clear();

            for (PlayerListEntry playerListEntry : computedClientPlayNetworkHandler.getListedPlayerListEntries()) {
               this.onlineStaffIds.add(playerListEntry.getProfile().getId());
            }

            for (PlayerListEntry playerEntry : computedClientPlayNetworkHandler.getPlayerList()) {
               UUID profile = playerEntry.getProfile().getId();
               if (!profile.equals(DraggableOverlay.client.player.getUuid())) {
                  String text = playerEntry.getProfile().getName();
                  Team scoreboardTeam = playerEntry.getScoreboardTeam();
                  StaffPrefix state = scoreboardTeam == null ? null : this.getDisplayName(scoreboardTeam.getPrefix(), null);
                  if (state == null && scoreboardTeam != null) {
                     state = this.getDisplayName(scoreboardTeam.getSuffix(), null);
                  }

                  if (state == null) {
                     state = this.getDisplayName(playerEntry.getDisplayName(), text);
                  }

                  if (state != null) {
                     StaffListOverlay.StaffEntry computedStaffEntry = this.staffEntriesMap.computeIfAbsent(profile, uuid -> new StaffListOverlay.StaffEntry());
                     computedStaffEntry.playerEntry = playerEntry;
                     computedStaffEntry.displayName = text;
                     computedStaffEntry.prefix = state;
                     int posX = !this.onlineStaffIds.contains(profile) ? 0 : (playerEntry.getGameMode() == GameMode.SPECTATOR ? 1 : 2);
                     if (computedStaffEntry.sortIndex != posX) {
                        computedStaffEntry.scaleAnimation.advance();

                        int currentColor = switch (posX) {
                           case 0 -> -828568;
                           case 1 -> -735142;
                           default -> -10036589;
                        };
                        if (computedStaffEntry.sortIndex < 0) {
                           computedStaffEntry.currentColor = currentColor;
                           computedStaffEntry.targetColor = currentColor;
                           computedStaffEntry.scaleAnimation.setValue(1.0);
                           computedStaffEntry.vanishAnim.setValue(1.0);
                        } else {
                           computedStaffEntry.currentColor = NumberFormatUtil.getColor(computedStaffEntry.currentColor, computedStaffEntry.targetColor, computedStaffEntry.scaleAnimation.getValue());
                           computedStaffEntry.targetColor = currentColor;
                           computedStaffEntry.scaleAnimation.setValue(0.0);
                           computedStaffEntry.scaleAnimation.animateEasing(1.0, 0.24F, EasingFunctions.easeInOutSine);
                           computedStaffEntry.vanishAnim.setValue(0.0);
                           computedStaffEntry.vanishAnim.animateEasing(1.0, 0.42F, EasingFunctions.easeOutCubic);
                        }

                        computedStaffEntry.sortIndex = posX;
                     }

                     computedStaffEntry.active = true;
                  }
               }
            }
         }
      } else {
         this.reset();
      }
   }

   public void render(HudElementAnchor hudElementAnchor, float width) {
      this.staffEntries.clear();
      this.staffEntries.addAll(this.staffEntriesMap.values());
      int index = 0;
      long elapsedMillis = StopwatchTimer.getElapsedMillis();
      Iterator iterator = this.staffEntries.iterator();

      while (iterator.hasNext()) {
         StaffListOverlay.StaffEntry staffEntry = (StaffListOverlay.StaffEntry)iterator.next();
         staffEntry.alphaAnimation.advance();
         staffEntry.slideAnim.advance();
         staffEntry.yAnim.advance();
         staffEntry.scaleAnimation.advance();
         staffEntry.vanishAnim.advance();
         if (staffEntry.active != staffEntry.active2) {
            staffEntry.active2 = staffEntry.active;
            staffEntry.wasActive = staffEntry.active;
            if (staffEntry.active) {
               long value = staffEntry.alphaAnimation.getValue() > 0.01F ? 0L : Math.min(index++ * 20L, 70L);
               if (!staffEntry.exiting) {
                  float amount = this.staffEntries.indexOf(staffEntry) * 11.0F;

                  for (StaffListOverlay.StaffEntry firstStaffEntry : this.staffEntries) {
                     if (firstStaffEntry != staffEntry
                        && firstStaffEntry.exiting
                        && firstStaffEntry.alphaAnimation.getValue() > 0.01F
                        && Math.abs(firstStaffEntry.yAnim.getValue() - amount) < 8.0F) {
                        value = Math.max(value, 70L);
                        break;
                     }
                  }
               }

               staffEntry.exitAtMillis = elapsedMillis + value;
            } else {
               staffEntry.alphaAnimation.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
               staffEntry.slideAnim.animateEasing(0.0, 0.12F, EasingFunctions.easeInCubic);
            }
         }

         if (staffEntry.wasActive && elapsedMillis >= staffEntry.exitAtMillis) {
            staffEntry.wasActive = false;
            staffEntry.alphaAnimation.animateEasing(1.0, 0.15F, EasingFunctions.easeOutCubic);
            staffEntry.slideAnim.animateEasing(1.0, 0.22F, EasingFunctions.easeOutQuint);
         }

         if (!staffEntry.active && !staffEntry.alphaAnimation.isAnimating() && !staffEntry.slideAnim.isAnimating() && staffEntry.alphaAnimation.getValue() <= 0.01F) {
            this.staffEntriesMap.remove(staffEntry.playerEntry.getProfile().getId());
            iterator.remove();
         }
      }

      boolean enabled = DraggableOverlay.client.currentScreen instanceof ChatScreen;
      int computedIndex = !enabled && this.staffEntries.isEmpty() ? 0 : 1;
      this.yAnim2.advance();
      this.yAnim2.animate(computedIndex != 0 ? 1.0 : 0.0, computedIndex != 0 ? 0.2F : 0.14F, computedIndex != 0 ? EasingFunctions.easeOutCubic : EasingFunctions.easeInCubic, true);
      float alpha = Math.clamp(this.yAnim2.getValue(), 0.0F, 1.0F);
      hudElementAnchor.elementVisible = ((((computedIndex == 0 && !this.yAnim2.isAnimating() && !(alpha > 0.01F) ? 0 : 1)) & 1) != 0);
      if (!hudElementAnchor.elementVisible) {
         hudElementAnchor.elementSize.set(0.0F, 0.0F);
         this.staffListEmpty = false;
      } else {
         for (int firstIndex = 0; firstIndex < this.staffEntries.size(); firstIndex++) {
            StaffListOverlay.StaffEntry computedStaffEntry = this.staffEntries.get(firstIndex);
            if (!computedStaffEntry.exiting) {
               computedStaffEntry.yAnim.setValue(firstIndex * 11.0F);
               computedStaffEntry.exiting = true;
            } else {
               computedStaffEntry.yAnim.animate(firstIndex * 11.0F, 0.18F, EasingFunctions.easeOutCubic, true);
            }
         }

         if (!this.staffListEmpty) {
            this.yAnim.setValue(23.0);
            this.staffListEmpty = true;
         }

         this.yAnim.advance();
         this.yAnim.animate(23.0F + this.staffEntries.size() * 11.0F, 0.2F, EasingFunctions.easeOutCubic, true);
         float x = Math.round(hudElementAnchor.targetPos.x * 2.0F) / 2.0F;
         float y = Math.round(hudElementAnchor.targetPos.y * 2.0F) / 2.0F;
         float height = this.yAnim.getValue();
         float computedY = x + width - 8.25F;
         hudElementAnchor.elementSize.set(width, height);
         ArmorStatusOverlay.renderWatermarkBackground(x, y, width, height, alpha);
         Fonts.SF_BOLD.drawString("Staffs", x + 6.0F, y + 6.0F, 6.2F, ArmorStatusOverlay.getTextColor(alpha));
         float fontSize = 7.5F * (0.9F + 0.1F * alpha);
         Fonts.fontBold2.drawCenteredIcon("\ue209", computedY, y + 9.25F - fontSize / 2.0F, fontSize, NumberFormatUtil.colorWithAlpha(alpha));
         if (!this.staffEntries.isEmpty()) {
            ScissorUtil.pushRoundedScissor(x + 4.0F, y + 18.0F, width - 8.0F, Math.max(0.0F, height - 20.0F), 2.0F);

            try {
               for (StaffListOverlay.StaffEntry secondStaffEntry : this.staffEntries) {
                  float computedValue = alpha * Math.clamp(secondStaffEntry.alphaAnimation.getValue(), 0.0F, 1.0F);
                  if (!(computedValue <= 0.001F)) {
                     float firstValue = Math.clamp(secondStaffEntry.slideAnim.getValue(), 0.0F, 1.0F);
                     float secondValue = y + 18.0F + secondStaffEntry.yAnim.getValue();
                     float computedAmount = 8.0F * (0.82F + 0.18F * (float)EasingFunctions.easeOutBackAlt.ease(firstValue));
                     float firstAmount = x + 10.0F - 7.0F * (1.0F - firstValue) - computedAmount / 2.0F;
                     float secondAmount = secondValue + 7.4F - computedAmount / 2.0F;
                     Identifier skinTextures = secondStaffEntry.playerEntry.getSkinTextures().texture();
                     Render2D.drawTexturedRectFiltered(
                        skinTextures, firstAmount, secondAmount, computedAmount, computedAmount, 0.125F, 0.125F, 0.25F, 0.25F, NumberFormatUtil.getHeight(255, computedValue), computedAmount / 2.0F
                     );
                     if (secondStaffEntry.playerEntry.shouldShowHat()) {
                        Render2D.drawTexturedRectFiltered(
                           skinTextures, firstAmount, secondAmount, computedAmount, computedAmount, 0.625F, 0.125F, 0.75F, 0.25F, NumberFormatUtil.getHeight(255, computedValue), computedAmount / 2.0F
                        );
                     }

                     float thirdAmount = x + 17.0F - 7.0F * (1.0F - firstValue);
                     String text = secondStaffEntry.prefix.text();
                     if (Fonts.SF_BOLD.getStringWidth(text, 5.6F) > width - 55.0F) {
                        while (!text.isEmpty() && Fonts.SF_BOLD.getStringWidth(text + "…", 5.6F) > width - 55.0F) {
                           text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
                        }

                        text = text + "…";
                     }

                     float textWidth = Fonts.SF_BOLD.getStringWidth(text, 5.6F);
                     float computedX = computedY - 8.0F - textWidth + 4.0F * (1.0F - firstValue);
                     Fonts.SF_BOLD
                        .drawCenteredText(secondStaffEntry.displayName, thirdAmount, secondValue + 4.0F, Math.max(0.0F, computedX - thirdAmount - 4.0F), ArmorStatusOverlay.getTextColor(computedValue), 5.6F);
                     Fonts.SF_BOLD.drawString(text, computedX, secondValue + 4.0F, 5.6F, NumberFormatUtil.getWidth(secondStaffEntry.prefix.color(), computedValue));
                     int color = NumberFormatUtil.getColor(secondStaffEntry.currentColor, secondStaffEntry.targetColor, secondStaffEntry.scaleAnimation.getValue());
                     float thirdValue = (float)Math.sin(Math.PI * Math.clamp(secondStaffEntry.vanishAnim.getValue(), 0.0F, 1.0F));
                     float computedColor = 2.0F * (0.55F + 0.45F * firstValue) + 0.45F * thirdValue;
                     Render2D.drawRect(computedY - computedColor, secondValue + 7.4F - computedColor, computedColor * 2.0F, computedColor * 2.0F, NumberFormatUtil.getWidth(color, computedValue), computedColor);
                  }
               }
            } finally {
               ScissorUtil.popScissor();
            }
         }
      }
   }

   public StaffPrefix getDisplayName(Text text, String inputText) {
      if (text != null && !text.getString().isBlank()) {
         String result = NumberFormatUtil.stripFormatting(text.getString());
         if (result != null && !result.isBlank()) {
            result = containsWholeName(result, inputText);
            Matcher matcher = this.STAFF_PREFIX_PATTERN.matcher(result);
            if (!matcher.find()) {
               return null;
            }

            int[] intValues = new int[]{0};
            int[] computedIntValues = new int[]{-1917707};
            int index = matcher.start();
            text.asOrderedText().accept((inputIndex, style, firstIndex) -> {
               if (intValues[0] <= index && intValues[0] + Character.charCount(firstIndex) > index && style.getColor() != null) {
                  computedIntValues[0] = 0xFF000000 | style.getColor().getRgb();
               }

               intValues[0] += Character.charCount(firstIndex);
               return intValues[0] <= index;
            });
            return new StaffPrefix(matcher.group(), computedIntValues[0]);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static String containsWholeName(String result, String text) {
      if (text != null && !text.isEmpty()) {
         String computedText = result.toLowerCase(Locale.ROOT);
         String firstText = text.toLowerCase(Locale.ROOT);
         int index = computedText.indexOf(firstText);
         if (index < 0) {
            return result;
         }

         StringBuilder builder = new StringBuilder(result);

         while (index >= 0) {
            for (int computedIndex = index; computedIndex < index + firstText.length(); computedIndex++) {
               builder.setCharAt(computedIndex, ' ');
            }

            index = computedText.indexOf(firstText, index + firstText.length());
         }

         return builder.toString();
      } else {
         return result;
      }
   }

   public static final class StaffEntry {
      public final AnimationModel alphaAnimation = new AnimationModel();
      public final AnimationModel slideAnim = new AnimationModel();
      public final AnimationModel yAnim = new AnimationModel();
      public final AnimationModel scaleAnimation = new AnimationModel();
      public final AnimationModel vanishAnim = new AnimationModel();
      public PlayerListEntry playerEntry;
      public String displayName;
      public StaffPrefix prefix;
      public int sortIndex = -1;
      public int currentColor;
      public int targetColor;
      public boolean active;
      public boolean active2;
      public boolean wasActive;
      public boolean exiting;
      public long exitAtMillis;

      public StaffEntry() {
         this.alphaAnimation.setValue(0.0);
         this.slideAnim.setValue(0.0);
         this.yAnim.setValue(0.0);
         this.scaleAnimation.setValue(1.0);
         this.vanishAnim.setValue(1.0);
      }
   }

    public record StaffPrefix(String text, int color) {
   }
}
