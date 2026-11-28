package fun.shpak.mixin;

import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DrawContext.class)
public class DrawContextNameProtectMixin {
   @ModifyVariable(method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)I", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private String shpak$patchStringShadow(String result) {
      return this.patch(result);
   }

   @ModifyVariable(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private String shpak$patchString(String result) {
      return this.patch(result);
   }

   private String patch(String result) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE == null) {
         return result;
      }

      NameProtectModule nameProtectModule = ModuleCategoryRegistry.nameProtectModule;
      return nameProtectModule != null && nameProtectModule.isEnabled() ? nameProtectModule.protectString(result) : result;
   }
}
