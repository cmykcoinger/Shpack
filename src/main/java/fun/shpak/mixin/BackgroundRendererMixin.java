package fun.shpak.mixin;

import fun.shpak.module.render.CustomFOGModule;
import fun.shpak.module.render.CustomWorldModule;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.SodiumFogCompatUtil;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.render.BackgroundRenderer.FogType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
   @Inject(method = "getFogModifier(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/client/render/BackgroundRenderer$StatusEffectFogModifier;", at = @At("HEAD"), cancellable = true)
   private static void shpak$getFogModifier(Entity entity, float amount, CallbackInfoReturnable<Object> callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         RemovalsModule removalsModule = ModuleCategoryRegistry.removalsModule;
         if (removalsModule != null && removalsModule.isFeatureRemoved("Плохие эффекты")) {
            callback.setReturnValue(null);
         }
      }
   }

   @Inject(method = "getFogColor(Lnet/minecraft/client/render/Camera;FLnet/minecraft/client/world/ClientWorld;IF)Lorg/joml/Vector4f;", at = @At("RETURN"), cancellable = true)
   private static void shpak$getFogColor(Camera camera, float amount, ClientWorld world, int index, float inputAmount, CallbackInfoReturnable<Vector4f> callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         CustomWorldModule customWorldModule = ModuleCategoryRegistry.customWorldModule;
         if (customWorldModule != null && customWorldModule.isCustomFogEnabled()) {
            if (customWorldModule.getFogColorMode().is("Тема") || ModuleCategoryRegistry.skyModule != null && ModuleCategoryRegistry.skyModule.isEnabled()) {
               int color = customWorldModule.getSkyFogColor((Vector4f)callback.getReturnValue());
               callback.setReturnValue(
                  new Vector4f(TextRenderHelper.getRedFloat(color), TextRenderHelper.getGreenFloat(color), TextRenderHelper.getBlueFloat(color), 1.0F)
               );
            }
         }
      }
   }

   @Inject(method = "applyFog(Lnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/BackgroundRenderer$FogType;Lorg/joml/Vector4f;FZF)Lnet/minecraft/client/render/Fog;", at = @At("RETURN"), cancellable = true)
   private static void shpak$applyFog(Camera camera, FogType fogType, Vector4f vector4f, float amount, boolean enabled, float inputAmount, CallbackInfoReturnable<Fog> callback) {
      if (fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         CustomWorldModule customWorldModule = ModuleCategoryRegistry.customWorldModule;
         if (customWorldModule != null && customWorldModule.isCustomFogEnabled()) {
            SodiumFogCompatUtil.disableFogOcclusion();
            float timeSpeed = customWorldModule.getTimeSpeed();
            float computedAmount = Math.max(16.0F, amount - 16.0F);
            float firstAmount = Math.min(computedAmount, Math.max(12.0F, timeSpeed));
            float fogDensityFactor = fogType == FogType.FOG_SKY ? 0.0F : Math.max(0.0F, firstAmount * customWorldModule.getFogDensityFactor());
            int color = customWorldModule.getSkyFogColor(vector4f);
            callback.setReturnValue(
               new Fog(
                  fogDensityFactor,
                  firstAmount,
                  FogShape.CYLINDER,
                  TextRenderHelper.getRedFloat(color),
                  TextRenderHelper.getGreenFloat(color),
                  TextRenderHelper.getBlueFloat(color),
                  customWorldModule.getFogAlphaFactor()
               )
            );
         } else {
            SodiumFogCompatUtil.restore();
            CustomFOGModule customFOGModule = ModuleCategoryRegistry.customFogModule;
            if (customFOGModule != null && customFOGModule.shouldRemoveVanillaFog()) {
               callback.setReturnValue(new Fog(amount * 2.0F, amount * 4.0F, FogShape.CYLINDER, vector4f.x, vector4f.y, vector4f.z, 0.0F));
            }
         }
      }
   }
}
