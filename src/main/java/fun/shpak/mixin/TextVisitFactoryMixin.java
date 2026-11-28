package fun.shpak.mixin;

import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(TextVisitFactory.class)
public class TextVisitFactoryMixin {
   @ModifyArg(
      method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/text/TextVisitFactory;visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
         ordinal = 0
      ),
      index = 0
   )
   private static String shpak$patchVisitedText(String result) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE == null) {
         return result;
      }

      NameProtectModule nameProtectModule = ModuleCategoryRegistry.nameProtectModule;
      return nameProtectModule != null && nameProtectModule.isEnabled() ? nameProtectModule.protectString(result) : result;
   }
}
