package fun.shpak.mixin;

import fun.shpak.event.EventManager;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.player.ModuleCategoryRegistry;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.profiler.Profilers;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin implements IMinecraft {
   @Unique
   private void shpak$cancelIfRemoved(String name, CallbackInfo callbackInfo) {
      RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
      if (removalsModule != null && removalsModule.isFeatureRemoved(name)) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "renderParticles(Lnet/minecraft/client/render/FrameGraphBuilder;Lnet/minecraft/client/render/Camera;FLnet/minecraft/client/render/Fog;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderParticles(FrameGraphBuilder frameGraphBuilder, Camera camera, float amount, Fog fog, CallbackInfo callbackInfo) {
      this.shpak$cancelIfRemoved("Частицы", callbackInfo);
   }

   @Inject(method = "renderWeather(Lnet/minecraft/client/render/FrameGraphBuilder;Lnet/minecraft/util/math/Vec3d;FLnet/minecraft/client/render/Fog;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderWeather(FrameGraphBuilder frameGraphBuilder, Vec3d position, float amount, Fog fog, CallbackInfo callbackInfo) {
      this.shpak$cancelIfRemoved("Погода", callbackInfo);
   }

   @Inject(method = "addWeatherParticlesAndSound(Lnet/minecraft/client/render/Camera;)V", at = @At("HEAD"), cancellable = true)
   private void shpak$addWeatherParticlesAndSound(Camera camera, CallbackInfo callbackInfo) {
      this.shpak$cancelIfRemoved("Погода", callbackInfo);
   }

   @Inject(method = "renderClouds(Lnet/minecraft/client/render/FrameGraphBuilder;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/option/CloudRenderMode;Lnet/minecraft/util/math/Vec3d;FIF)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderClouds(
      FrameGraphBuilder frameGraphBuilder, Matrix4f projectionMatrix, Matrix4f inputProjectionMatrix, CloudRenderMode cloudRenderMode, Vec3d position, float amount, int index, float inputAmount, CallbackInfo callbackInfo
   ) {
      this.shpak$cancelIfRemoved("Облака", callbackInfo);
   }

   @Inject(method = "renderBlockEntities(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/render/Camera;F)V", at = @At("HEAD"), cancellable = true)
   private void shpak$renderBlockEntities(MatrixStack matrices, Immediate immediate, Immediate inputImmediate, Camera camera, float amount, CallbackInfo callbackInfo) {
      this.shpak$cancelIfRemoved("Блок-сущности", callbackInfo);
   }

   @ModifyVariable(method = "render(Lnet/minecraft/client/util/ObjectAllocator;Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/GameRenderer;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private boolean shpak$modifyRenderBlockOutline(boolean enabled) {
      return ModuleCategoryRegistry.blockOverlayModule != null
            && ModuleCategoryRegistry.blockOverlayModule.isEnabled()
            && !ModuleCategoryRegistry.blockOverlayModule.isRainbowEnabled()
         ? false
         : enabled;
   }

   @Inject(method = "render(Lnet/minecraft/client/util/ObjectAllocator;Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/GameRenderer;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", at = @At("RETURN"))
   private void render(
      ObjectAllocator objectAllocator, RenderTickCounter renderTickCounter, boolean enabled, Camera camera, GameRenderer gameRenderer, Matrix4f positionMatrix, Matrix4f projectionMatrix, CallbackInfo callback
   ) {
      if (EventManager.hasListeners(EventRender3D.class)) {
         Profilers.get().swap("shpak_renderWorld");
         MatrixStack matrices = new MatrixStack();
         matrices.multiplyPositionMatrix(positionMatrix);
         new EventRender3D(matrices, positionMatrix, projectionMatrix, camera, renderTickCounter.getTickDelta(false)).dispatch();
      }
   }
}
