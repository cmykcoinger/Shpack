package fun.shpak.mixin;

import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.KeyNameUtil;
import fun.shpak.util.system.NetworkChannelHelper;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Keyboard.class)
public class KeyboardMixin implements IMinecraft {
   @Inject(method = "onKey(JIIII)V", at = @At("HEAD"))
   public void onKey(long keyCode, int posY, int inputKeyCode, int firstKeyCode, int secondKeyCode, CallbackInfo callback) {
      if (IMinecraft.mc.currentScreen == null) {
         KeyNameUtil.onKeyboardInput(posY, firstKeyCode);
      }
   }

   @Inject(method = "processF3(I)Z", at = @At("RETURN"))
   private void processF3(int index, CallbackInfoReturnable<Boolean> callback) {
      if (index == 65 && (Boolean)callback.getReturnValue()) {
         new NetworkChannelHelper().dispatch();
      }
   }
}
