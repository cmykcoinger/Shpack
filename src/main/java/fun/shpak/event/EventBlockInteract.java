package fun.shpak.event;

import fun.shpak.event.CancellableEvent;

public class EventBlockInteract extends fun.shpak.event.CancellableEvent {
   public final EventBlockInteract.Type interactType;

   public EventBlockInteract(EventBlockInteract.Type inputInteractType) {
      this.interactType = inputInteractType;
   }

   public boolean isPre() {
      return this.interactType == EventBlockInteract.Type.PRE;
   }

   public EventBlockInteract.Type getInteractType() {
      return this.interactType;
   }

   public boolean isPost() {
      return this.interactType == EventBlockInteract.Type.POST;
   }

   public enum Type {
      PRE,
      POST;
   }
}
