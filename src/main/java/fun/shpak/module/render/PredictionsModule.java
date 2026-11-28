package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender2D;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.system.AnimationModel;
import fun.shpak.util.system.ArmorStatusOverlay;
import fun.shpak.util.system.EasingFunctions;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

public class PredictionsModule extends Module {
   public static final PredictionsModule INSTANCE = new PredictionsModule();
   public final fun.shpak.setting.MultiToggleSetting predictionMode = new fun.shpak.setting.MultiToggleSetting(
      "Предметы",
      new BooleanSetting("Арбалет", true),
      new BooleanSetting("Трезубец", true),
      new BooleanSetting("Перка", true),
      new BooleanSetting("Сплеш зелье", true)
   );
   public final Map<Integer, PredictionsModule.PredictionEntry> predictionEntryMap = new HashMap<>();
   public final Matrix4f matrix4f = new Matrix4f();
   public Vec3d predictedPos = Vec3d.ZERO;

   public PredictionsModule() {
      super("Predictions", "Отображает метку падения снарядов в мире", Category.RENDER);
      this.addSettings(this.predictionMode);
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      this.matrix4f.set(event.getProjectionMatrix()).mul(event.getPositionMatrix());
      this.predictedPos = event.getCamera().getPos();
   }

   public Vector2f calculateScreenPos(Vec3d position) {
      if (this.predictedPos == null) {
         return null;
      }

      Vector4f vector4f = new Vector4f((float)(position.x - this.predictedPos.x), (float)(position.y - this.predictedPos.y), (float)(position.z - this.predictedPos.z), 1.0F);
      this.matrix4f.transform(vector4f);
      return Float.isFinite(vector4f.w) && !(vector4f.w <= 0.001F) && !(Math.abs(vector4f.x / vector4f.w) > 1.5F) && !(Math.abs(vector4f.y / vector4f.w) > 1.5F)
         ? new Vector2f(
            (vector4f.x / vector4f.w + 1.0F) * IMinecraft.mc.getWindow().getFramebufferWidth() * 0.25F,
            (1.0F - vector4f.y / vector4f.w) * IMinecraft.mc.getWindow().getFramebufferHeight() * 0.25F
         )
         : null;
   }

   public PredictionsModule.PredictionResult simulateTrajectory(Entity entity, double amount) {
      Vec3d vec3d = entity.getPos();
      Vec3d velocity = entity.getVelocity();

      for (int index = 0; index < 200 && vec3d.y > IMinecraft.mc.world.getBottomY(); index++) {
         Vec3d position = vec3d.add(velocity);
         BlockHitResult blockHitResult = IMinecraft.mc.world.raycast(new RaycastContext(vec3d, position, ShapeType.COLLIDER, FluidHandling.NONE, entity));
         if (blockHitResult.getType() == Type.BLOCK) {
            return new PredictionsModule.PredictionResult(blockHitResult.getPos(), index + 1);
         }

         vec3d = position;
         velocity = velocity.multiply(0.99).subtract(0.0, amount, 0.0);
      }

      return new PredictionsModule.PredictionResult(vec3d, 200);
   }

