package fun.shpak.mixin;

import fun.shpak.util.system.EntityInvisibilityAccessor;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements EntityInvisibilityAccessor {
   @Unique
   private boolean shpak$seeInvisiblesTarget;

   @Override
   public boolean shpak$isSeeInvisiblesTarget() {
      return this.shpak$seeInvisiblesTarget;
   }

   @Override
   public void shpak$setSeeInvisiblesTarget(boolean enabled) {
      this.shpak$seeInvisiblesTarget = enabled;
   }
}
