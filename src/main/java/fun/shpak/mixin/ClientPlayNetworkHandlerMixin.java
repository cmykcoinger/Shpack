package fun.shpak.mixin;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.shpak.core.Shpak;
import fun.shpak.event.EventPacket;
import fun.shpak.util.ChatUtil;
import fun.shpak.util.player.BaritoneUnstuckController;
import fun.shpak.manager.BotSessionManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
   @Shadow
   private ClientWorld world;

   @Inject(method = "sendChatMessage(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
   public void sendChatMessage(@NotNull String notNullString, CallbackInfo callback) {
      if (notNullString.startsWith(Shpak.INSTANCE.commandManager.getPrefix())) {
         try {
            Shpak.INSTANCE
               .commandManager
               .getDispatcher()
               .execute(notNullString.substring(Shpak.INSTANCE.commandManager.getPrefix().length()), Shpak.INSTANCE.commandManager.getSource());
         } catch (CommandSyntaxException exception) {
            ChatUtil.sendMessage(Formatting.RED + "Ошибка в использовании!");
         }

         callback.cancel();
      }
   }

   @Inject(method = "onEntityVelocityUpdate(Lnet/minecraft/network/packet/s2c/play/EntityVelocityUpdateS2CPacket;)V", at = @At("HEAD"), cancellable = true)
   private void onVelocityUpdate(EntityVelocityUpdateS2CPacket packet, CallbackInfo callback) {
      EventPacket event = new EventPacket(packet, EventPacket.Direction.RECEIVE);
      event.dispatch();
      if (event.isCancelled()) {
         callback.cancel();
      }
   }

   @Inject(method = "onExplosion(Lnet/minecraft/network/packet/s2c/play/ExplosionS2CPacket;)V", at = @At("HEAD"), cancellable = true)
   private void onExplosion(ExplosionS2CPacket packet, CallbackInfo callback) {
      EventPacket event = new EventPacket(packet, EventPacket.Direction.RECEIVE);
      event.dispatch();
      if (event.isCancelled()) {
         callback.cancel();
      }
   }

   @Inject(method = "onEntityPositionSync(Lnet/minecraft/network/packet/s2c/play/EntityPositionSyncS2CPacket;)V", at = @At("HEAD"), cancellable = true)
   private void onEntityPositionSync(EntityPositionSyncS2CPacket entityPositionSyncS2CPacket, CallbackInfo callbackInfo) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (this.world == null || minecraftClient.player == null || minecraftClient.world == null) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "onGameMessage(Lnet/minecraft/network/packet/s2c/play/GameMessageS2CPacket;)V", at = @At("HEAD"))
   private void onGameMessage(GameMessageS2CPacket gameMessageS2CPacket, CallbackInfo callback) {
      fun.shpak.util.player.BaritoneUnstuckController.onServerMessage(gameMessageS2CPacket.content().getString());
   }

   @Inject(method = "onGameJoin(Lnet/minecraft/network/packet/s2c/play/GameJoinS2CPacket;)V", at = @At("HEAD"))
   private void onGameJoin(GameJoinS2CPacket gameJoinS2CPacket, CallbackInfo callback) {
      fun.shpak.manager.BotSessionManager.clearConnectionInProgress();
   }
}
