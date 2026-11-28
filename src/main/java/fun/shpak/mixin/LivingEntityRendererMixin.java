package fun.shpak.mixin;

import fun.shpak.module.render.SeeInvisiblesModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.module.api.ModuleRegistry;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.system.EntityInvisibilityAccessor;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>
   implements IMinecraft {
   @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void shpak$updateSeeInvisiblesState(T object, S inputObject, float amount, CallbackInfo callback) {
      boolean enabled = this.shpak$shouldRenderInvisible((T)object);
      ((EntityInvisibilityAccessor)inputObject).shpak$setSeeInvisiblesTarget(enabled);
      if (enabled) {
         inputObject.invisible = true;
         inputObject.invisibleToPlayer = false;
      }
   }

   @ModifyConstant(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", constant = @Constant(intValue = 654311423))
   private int shpak$changeInvisibleAlpha(int color, S state, MatrixStack matrices, VertexConsumerProvider vertexConsumerProvider, int index) {
      return ((EntityInvisibilityAccessor)state).shpak$isSeeInvisiblesTarget() ? SeeInvisiblesModule.TRANSLUCENT_WHITE : color;
   }

   @Unique
   private boolean shpak$shouldRenderInvisible(T object) {
      if (object instanceof PlayerEntity playerEntity && fun.shpak.module.api.ModuleRegistry.INSTANCE != null) {
         SeeInvisiblesModule seeInvisiblesModule = ModuleCategoryRegistry.seeInvisiblesModule;
         return seeInvisiblesModule != null && seeInvisiblesModule.isVisible(playerEntity);
      } else {
         return false;
      }
   }

   @Unique
   private PlayerEntity shpak$resolvePlayer(S object) {
      if (object instanceof PlayerEntityRenderState playerEntityRenderState && IMinecraft.mc.world != null) {
         return IMinecraft.mc.world.getEntityById(playerEntityRenderState.id) instanceof PlayerEntity player ? player : null;
      } else {
         return null;
      }
   }
}
