package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventMotion;
import fun.shpak.event.EventPostTick;
import fun.shpak.manager.rotation.FreeLookController;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.animation.SmoothedDoubleValue;
import fun.shpak.util.system.KeyNameUtil;
import fun.shpak.setting.KeybindSetting;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class FreeLookModule extends Module {
   public static final FreeLookModule INSTANCE = new FreeLookModule();
   public final fun.shpak.setting.KeybindSetting keybindSetting = new fun.shpak.setting.KeybindSetting("Обзор", -1);
   public boolean freelookActive;
   public float freeCameraPitch;
   public float freeCameraYaw;
   public final fun.shpak.util.animation.SmoothedDoubleValue freelookTimer = new fun.shpak.util.animation.SmoothedDoubleValue(280L);

   public FreeLookModule() {
      super("FreeLook", "Свободный обзор не позволяющий сменить траекторию вашего игрока", Category.RENDER);
      this.addSettings(this.keybindSetting);
   }

   @Override
   public void onDisable() {
      this.freelookActive = false;
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.freelookActive = false;
      this.freelookTimer.snapTo(0.0);
      super.onEnable();
   }

   public boolean canFreeLook() {
      return this.isEnabled() && this.freelookActive;
   }

   @EventHandler(priority = 200)
   public void onMotion(EventMotion event) {
      if (this.handleMouseInput(event.getDeltaX(), event.getDeltaY())) {
         event.cancel();
      }
   }

   public float getInterpolatedYaw() {
      float endValue = fun.shpak.manager.rotation.FreeLookController.isEnabled() ? fun.shpak.manager.rotation.FreeLookController.getYaw() : IMinecraft.mc.player.getYaw();
      return this.isEnabled() ? MathHelper.lerpAngleDegrees(1.0F - (float)this.freelookTimer.getValue(), this.freeCameraPitch, endValue) : endValue;
   }

   public void updateCameraRotation(double amount, double delta) {
      this.freeCameraPitch += (float)amount * 0.15F;
      this.freeCameraYaw = Math.max(-90.0F, Math.min(90.0F, this.freeCameraYaw + (float)delta * 0.15F));
   }

   public double clipCameraDistance(Vec3d position, Vec3d inputPosition, double result) {
      if (IMinecraft.mc.world == null) {
         return result;
      }

      double computedResult = result;

      for (int index = 0; index < 8; index++) {
         Vec3d computedPosition = position.add((index & 1) == 0 ? -0.1 : 0.1, (index >> 1 & 1) == 0 ? -0.1 : 0.1, (index >> 2 & 1) == 0 ? -0.1 : 0.1);
         BlockHitResult blockHit = IMinecraft.mc
            .world
            .raycast(new RaycastContext(computedPosition, computedPosition.add(inputPosition.multiply(result)), ShapeType.VISUAL, FluidHandling.NONE, IMinecraft.mc.player));
         if (blockHit.getType() != Type.MISS) {
            computedResult = Math.min(computedResult, blockHit.getPos().distanceTo(position));
         }
      }

      return computedResult;
   }

   public float getInterpolatedPitch() {
      float computedEnabled = fun.shpak.manager.rotation.FreeLookController.isEnabled() ? fun.shpak.manager.rotation.FreeLookController.getPitch() : IMinecraft.mc.player.getPitch();
      return this.isEnabled() ? this.freeCameraYaw + (computedEnabled - this.freeCameraYaw) * (1.0F - (float)this.freelookTimer.getValue()) : computedEnabled;
   }

   public Vec3d getCameraPosition(float amount) {
      Vec3d interpolatedYaw = Vec3d.fromPolar(this.getInterpolatedPitch(), this.getInterpolatedYaw()).multiply(-1.0);
      Vec3d cameraPosVec = IMinecraft.mc.player.getCameraPosVec(amount);
      double remainingSeconds = Math.max(
         this.freelookTimer.getValue(),
         IMinecraft.mc.options != null && IMinecraft.mc.options.getPerspective() != Perspective.FIRST_PERSON ? 1.0 : 0.0
      );
      return cameraPosVec.add(interpolatedYaw.multiply(this.clipCameraDistance(cameraPosVec, interpolatedYaw, 4.0 * remainingSeconds)));
   }

   public boolean isCameraOverrideActive() {
      return this.isEnabled() && IMinecraft.mc.player != null && this.isEnabled();
   }

   public boolean handleMouseInput(double amount, double delta) {
      if (this.isEnabled() && IMinecraft.mc.player != null && KeyNameUtil.isKeyDown(this.keybindSetting.getKeyCode())) {
         if (!this.freelookActive) {
            this.freeCameraPitch = IMinecraft.mc.player.getYaw();
            this.freeCameraYaw = IMinecraft.mc.player.getPitch();
            this.freelookActive = true;
            this.freelookTimer.setTarget(1.0);
         }

         this.updateCameraRotation(amount, delta);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean isEnabled() {
      return this.freelookActive || this.freelookTimer.getValue() > 0.001;
   }

   public float getFreelookProgress() {
      return this.isEnabled() ? (float)this.freelookTimer.getValue() : 0.0F;
   }

   public boolean isFreeLookActive() {
      return this.isCameraOverrideActive() && (float)this.freelookTimer.getValue() > 0.15F;
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.options != null) {
         boolean computedFreelookActive = KeyNameUtil.isKeyDown(this.keybindSetting.getKeyCode());
         if (computedFreelookActive && !this.freelookActive) {
            this.freeCameraPitch = IMinecraft.mc.player.getYaw();
            this.freeCameraYaw = IMinecraft.mc.player.getPitch();
         }

         this.freelookActive = computedFreelookActive;
         this.freelookTimer.setTarget(this.freelookActive ? 1.0 : 0.0);
      }
   }
}
