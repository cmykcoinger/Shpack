package fun.shpak.mixin;

import fun.shpak.event.EventGameJoin;
import fun.shpak.event.EventManager;
import fun.shpak.event.EventPreTick;
import fun.shpak.event.EventWorldLoad;
import fun.shpak.module.player.AutoExpModule;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.util.player.BaritoneUnstuckController;
import fun.shpak.util.render.SmoothedFpsCounter;
import fun.shpak.util.player.ItemActionExecutor;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.event.ClientTickStartEvent;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
   @Unique
   private long lastHookTime = Util.getMeasuringTimeNano();
   @Unique
   private int accumulatedCalls = 0;

   @Inject(method = "handleInputEvents()V", at = @At("HEAD"))
   private void attackWindowPre(CallbackInfo callback) {
      if (EventManager.hasListeners(EventPreTick.class)) {
         new EventPreTick(true).dispatch();
      }
   }

   @Inject(method = "handleInputEvents()V", at = @At("HEAD"))
   private void blockHotbarKeys(CallbackInfo callback) {
      if (AutoExpModule.isActive() || fun.shpak.util.player.ItemActionExecutor.isInventoryTransitionActive()) {
         MinecraftClient client = (MinecraftClient)(Object)this;

         for (KeyBinding keyBinding : client.options.hotbarKeys) {
            while (keyBinding.wasPressed()) {
            }
         }
      }
   }

   @Inject(method = "handleInputEvents()V", at = @At("RETURN"))
   private void attackWindowPost(CallbackInfo callback) {
      if (EventManager.hasListeners(EventPreTick.class)) {
         new EventPreTick(false).dispatch();
      }
   }

   @Inject(method = "tick()V", at = @At("HEAD"))
   public void tick(CallbackInfo callback) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      if (EventManager.hasListeners(fun.shpak.event.ClientTickStartEvent.class)) {
         fun.shpak.event.ClientTickStartEvent event = new fun.shpak.event.ClientTickStartEvent();
         EventManager.call(event);
      }

      fun.shpak.util.render.SmoothedFpsCounter.sampleFps();
   }

   @Inject(method = "tick()V", at = @At("RETURN"))
   public void tickEnd(CallbackInfo callback) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      if (EventManager.hasListeners(EventWorldLoad.class)) {
         EventWorldLoad event = new EventWorldLoad();
         EventManager.call(event);
      }

      fun.shpak.util.player.BaritoneUnstuckController.tickUnstuckController();
   }

   @Inject(method = "render(Z)V", at = @At("HEAD"))
   private void render(boolean enabled, CallbackInfo callback) throws InvocationTargetException, IllegalAccessException, InstantiationException {
      if (!EventManager.hasListeners(EventGameJoin.class)) {
         this.lastHookTime = Util.getMeasuringTimeNano();
         this.accumulatedCalls = 0;
      } else {
         long measuringTimeNano = Util.getMeasuringTimeNano();
         long timestamp = measuringTimeNano - this.lastHookTime;
         this.accumulatedCalls += (int)(timestamp / 4166666L);
         this.lastHookTime = this.lastHookTime + this.accumulatedCalls * 4166666L;

         for (this.accumulatedCalls = Math.min(this.accumulatedCalls, 240); this.accumulatedCalls > 0; this.accumulatedCalls--) {
            EventManager.call(new EventGameJoin());
         }
      }
   }

   @Inject(method = "hasOutline(Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
   private void shpak$removeGlowing(Entity entity, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
      if (removalsModule != null && removalsModule.isFogRemoved() && entity instanceof PlayerEntity && entity.isGlowing()) {
         callbackInfoReturnable.setReturnValue(false);
      }
   }

   @Inject(method = "getWindowTitle()Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
   private void shpak$windowTitle(CallbackInfoReturnable<String> callback) {
      callback.setReturnValue("cracked by t.me/readysrs");
   }
}
