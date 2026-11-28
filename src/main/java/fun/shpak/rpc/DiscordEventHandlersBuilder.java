package fun.shpak.rpc;

import fun.shpak.util.system.DiscordDisconnectedCallback;
import fun.shpak.util.system.DiscordErrorCallback;
import fun.shpak.util.system.DiscordEventHandlers;
import fun.shpak.util.system.DiscordJoinCallback;
import fun.shpak.util.system.DiscordJoinRequestCallback;
import fun.shpak.util.system.DiscordReadyCallback;
import fun.shpak.util.system.DiscordSpectateCallback;

public class DiscordEventHandlersBuilder {
   public final DiscordEventHandlers handlers = new DiscordEventHandlers();

   public fun.shpak.rpc.DiscordEventHandlersBuilder withErrorHandler(DiscordDisconnectedCallback errored) {
      this.handlers.errored = errored;
      return this;
   }

   public fun.shpak.rpc.DiscordEventHandlersBuilder withReadyHandler(DiscordSpectateCallback ready) {
      this.handlers.ready = ready;
      return this;
   }

   public fun.shpak.rpc.DiscordEventHandlersBuilder withJoinGameHandler(DiscordErrorCallback joinGame) {
      this.handlers.joinGame = joinGame;
      return this;
   }

   public fun.shpak.rpc.DiscordEventHandlersBuilder withSpectateHandler(DiscordJoinRequestCallback spectateGame) {
      this.handlers.spectateGame = spectateGame;
      return this;
   }

   public fun.shpak.rpc.DiscordEventHandlersBuilder withJoinRequestHandler(DiscordJoinCallback joinRequest) {
      this.handlers.joinRequest = joinRequest;
      return this;
   }

   public DiscordEventHandlers build() {
      return this.handlers;
   }

   public fun.shpak.rpc.DiscordEventHandlersBuilder withDisconnectedHandler(DiscordReadyCallback disconnected) {
      this.handlers.disconnected = disconnected;
      return this;
   }
}
