package fun.shpak.event;

import fun.shpak.event.CancellableEvent;
import net.minecraft.client.gui.DrawContext;

public final class EventRender2D extends fun.shpak.event.CancellableEvent {
   public final DrawContext drawContext;
   public final float partialTicks;

   public EventRender2D(DrawContext drawContext, float inputPartialTicks) {
      this.drawContext = drawContext;
      this.partialTicks = inputPartialTicks;
   }

   public DrawContext getDrawContext() {
      return this.drawContext;
   }

   public float getPartialTicks() {
      return this.partialTicks;
   }
}
