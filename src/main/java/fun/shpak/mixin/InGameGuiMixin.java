package fun.shpak.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventRender2D;
import fun.shpak.module.api.Module;
import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.module.render.FreeLookModule;
import fun.shpak.event.OverlayRenderEvent;
import fun.shpak.ui.ClickGuiScreen;
import fun.shpak.util.IMinecraft;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.SaturationShader;
import fun.shpak.ui.ScoreboardRow;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.number.NumberFormat;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameGuiMixin implements IMinecraft {
   @Shadow
   @Final
   private MinecraftClient client;

   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("TAIL"))
   private void shpak$renderInterface(DrawContext drawContext, RenderTickCounter renderTickCounter, CallbackInfo callback) {
      if (EventManager.hasListeners(EventRender2D.class)) {
         new EventRender2D(drawContext, renderTickCounter.getTickDelta(false)).dispatch();
      }
   }

   @Inject(method = "renderVignetteOverlay(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
   private void renderVignetteOverlay(DrawContext drawContext, Entity entity, CallbackInfo callbackInfo) {
      if (ModuleCategoryRegistry.noVignetteModule.isEnabled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$hideCrosshairWhileFreeLooking(DrawContext drawContext, RenderTickCounter renderTickCounter, CallbackInfo callbackInfo) {
      if (FreeLookModule.INSTANCE.canFreeLook()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "renderStatusEffectOverlay(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$hideVanillaStatusEffects(DrawContext drawContext, RenderTickCounter renderTickCounter, CallbackInfo callbackInfo) {
      callbackInfo.cancel();
   }

   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"))
   private void render(DrawContext context, RenderTickCounter renderTickCounter, CallbackInfo callback) {
      if (IMinecraft.mc.currentScreen instanceof ClickGuiScreen) {
         Render2D.flushDrawContext(context);
      }

      SaturationShader.getInstance().bindSaturationShader();
      if (EventManager.hasListeners(fun.shpak.event.OverlayRenderEvent.class)) {
         new fun.shpak.event.OverlayRenderEvent(context, renderTickCounter.getTickDelta(true)).dispatch();
         if (context != null) {
            context.draw();
         }

         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   @Shadow
   private PlayerEntity getCameraPlayer() {
      return null;
   }

   @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderPatchedScoreboard(DrawContext drawContext, ScoreboardObjective scoreboardObjective, CallbackInfo callback) {
      if (this.shpak$shouldPatchScoreboard()) {
         Scoreboard scoreboard = scoreboardObjective.getScoreboard();
         NumberFormat numberFormatOr = scoreboardObjective.getNumberFormatOr(StyledNumberFormat.RED);
         List<fun.shpak.ui.ScoreboardRow> entries = scoreboard.getScoreboardEntries(scoreboardObjective)
            .stream()
            .filter(scoreboardEntry -> !scoreboardEntry.hidden())
            .sorted(Comparator.comparing(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER))
            .limit(15L)
            .map(inputScoreboardEntry -> {
               Team scoreHolderTeam = scoreboard.getScoreHolderTeam(inputScoreboardEntry.owner());
               Text displayName = this.shpak$patchText(Team.decorateName(scoreHolderTeam, inputScoreboardEntry.name()));
               MutableText text = inputScoreboardEntry.formatted(numberFormatOr);
               int totemCount = this.client.textRenderer.getWidth(text);
               return new fun.shpak.ui.ScoreboardRow(displayName, text, totemCount);
            })
            .toList();
         Text computedDisplayName = this.shpak$patchText(scoreboardObjective.getDisplayName());
         int width = this.client.textRenderer.getWidth(computedDisplayName);
         int index = width;
         int computedWidth = this.client.textRenderer.getWidth(": ");

         for (fun.shpak.ui.ScoreboardRow scoreboardRow : entries) {
            index = Math.max(index, this.client.textRenderer.getWidth(scoreboardRow.displayName) + (scoreboardRow.scoreWidth > 0 ? computedWidth + scoreboardRow.scoreWidth : 0));
         }

         int size = entries.size();
         int computedIndex = size * 9;
         int firstIndex = drawContext.getScaledWindowHeight() / 2 + computedIndex / 3;
         int secondIndex = drawContext.getScaledWindowWidth() - index - 3;
         int thirdIndex = drawContext.getScaledWindowWidth() - 1;
         int textBackgroundColor = this.client.options.getTextBackgroundColor(0.3F);
         int computedTextBackgroundColor = this.client.options.getTextBackgroundColor(0.4F);
         int fourthIndex = firstIndex - size * 9;
         drawContext.fill(secondIndex - 2, fourthIndex - 10, thirdIndex, fourthIndex - 1, computedTextBackgroundColor);
         drawContext.fill(secondIndex - 2, fourthIndex - 1, thirdIndex, firstIndex, textBackgroundColor);
         drawContext.drawText(this.client.textRenderer, computedDisplayName, secondIndex + index / 2 - width / 2, fourthIndex - 9, -1, false);

         for (int fifthIndex = 0; fifthIndex < size; fifthIndex++) {
            fun.shpak.ui.ScoreboardRow inputScoreboardRow = (fun.shpak.ui.ScoreboardRow)entries.get(fifthIndex);
            int sixthIndex = firstIndex - (size - fifthIndex) * 9;
            drawContext.drawText(this.client.textRenderer, inputScoreboardRow.displayName, secondIndex, sixthIndex, -1, false);
            drawContext.drawText(this.client.textRenderer, inputScoreboardRow.scoreText, thirdIndex - inputScoreboardRow.scoreWidth, sixthIndex, -1, false);
         }

         callback.cancel();
      }
   }

   private boolean shpak$shouldPatchScoreboard() {
      return fun.shpak.module.api.ModuleRegistry.INSTANCE == null ? false : this.shpak$isEnabled(ModuleCategoryRegistry.nameProtectModule);
   }

   private boolean shpak$isEnabled(Module module) {
      return module != null && module.isEnabled();
   }

   private Text shpak$patchText(Text value) {
      NameProtectModule module = ModuleCategoryRegistry.nameProtectModule;
      if (!this.shpak$isEnabled(module)) {
         return value;
      }

      Text computedValue = module.protectText(value);
      String string = computedValue.getString();
      if (module.isMaskGrief()) {
         if (string.contains("Анархия-")) {
            string = string.replaceAll("Анархия-\\d+", "cracked by t.me/readysrs");
         }

         if (string.contains("ГРИФ #")) {
            string = string.replaceAll("ГРИФ #\\d+", "cracked by t.me/readysrs");
         }
      }

      return (Text)(string.equals(computedValue.getString()) ? computedValue : Text.literal(string).setStyle(computedValue.getStyle().withColor(TextColor.fromRgb(15557921))));
   }
}