   @EventHandler
   public void onRender2D(EventRender2D event) {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         this.predictionEntryMap.values().forEach(predictionEntry -> predictionEntry.onGround = false);
         long lastTick = IMinecraft.mc.world.getTime();
         float renderTickCounter = IMinecraft.mc.getRenderTickCounter().getTickDelta(false);

         for (Entity entity : IMinecraft.mc.world.getEntities()) {
            if (entity.isAlive() && !entity.isOnGround() && !(entity.getVelocity().lengthSquared() < 0.001)) {
               ItemStack itemStack = null;
               double computedAmount = 0.05;
               if (entity instanceof TridentEntity && this.predictionMode.get("Трезубец")) {
                  itemStack = Items.TRIDENT.getDefaultStack();
               } else if (entity instanceof PersistentProjectileEntity && !(entity instanceof TridentEntity) && this.predictionMode.get("Арбалет")) {
                  itemStack = Items.CROSSBOW.getDefaultStack();
               } else if (entity instanceof EnderPearlEntity && this.predictionMode.get("Перка")) {
                  itemStack = Items.ENDER_PEARL.getDefaultStack();
                  computedAmount = 0.03;
               } else if (entity instanceof PotionEntity potionEntity && this.predictionMode.get("Сплеш зелье")) {
                  ItemStack stack = potionEntity.getStack();
                  if (stack.isEmpty() && IMinecraft.mc.player != null) {
                     if (IMinecraft.mc.player.getMainHandStack().isOf(Items.SPLASH_POTION)
                        || IMinecraft.mc.player.getMainHandStack().isOf(Items.LINGERING_POTION)) {
                        stack = IMinecraft.mc.player.getMainHandStack();
                     } else if (IMinecraft.mc.player.getOffHandStack().isOf(Items.SPLASH_POTION)
                        || IMinecraft.mc.player.getOffHandStack().isOf(Items.LINGERING_POTION)) {
                        stack = IMinecraft.mc.player.getOffHandStack();
                     }
                  }

                  itemStack = !stack.isEmpty() ? stack : Items.SPLASH_POTION.getDefaultStack();
               }

               if (itemStack != null) {
                  PredictionsModule.PredictionEntry id = this.predictionEntryMap
                     .computeIfAbsent(entity.getId(), integer -> new PredictionsModule.PredictionEntry());
                  if (id.lastTick != lastTick) {
                     id.lastTick = lastTick;
                     PredictionsModule.PredictionResult predictionResult = this.simulateTrajectory(entity, computedAmount);
                     if (id.predictedPos == null || id.predictedPos.squaredDistanceTo(predictionResult.pos) > 4.0) {
                        id.predictedPos = predictionResult.pos;
                        id.tickTimer = lastTick + predictionResult.ticks;
                     }
                  }

                  Vector2f screenPos = this.calculateScreenPos(id.predictedPos);
                  if (screenPos != null) {
                     Entity computedEntity = entity instanceof ProjectileEntity projectileEntity ? projectileEntity.getOwner() : null;
                     String text = computedEntity != null ? computedEntity.getName().getString() : "Unknown";
                     float amount = Math.max(0.0F, ((float)(id.tickTimer - lastTick) - renderTickCounter) / 20.0F);
                     String text2 = String.format(Locale.ROOT, "%.1fs", amount);
                     float posY = 21.0F + Fonts.SF_BOLD.getStringWidth(text, 5.6F) + Fonts.SF_BOLD.getStringWidth(text2, 5.6F);
                     float posY2 = 13.0F;
                     id.itemStack = itemStack;
                     id.text = text;
                     id.text2 = text2;
                     id.posY = posY;
                     id.posY2 = posY2;
                     id.posX2 = screenPos.x;
                     id.posY3 = screenPos.y;
                     id.progress = screenPos.x - posY / 2.0F;
                     id.posX = screenPos.y - posY2 - 3.0F;
                     id.onGround = true;
                     id.animation.animate(1.0, 0.18, EasingFunctions.easeOutCubic, true);
                  }
               }
            }
         }

         this.predictionEntryMap.values().removeIf(inputPredictionEntry -> {
            if (!inputPredictionEntry.onGround) {
               inputPredictionEntry.animation.animate(0.0, 0.08, EasingFunctions.easeOutQuad, true);
            }

            inputPredictionEntry.animation.advance();
            return !inputPredictionEntry.onGround && (inputPredictionEntry.animation.isComplete() || inputPredictionEntry.animation.getCurrentValue() <= 0.02);
         });
         if (!this.predictionEntryMap.isEmpty()) {
            int index = !Render2D.isFrameActive() ? 1 : 0;
            if (index != 0) {
               Render2D.beginFrame(event.getDrawContext());
            }

            try {
               for (PredictionsModule.PredictionEntry firstPredictionEntry : this.predictionEntryMap.values()) {
                  float alpha = Math.clamp((float)firstPredictionEntry.animation.getCurrentValue(), 0.0F, 1.0F);
                  float y = firstPredictionEntry.posX + 2.5F * (1.0F - alpha);
                  Render2D.drawRect(firstPredictionEntry.posX2 - 1.0F, firstPredictionEntry.posY3 - 1.0F, 2.0F, 2.0F, NumberFormatUtil.colorWithAlpha(alpha), 1.0F);
                  ArmorStatusOverlay.drawDefaultPanelBorder(firstPredictionEntry.progress, y, firstPredictionEntry.posY, firstPredictionEntry.posY2, alpha);
                  Fonts.SF_BOLD.drawString(firstPredictionEntry.text, firstPredictionEntry.progress + 13.0F, y + 3.5F, 5.6F, ArmorStatusOverlay.getTextColor(alpha));
                  Fonts.SF_BOLD
                     .drawString(
                        firstPredictionEntry.text2,
                        firstPredictionEntry.progress + 16.0F + Fonts.SF_BOLD.getStringWidth(firstPredictionEntry.text, 5.6F),
                        y + 3.5F,
                        5.6F,
                        NumberFormatUtil.colorWithAlpha(alpha)
                     );
               }

               Render2D.setupRender();

               for (PredictionsModule.PredictionEntry secondPredictionEntry : this.predictionEntryMap.values()) {
                  float value = Math.clamp((float)secondPredictionEntry.animation.getCurrentValue(), 0.0F, 1.0F);
                  ItemIconRenderer.render(
                     event.getDrawContext(), secondPredictionEntry.itemStack, secondPredictionEntry.progress + 6.5F, secondPredictionEntry.posX + 2.5F * (1.0F - value) + 6.5F, 0.40625F, value
                  );
               }
            } finally {
               if (index != 0) {
                  Render2D.endRender();
               }
            }
         }
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.predictionEntryMap.clear();
   }

   public static class PredictionEntry {
      public ItemStack itemStack;
      public String text;
      public String text2;
      public float progress;
      public float posX;
      public float posY;
      public float posY2;
      public float posX2;
      public float posY3;
      public Vec3d predictedPos;
      public long tickTimer;
      public long lastTick = Long.MIN_VALUE;
      public AnimationModel animation = new AnimationModel();
      public boolean onGround;
   }

   public record PredictionResult(Vec3d pos, int ticks) {
   }
}
