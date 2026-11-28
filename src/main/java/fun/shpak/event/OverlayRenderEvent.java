package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.client.gui.DrawContext;

public class OverlayRenderEvent extends fun.shpak.event.CancellableEvent {
   public final DrawContext context;
   public final float partialTicks;

   public OverlayRenderEvent(DrawContext inputContext, float inputPartialTicks) {
      this.context = inputContext;
      this.partialTicks = inputPartialTicks;
   }

   public float getPartialTicks() {
      return this.partialTicks;
   }

   public DrawContext getContext() {
      return this.context;
   }
}
