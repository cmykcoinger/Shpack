package fun.shpak.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import fun.shpak.core.Shpak;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.screen.ChatInputSuggestor;
import net.minecraft.client.gui.screen.ChatInputSuggestor.SuggestionWindow;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.command.CommandSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatInputSuggestor.class)
public abstract class ChatInputSuggestorMixin {
   @Final
   @Shadow
   TextFieldWidget textField;
   @Shadow
   boolean completingSuggestions;
   @Shadow
   private ParseResults<CommandSource> parse;
   @Shadow
   private CompletableFuture<Suggestions> pendingSuggestions;
   @Shadow
   private SuggestionWindow window;

   @Shadow
   protected abstract void showCommandSuggestions();

   @Inject(method = "refresh()V", at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/StringReader;canRead()Z", remap = false), cancellable = true)
   public void refresh(CallbackInfo callbackInfo, @Local StringReader stringReader) {
      String prefix = Shpak.INSTANCE.commandManager.getPrefix();
      if (stringReader.canRead(prefix.length()) && stringReader.getString().startsWith(prefix, stringReader.getCursor())) {
         stringReader.setCursor(stringReader.getCursor() + prefix.length());
         CommandDispatcher commandDispatcher = Shpak.INSTANCE.commandManager.getDispatcher();
         if (this.parse == null) {
            this.parse = commandDispatcher.parse(stringReader, Shpak.INSTANCE.commandManager.getSource());
         }

         int count;
         if ((count = this.textField.getCursor()) >= 1 && (this.window == null || !this.completingSuggestions)) {
            this.pendingSuggestions = commandDispatcher.getCompletionSuggestions(this.parse, count);
            this.pendingSuggestions.thenRun(() -> {
               if (this.pendingSuggestions.isDone()) {
                  this.showCommandSuggestions();
               }
            });
         }

         callbackInfo.cancel();
      }
   }
}
