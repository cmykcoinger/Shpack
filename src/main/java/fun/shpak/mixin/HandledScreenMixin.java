package fun.shpak.mixin;

import fun.shpak.module.misc.AucHelperModule;
import fun.shpak.module.player.ItemScrollerModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
   @Shadow
   @Nullable
   protected abstract Slot getSlotAt(double amount, double inputAmount);

   @Shadow
   protected abstract void onMouseClick(@Nullable Slot nullableSlot, int index, int inputIndex, SlotActionType slotActionType);

   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("TAIL"))
   private void shpak$aucHelperOverlay(DrawContext drawContext, int index, int inputIndex, float amount, CallbackInfo callback) {
      AucHelperModule.INSTANCE.renderPriceHighlights((HandledScreen<?>)(Object)this, drawContext);
   }

   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("HEAD"))
   private void onRender(DrawContext drawContext, int index, int inputIndex, float amount, CallbackInfo callback) {
      MinecraftClient instance = MinecraftClient.getInstance();
      ItemScrollerModule itemScrollerModule = ItemScrollerModule.INSTANCE;
      if (itemScrollerModule.isEnabled() && instance.player != null && instance.interactionManager != null) {
         long window = instance.getWindow().getHandle();
         boolean enabled = GLFW.glfwGetMouseButton(window, 0) == 1;
         boolean computedEnabled = GLFW.glfwGetKey(window, 340) == 1 || GLFW.glfwGetKey(window, 344) == 1;
         if (enabled && computedEnabled) {
            Slot slotAt = this.getSlotAt(index, inputIndex);
            if (slotAt != null && slotAt.hasStack()) {
               if (itemScrollerModule.tryAcquireTransferDelay()) {
                  this.onMouseClick(slotAt, slotAt.id, 0, SlotActionType.QUICK_MOVE);
               }
            }
         } else {
            itemScrollerModule.resetDelay();
         }
      }
   }
}
