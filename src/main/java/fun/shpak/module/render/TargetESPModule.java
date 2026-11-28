package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.combat.AimBotModule;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.module.combat.TriggerBotModule;
import fun.shpak.util.render.ShapeShaderKeys;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.animation.FloatInterpolator;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.ClientResourceIdentifier;
import fun.shpak.util.system.EasingFunctions;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class TargetESPModule extends Module {
   public static final TargetESPModule INSTANCE = new TargetESPModule();
   public static final Identifier DIAMOND_TEXTURE = ClientResourceIdentifier.getIdentifier("textures/targetesp/romb.png");
   public static final Identifier BAZOOKA_CORE = ClientResourceIdentifier.getIdentifier("textures/targetesp/bazooka_core.png");
   public static final Identifier BAZOOKA_GLOW = ClientResourceIdentifier.getIdentifier("textures/targetesp/bazooka_glow.png");

   public final fun.shpak.setting.SingleModeSetting espColorSetting = new fun.shpak.setting.SingleModeSetting("Режим", "Ромб", "Ромб", "Кольцо", "Призраки", "Молнии");
   public final fun.shpak.setting.SingleModeSetting circleModeSetting = new fun.shpak.setting.SingleModeSetting("Мод кольца", "Мод 1", "Мод 1", "Мод 2").visible(this::isVisible);
   public final fun.shpak.setting.SingleModeSetting diamondModeSetting = new fun.shpak.setting.SingleModeSetting("Мод ромба", "Мод 1", "Мод 1", "Мод 2", "Мод 3").visible(this::isCustomEspColor);
   public final SliderSetting diamondSizeSetting = new SliderSetting("Размер ромба", 1.0F, 0.6F, 1.2F, 0.05F).visible(this::isCustomEspColor);
   public final fun.shpak.setting.SingleModeSetting ghostModeSetting = new fun.shpak.setting.SingleModeSetting("Мод призраков", "Мод 1", "Мод 1", "Мод 2", "Мод 3").visible(this::isGhostMode);
   public final BooleanSetting drawCircleSetting = new BooleanSetting("Окрашивание при ударе", true).visible(() -> !this.isCircleModeActive());

   public static final double ARC_ANGLE_RADIANS = Math.toRadians(60.0);

   public final fun.shpak.util.animation.FloatInterpolator linearInterpolator = new fun.shpak.util.animation.FloatInterpolator(0.0F, 6.0F, EasingFunctions.linear);
   public final fun.shpak.util.animation.FloatInterpolator fadeInterpolator = new fun.shpak.util.animation.FloatInterpolator(1.0F, 6.0F, EasingFunctions.linear);
   public final fun.shpak.util.animation.FloatInterpolator sineInterpolator = new fun.shpak.util.animation.FloatInterpolator(0.0F, 10.0F, EasingFunctions.easeOutSine);
   public LivingEntity targetEntity = null;
   public Vec3d targetCenterPos = null;
   public float height = 1.8F;
   public float width = 0.6F;
   public float speed = 1.1F;
   public double espVal = 0.0;
   public long lastAnimationNanos = 0L;
   public float espScale = 0.0F;
   public float targetYaw = 0.0F;
   public long espTimer = 0L;
   public float espAlpha = 0.0F;
   public long animTimer = 0L;
   public long rotationTimer = 0L;
   public LivingEntity currentTarget = null;
   public long pulseTimer = 0L;
   public long fadeTimer = 0L;
   public float targetAlpha;
   public long cylinderTimer;

   public TargetESPModule() {
      super("TargetESP", "Отображения таргета", Category.RENDER);
      this.addSettings(
         this.espColorSetting, this.circleModeSetting, this.diamondModeSetting, this.diamondSizeSetting, this.ghostModeSetting, this.drawCircleSetting
      );
   }

   public float getTargetScale(LivingEntity target) {
      if (this.drawCircleSetting.get() && target != null) {
         float amount = IMinecraft.mc != null ? IMinecraft.mc.getRenderTickCounter().getTickDelta(true) : 0.0F;
         float computedAmount = MathHelper.clamp(target.hurtTime - amount, 0.0F, 10.0F);
         float firstAmount = computedAmount / 10.0F;
         return firstAmount * firstAmount * (3.0F - 2.0F * firstAmount);
      } else {
         return 0.0F;
      }
   }

   public void renderCrosshairTarget(EventRender3D event, LivingEntity target, Vec3d position, float amount, float inputAmount, float firstAmount) {
      float computedAmount = 800.0F;
      long computedRotationTimer = System.currentTimeMillis();
      if (this.rotationTimer == 0L) {
         this.rotationTimer = computedRotationTimer;
      }

      long timestamp = Math.min(computedRotationTimer - this.rotationTimer, 100L);
      if (timestamp > 0L) {
         this.espScale += 5.0F * (float)timestamp / computedAmount;
      }

      this.rotationTimer = computedRotationTimer;
      if (this.espScale > (float) (Math.PI * 2)) {
         this.espScale -= (float) (Math.PI * 2);
      }

      float targetScale = this.getTargetScale(target);
      int index = TextRenderHelper.blendQuadColors(255, 100, 100, 255);
      int interpolatedColor = this.blendColors(TextRenderHelper.getInterpolatedColor(0), index, targetScale);
      int computedInterpolatedColor = this.blendColors(TextRenderHelper.getInterpolatedColor(90), index, targetScale);
      int firstInterpolatedColor = this.blendColors(TextRenderHelper.getInterpolatedColor(180), index, targetScale);
      int secondInterpolatedColor = this.blendColors(TextRenderHelper.getInterpolatedColor(360), index, targetScale);
      int computedIndex = (int)(255.0F * firstAmount);
      int firstIndex = (int)(191.25F * firstAmount);
      if (computedIndex > 0 || firstIndex > 0) {
         Camera camera = IMinecraft.mc.gameRenderer.getCamera();
         Vec3d pos = camera.getPos();
         Quaternionf rotation = camera.getRotation();
         double secondAmount = position.x - pos.x;
         double thirdAmount = position.y - pos.y + amount / 2.0;
         double fourthAmount = position.z - pos.z;
         double fifthAmount = (double)computedRotationTimer / computedAmount;
         float sixthAmount = (inputAmount + 0.25F - 0.25F * firstAmount) * 1.2F;
         float seventhAmount = 4.5F;
         byte byteValue = 3;
         byte computedByteValue = 10;
         double eighthAmount = 0.07;
         float ninthAmount = 0.55F;
         float tenthAmount = 1.0F;
         double angleRadians = Math.toRadians(15.0);
         double eleventhAmount = Math.sin(angleRadians);
         double twelfthAmount = Math.cos(angleRadians);
         RenderSystem.enableBlend();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.blendFunc(770, 1);
         RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
         Matrix4f matrices = event.getMatrices().peek().getPositionMatrix();
         Vector3f vector = new Vector3f();

         for (int secondIndex = 0; secondIndex < 2; secondIndex++) {
            int thirdIndex = secondIndex == 1 ? 1 : 0;
            int fourthIndex = thirdIndex != 0 ? firstIndex : computedIndex;
            if (fourthIndex > 0) {
               RenderSystem.setShaderTexture(0, thirdIndex != 0 ? BAZOOKA_GLOW : BAZOOKA_CORE);
               BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

               for (int fifthIndex = 0; fifthIndex < byteValue; fifthIndex++) {
                  double thirteenthAmount = fifthAmount + fifthIndex * ((Math.PI * 2) / byteValue);

                  for (int sixthIndex = 0; sixthIndex < computedByteValue; sixthIndex++) {
                     double fourteenthAmount = this.espScale + sixthIndex * eighthAmount;
                     double fifteenthAmount = thirteenthAmount + fourteenthAmount;
                     double sixteenthAmount = Math.cos(fifteenthAmount) * sixthAmount;
                     double seventeenthAmount = Math.sin(fifteenthAmount) * sixthAmount;
                     double eighteenthAmount = secondAmount + sixteenthAmount;
                     double nineteenthAmount = fourthAmount + seventeenthAmount * twelfthAmount;
                     double twentiethAmount = thirdAmount + seventeenthAmount * eleventhAmount + Math.sin(fifthAmount + fifthIndex) * ninthAmount + 0.15 * Math.sin(fifthAmount + sixthIndex * 0.11);
                     float trailParticleSize = 0.12F + sixthIndex / 40.0F;
                     float scaledParticleSize = trailParticleSize * 1.25F * firstAmount * tenthAmount;
                     if (thirdIndex != 0) {
                        scaledParticleSize *= trailParticleSize * seventhAmount * firstAmount;
                     }

                     this.renderParticleRings(instance, matrices, rotation, vector, eighteenthAmount, twentiethAmount, nineteenthAmount, scaledParticleSize * 0.5F, interpolatedColor, computedInterpolatedColor, firstInterpolatedColor, secondInterpolatedColor, fourthIndex);
                  }
               }

               BufferRenderer.drawWithGlobalProgram(instance.end());
            }
         }

         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
      }
   }

   public int blendColors(int count, int count2, float amount) {
      amount = Math.max(0.0F, Math.min(1.0F, amount));
      int count3 = count >> 16 & 0xFF;
      int index = count >> 8 & 0xFF;
      int computedIndex = count & 0xFF;
      int alpha = count >> 24 & 0xFF;
      int firstIndex = count2 >> 16 & 0xFF;
      int secondIndex = count2 >> 8 & 0xFF;
      int thirdIndex = count2 & 0xFF;
      int computedAlpha = count2 >> 24 & 0xFF;
      int fourthIndex = (int)(count3 + (firstIndex - count3) * amount);
      int fifthIndex = (int)(index + (secondIndex - index) * amount);
      int sixthIndex = (int)(computedIndex + (thirdIndex - computedIndex) * amount);
      int seventhIndex = (int)(alpha + (computedAlpha - alpha) * amount);
      return seventhIndex << 24 | fourthIndex << 16 | fifthIndex << 8 | sixthIndex;
   }

   public void renderCircleEsp(MatrixStack matrices, Vec3d position, double amount, double inputAmount, double firstAmount, float secondAmount, int index, float thirdAmount) {
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      int alpha = index >> 24 & 0xFF;
      if (alpha > 0) {
         float computedAmount = secondAmount * 0.5F;
         matrices.push();
         matrices.translate(amount - position.x, inputAmount - position.y, firstAmount - position.z);
         matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-IMinecraft.mc.gameRenderer.getCamera().getYaw()));
         matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(IMinecraft.mc.gameRenderer.getCamera().getPitch()));
         if (thirdAmount != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(thirdAmount));
         }

         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
         instance.vertex(positionMatrix, -computedAmount, -computedAmount, 0.0F).texture(0.0F, 1.0F).color(computedIndex, firstIndex, secondIndex, alpha);
         instance.vertex(positionMatrix, -computedAmount, computedAmount, 0.0F).texture(0.0F, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
         instance.vertex(positionMatrix, computedAmount, computedAmount, 0.0F).texture(1.0F, 0.0F).color(computedIndex, firstIndex, secondIndex, alpha);
         instance.vertex(positionMatrix, computedAmount, -computedAmount, 0.0F).texture(1.0F, 1.0F).color(computedIndex, firstIndex, secondIndex, alpha);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         matrices.pop();
      }
   }

   public int getColor() {
      int count = TextRenderHelper.getRainbowColor();
      return (count >> 24 & 0xFF) == 0 ? count | 0xFF000000 : count;
   }

   public void renderTargetEsp(EventRender3D event, LivingEntity target, boolean inputEnabled, Vec3d position, float amount, float inputAmount, float firstAmount) {
      long computedTimer = System.currentTimeMillis();
      double computedAmount = this.lastAnimationNanos == 0L ? 0.0 : Math.min((computedTimer - this.lastAnimationNanos) / 1000.0, 0.1);
      this.lastAnimationNanos = computedTimer;
      this.espVal += 1.667 * (inputEnabled ? 1.0 : 1.5) * 0.8571428571428572 * computedAmount;
      if (this.espVal > Math.PI * 2) {
         this.espVal -= Math.PI * 2;
      }

      float secondAmount = (float)(Math.sin(this.espVal) * 180.0);
      float thirdAmount = inputEnabled && target != null ? MathHelper.clamp(target.hurtTime - firstAmount, 0.0F, 10.0F) / 10.0F : 0.0F;
      float fourthAmount = 1.3F - 0.45F * thirdAmount;
      float fifthAmount = fourthAmount < this.speed ? 30.0F : 10.0F;
      this.speed = this.speed + (fourthAmount - this.speed) * (1.0F - (float)Math.exp(-fifthAmount * (float)computedAmount));
      float sixthAmount = inputEnabled ? this.getTargetScale(target) : 0.0F;
      float pitchSpeed = this.fadeInterpolator.getValue() * this.speed * this.diamondSizeSetting.getValue();
      int color = this.blendTargetColor(this.getColor(), inputAmount);
      int index = this.blendTargetColor(TextRenderHelper.rgb(255, 3, 3), inputAmount);
      int computedIndex = this.blendColors(color, index, sixthAmount);
      Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
      RenderSystem.enableBlend();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.blendFunc(770, 1);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

      RenderSystem.setShaderTexture(0, switch (this.diamondModeSetting.getCurrentMode()) {
         case "Мод 2" -> ClientResourceIdentifier.getIdentifier("textures/targetesp/romb2.png");
         case "Мод 3" -> ClientResourceIdentifier.getIdentifier("textures/targetesp/romb3.png");
         default -> DIAMOND_TEXTURE;
      });
      this.renderCircleEsp(event.getMatrices(), camera, position.x, position.y + amount / 2.0F, position.z, pitchSpeed, computedIndex, secondAmount);
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public void renderEspMode(EventRender3D event, LivingEntity inputCurrentTarget, float value) {
      if (inputCurrentTarget != null && !(value <= 0.001F)) {
         long computedPulseTimer = System.currentTimeMillis();
         if (this.currentTarget != inputCurrentTarget || computedPulseTimer - this.fadeTimer > 250L) {
            this.currentTarget = inputCurrentTarget;
            this.pulseTimer = computedPulseTimer;
         }

         this.fadeTimer = computedPulseTimer;
         float amount = 2000.0F;
         float computedAmount = amount * 2.0F;
         float firstAmount = (float)((computedPulseTimer - this.pulseTimer) % (long)computedAmount) / computedAmount;
         float secondAmount = firstAmount * (float) (Math.PI * 2);
         float progress = 0.5F + 0.5F * MathHelper.cos(secondAmount);
         float thirdAmount = MathHelper.sin(secondAmount);
         float fourthAmount = Math.abs(thirdAmount);
         Vec3d tickDelta = new Vec3d(
            MathHelper.lerp(event.getTickDelta(), inputCurrentTarget.lastRenderX, inputCurrentTarget.getX()),
            MathHelper.lerp(event.getTickDelta(), inputCurrentTarget.lastRenderY, inputCurrentTarget.getY()),
            MathHelper.lerp(event.getTickDelta(), inputCurrentTarget.lastRenderZ, inputCurrentTarget.getZ())
         );
         float computedHeight = inputCurrentTarget.getHeight();
         float startValue = MathHelper.lerp(progress, 0.035F, computedHeight - 0.035F);
         float computedSpeed = this.getSpeed(0.0F, 1.0F, MathHelper.clamp(value, 0.0F, 1.0F));
         float firstSpeed = this.getSpeed(0.0F, 1.0F, computedSpeed);
         float fifthAmount = Math.min(0.55F, computedHeight * 0.55F) * computedSpeed;
         float sixthAmount = thirdAmount * fifthAmount;
         float endValue = MathHelper.clamp(startValue + sixthAmount, 0.02F, computedHeight - 0.02F);
         int index = TextRenderHelper.getInterpolatedColor(0) | 0xFF000000;
         float yawSpeed = (float)Math.sin(inputCurrentTarget.hurtTime * (Math.PI / 20));
         this.sineInterpolator.setTarget(yawSpeed);
         float pitchSpeed = this.sineInterpolator.getValue();
         int computedIndex = this.blendColors(index, TextRenderHelper.rgb(255, 45, 45), pitchSpeed);
         int firstIndex = TextRenderHelper.rgb(255, 255, 255);
         int secondIndex = this.blendColors(computedIndex, firstIndex, 0.72F * (1.0F - pitchSpeed));
         float seventhAmount = (float)Math.sqrt(fourthAmount);
         float eighthAmount = firstSpeed * seventhAmount;
         MatrixStack matrices = event.getMatrices();
         Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
         matrices.push();
         matrices.translate(tickDelta.x - camera.x, tickDelta.y - camera.y, tickDelta.z - camera.z);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         RenderSystem.enableBlend();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.blendFunc(770, 1);
         RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
         float[] floatValues = new float[]{0.0F, 0.18F, 0.52F, 1.0F};
         int[] intValues = new int[]{125, 72, 24, 0};

         for (int thirdIndex = 0; thirdIndex < floatValues.length - 1; thirdIndex++) {
            float ninthAmount = MathHelper.lerp(floatValues[thirdIndex], startValue, endValue);
            float tenthAmount = MathHelper.lerp(floatValues[thirdIndex + 1], startValue, endValue);
            this.appendGradientQuad(
               instance,
               positionMatrix,
               ninthAmount,
               this.calculateRingRadius(inputCurrentTarget, ninthAmount / computedHeight, firstSpeed),
               tenthAmount,
               this.calculateRingRadius(inputCurrentTarget, tenthAmount / computedHeight, firstSpeed),
               this.blendTargetColor(computedIndex, intValues[thirdIndex] / 255.0F * eighthAmount),
               this.blendTargetColor(computedIndex, intValues[thirdIndex + 1] / 255.0F * eighthAmount)
            );
         }

         float eleventhAmount = 0.075F;
         float twelfthAmount = Math.max(0.0F, startValue - eleventhAmount);
         float thirteenthAmount = Math.min(computedHeight, startValue + eleventhAmount);
         float fourteenthAmount = this.calculateRingRadius(inputCurrentTarget, startValue / computedHeight, firstSpeed);
         int fourthIndex = this.blendTargetColor(computedIndex, 0.0F);
         int fifthIndex = this.blendTargetColor(computedIndex, 0.28235295F * firstSpeed);
         this.appendGradientQuad(instance, positionMatrix, twelfthAmount, this.calculateRingRadius(inputCurrentTarget, twelfthAmount / computedHeight, firstSpeed), startValue, fourteenthAmount, fourthIndex, fifthIndex);
         this.appendGradientQuad(instance, positionMatrix, startValue, fourteenthAmount, thirteenthAmount, this.calculateRingRadius(inputCurrentTarget, thirteenthAmount / computedHeight, firstSpeed), fifthIndex, fourthIndex);
         BufferRenderer.drawWithGlobalProgram(instance.end());
         BufferBuilder computedInstance = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
         this.renderCircleSegment(computedInstance, positionMatrix, startValue, fourteenthAmount, this.blendTargetColor(secondIndex, 0.9607843F * firstSpeed));

         for (int sixthIndex = 1; sixthIndex <= 5; sixthIndex++) {
            float computedProgress = sixthIndex / 6.0F;
            float fifteenthAmount = MathHelper.lerp(computedProgress, startValue, endValue);
            float sixteenthAmount = (1.0F - computedProgress) * 0.13333334F * eighthAmount;
            this.renderCircleSegment(computedInstance, positionMatrix, fifteenthAmount, this.calculateRingRadius(inputCurrentTarget, fifteenthAmount / computedHeight, firstSpeed), this.blendTargetColor(computedIndex, sixteenthAmount));
         }

         BufferRenderer.drawWithGlobalProgram(computedInstance.end());
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         matrices.pop();
      }
   }

   public void renderStarEffect(EventRender3D event, Vec3d position, float amount, float inputAmount, float firstAmount) {
      long computedAnimTimer = System.nanoTime();
      float computedAmount = this.animTimer == 0L ? 0.0F : Math.min((float)(computedAnimTimer - this.animTimer) / 1.0E9F, 0.1F);
      this.animTimer = computedAnimTimer;
      this.espAlpha += computedAmount;
      double computedEspAlpha = this.espAlpha;
      double secondAmount = computedEspAlpha * 3.0 % (Math.PI * 2);
      double thirdAmount = ARC_ANGLE_RADIANS / 14.0;
      double fourthAmount = inputAmount;
      double fifthAmount = amount / 2.0 + 0.2;
      MatrixStack matrices = event.getMatrices();
      Camera camera = IMinecraft.mc.gameRenderer.getCamera();
      Vec3d pos = camera.getPos();
      double sixthAmount = position.x - pos.x;
      double seventhAmount = position.y - pos.y;
      double eighthAmount = position.z - pos.z;
      int interpolatedColor = TextRenderHelper.getInterpolatedColor(0);
      int computedInterpolatedColor = TextRenderHelper.getInterpolatedColor(180);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      RenderSystem.setShaderTexture(0, BAZOOKA_GLOW);
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 1, 0, 1);
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

      for (int index = 0; index < 4; index++) {
         double ninthAmount = computedEspAlpha + index * 15.0;
         double tenthAmount = index * (Math.PI / 2);

         for (int computedIndex = 0; computedIndex <= 14; computedIndex++) {
            double eleventhAmount = computedIndex * thirdAmount;
            double twelfthAmount = eleventhAmount + secondAmount + tenthAmount;
            double thirteenthAmount = sixthAmount + fourthAmount * Math.cos(twelfthAmount);
            double fourteenthAmount = seventhAmount + Math.sin(ninthAmount + eleventhAmount + index) * 0.7 + fifthAmount;
            double fifteenthAmount = eighthAmount + fourthAmount * Math.sin(twelfthAmount);
            float sixteenthAmount = computedIndex / 14.0F;
            float seventeenthAmount = 0.2F * (0.5F + sixteenthAmount);
            float eighteenthAmount = (float)(0.5 + 0.5 * Math.sin(computedEspAlpha * 1.5 + computedIndex * 14 * 0.035));
            int firstIndex = this.blendTargetColor(this.blendColors(interpolatedColor, computedInterpolatedColor, eighteenthAmount), firstAmount * 0.85F);
            matrices.push();
            matrices.translate(thirteenthAmount, fourteenthAmount, fifteenthAmount);
            matrices.multiply(camera.getRotation());
            Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
            instance.vertex(positionMatrix, -seventeenthAmount, seventeenthAmount, 0.0F).texture(0.0F, 1.0F).color(firstIndex);
            instance.vertex(positionMatrix, seventeenthAmount, seventeenthAmount, 0.0F).texture(1.0F, 1.0F).color(firstIndex);
            instance.vertex(positionMatrix, seventeenthAmount, -seventeenthAmount, 0.0F).texture(1.0F, 0.0F).color(firstIndex);
            instance.vertex(positionMatrix, -seventeenthAmount, -seventeenthAmount, 0.0F).texture(0.0F, 0.0F).color(firstIndex);
            matrices.pop();
         }
      }

      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      RenderSystem.blendFunc(770, 771);
      RenderSystem.enableCull();
   }

   public void setValue() {
      this.currentTarget = null;
      this.pulseTimer = 0L;
      this.fadeTimer = 0L;
      this.sineInterpolator.snapTo(0.0F);
   }

   public boolean isCircleModeActive() {
      return this.isVisible() && this.circleModeSetting.is("Мод 2");
   }

   public boolean isRainbowEspColor() {
      return this.espColorSetting.is("Молнии");
   }

   public void renderPulseEffect(EventRender3D event, Vec3d position, float amount) {
      long computedEspTimer = System.currentTimeMillis();
      if (this.espTimer == 0L) {
         this.espTimer = computedEspTimer;
      }

      this.targetYaw = this.targetYaw + (float)(computedEspTimer - this.espTimer) / 140.0F;
      this.espTimer = computedEspTimer;
      MatrixStack matrices = event.getMatrices();
      Camera camera = IMinecraft.mc.gameRenderer.getCamera();
      Vec3d pos = camera.getPos();
      double computedAmount = position.x - pos.x;
      double firstAmount = position.y - pos.y;
      double secondAmount = position.z - pos.z;
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      RenderSystem.setShaderTexture(0, BAZOOKA_GLOW);
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 1, 0, 1);
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      byte byteValue = 3;
      byte computedByteValue = 12;
      int index = 3 * byteValue;
      int color = this.blendTargetColor(this.getColor(), Math.min(1.0F, amount * 600.0F / 255.0F) * 0.6F);
      matrices.push();
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

      for (byte computedIndex = 0; computedIndex < index; computedIndex += byteValue) {
         for (int firstIndex = 0; firstIndex < computedByteValue; firstIndex++) {
            float thirdAmount = this.targetYaw + firstIndex * 0.1F;
            int secondIndex = (int)Math.pow(computedIndex, 2.0);
            matrices.push();
            matrices.translate(
               computedAmount + 0.8F * MathHelper.sin(thirdAmount + secondIndex),
               firstAmount + 0.5 + 0.3F * MathHelper.sin(this.targetYaw + firstIndex * 0.2F) + 0.2F * computedIndex,
               secondAmount + 0.8F * MathHelper.cos(thirdAmount - secondIndex)
            );
            float fourthAmount = amount * (0.005F + firstIndex / 2000.0F);
            matrices.scale(fourthAmount, fourthAmount, fourthAmount);
            matrices.multiply(camera.getRotation());
            byte firstByteValue = -25;
            byte secondByteValue = 50;
            Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
            instance.vertex(positionMatrix, firstByteValue, firstByteValue + secondByteValue, 0.0F).texture(0.0F, 1.0F).color(color);
            instance.vertex(positionMatrix, firstByteValue + secondByteValue, firstByteValue + secondByteValue, 0.0F).texture(1.0F, 1.0F).color(color);
            instance.vertex(positionMatrix, firstByteValue + secondByteValue, firstByteValue, 0.0F).texture(1.0F, 0.0F).color(color);
            instance.vertex(positionMatrix, firstByteValue, firstByteValue, 0.0F).texture(0.0F, 0.0F).color(color);
            matrices.pop();
         }
      }

      BufferRenderer.drawWithGlobalProgram(instance.end());
      matrices.pop();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      RenderSystem.blendFunc(770, 771);
      RenderSystem.enableCull();
   }

   public int blendTargetColor(int count, float amount) {
      int count2 = (int)((count >> 24 & 0xFF) * amount);
      count2 = Math.max(0, Math.min(255, count2));
      return count2 << 24 | count & 16777215;
   }

   public boolean isFirstCircleStyle() {
      return this.isVisible() && this.circleModeSetting.is("Мод 1");
   }

   public void renderAnimatedRing(EventRender3D event, boolean inputEnabled) {
      this.linearInterpolator.setTarget(inputEnabled ? 1.0F : 0.0F);
      this.fadeInterpolator.setTarget(inputEnabled ? 1.0F : 2.0F);
      float value = MathHelper.clamp(this.linearInterpolator.getValue(), 0.0F, 1.0F);
      if (!(value <= 0.01F) && this.targetCenterPos != null) {
         float progress = IMinecraft.mc.getRenderTickCounter().getTickDelta(true);
         LivingEntity computedCurrentTarget = this.targetEntity != null && this.targetEntity.isAlive() ? this.targetEntity : null;
         Vec3d position;
         float amount;
         float firstAmount;
         if (computedCurrentTarget != null) {
            position = new Vec3d(
               MathHelper.lerp(progress, computedCurrentTarget.lastRenderX, computedCurrentTarget.getX()),
               MathHelper.lerp(progress, computedCurrentTarget.lastRenderY, computedCurrentTarget.getY()),
               MathHelper.lerp(progress, computedCurrentTarget.lastRenderZ, computedCurrentTarget.getZ())
            );
            amount = computedCurrentTarget.getHeight();
            firstAmount = computedCurrentTarget.getWidth();
         } else {
            position = this.targetCenterPos;
            amount = this.height;
            firstAmount = this.width;
         }

         if (this.isCircleModeActive()) {
            if (computedCurrentTarget != null) {
               this.renderEspMode(event, computedCurrentTarget, value);
            }
         } else if (this.isFirstCircleStyle()) {
            this.renderSpiralEffect(event, computedCurrentTarget, position, amount, firstAmount, value);
         } else if (this.isGhostMode()) {
            switch (this.ghostModeSetting.getCurrentMode()) {
               case "Мод 2":
                  this.renderPulseEffect(event, position, value);
                  break;
               case "Мод 3":
                  this.renderStarEffect(event, position, amount, firstAmount, value);
                  break;
               default:
                  this.renderCrosshairTarget(event, computedCurrentTarget, position, amount, firstAmount, value);
            }
         } else if (this.isRainbowEspColor()) {
            this.renderGhosts(event, computedCurrentTarget, position, amount, firstAmount, value);
         } else {
            if (this.isCustomEspColor()) {
               this.renderTargetEsp(event, computedCurrentTarget, inputEnabled, position, amount, value, progress);
            }
         }
      }
   }

   public void renderGhosts(EventRender3D event, LivingEntity livingEntity, Vec3d position, float amount, float inputAmount, float firstAmount) {
      long computedCylinderTimer = System.nanoTime();
      float computedAmount = this.cylinderTimer == 0L ? 0.016666668F : Math.min((float)(computedCylinderTimer - this.cylinderTimer) / 1.0E9F, 0.05F);
      this.cylinderTimer = computedCylinderTimer;
      this.targetAlpha += computedAmount;
      float tickDelta = event.getTickDelta();
      Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
      float secondAmount = (float)(position.x - camera.x);
      float thirdAmount = (float)(position.y - camera.y);
      float fourthAmount = (float)(position.z - camera.z);
      float fifthAmount = inputAmount * 0.75F + 0.16F;
      float sixthAmount = 0.0F;
      if (livingEntity != null && this.drawCircleSetting.get()) {
         float seventhAmount = Math.max(0.0F, livingEntity.hurtTime - tickDelta);
         sixthAmount = (float)Math.sin(seventhAmount * (Math.PI / 10)) * 0.5F;
      }

      int color = this.getColor();
      int index = this.blendColors(color, 0xFF0000 | color & 0xFF000000, sixthAmount);
      int computedIndex = livingEntity != null && this.isTargetInView(camera, livingEntity) ? 1 : 0;
      Entry matrices = event.getMatrices().peek();
      RenderSystem.enableBlend();
      if (computedIndex != 0) {
         RenderSystem.enableDepthTest();
      } else {
         RenderSystem.disableDepthTest();
      }

      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.blendFuncSeparate(770, 1, 1, 0);
      ShaderProgram shader = RenderSystem.setShader(ShapeShaderKeys.LIGHTNING_KEY);
      GlUniform updatePlayerAbilitiesC2SPacket = shader != null ? shader.getUniform("CoreAmount") : null;
      float eighthAmount = (float)Math.sqrt(secondAmount * secondAmount + (thirdAmount + amount * 0.5F) * (thirdAmount + amount * 0.5F) + fourthAmount * fourthAmount);
      float ninthAmount = MathHelper.clamp(3.5F / Math.max(eighthAmount, 0.001F), 0.12F, 1.0F);
      int firstIndex = eighthAmount > 14.0F ? 2 : (eighthAmount > 7.0F ? 3 : 4);
      this.renderShaderTarget(matrices, updatePlayerAbilitiesC2SPacket, secondAmount, thirdAmount, amount, fourthAmount, fifthAmount, index, firstAmount, Math.max(34.0F * ninthAmount, 3.0F), 0.35F, 0.0F, firstIndex);
      this.renderShaderTarget(matrices, updatePlayerAbilitiesC2SPacket, secondAmount, thirdAmount, amount, fourthAmount, fifthAmount, index, firstAmount, Math.max(22.0F * ninthAmount, 2.0F), 0.4F, 0.0F, firstIndex);
      this.renderShaderTarget(matrices, updatePlayerAbilitiesC2SPacket, secondAmount, thirdAmount, amount, fourthAmount, fifthAmount, index, firstAmount, Math.max(9.0F * ninthAmount, 1.5F), 1.0F, 1.0F, firstIndex);
      RenderSystem.lineWidth(1.0F);
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public boolean isCustomEspColor() {
      return this.espColorSetting.is("Ромб");
   }

   public boolean isVisible() {
      return this.espColorSetting.is("Кольцо");
   }

   public boolean isGhostMode() {
      return this.espColorSetting.is("Призраки");
   }

   @EventHandler(priority = -100)
   public void onRender3D(EventRender3D event) {
      if (IMinecraft.mc != null && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         AttackAuraModule attackAuraModule = ModuleCategoryRegistry.attackAuraModule;
         LivingEntity computedTargetEntity = attackAuraModule != null && attackAuraModule.isEnabled() ? attackAuraModule.getTargetEntity() : null;
         if (computedTargetEntity == null) {
            TriggerBotModule triggerBotModule = ModuleCategoryRegistry.triggerBotModule;
            if (triggerBotModule != null && triggerBotModule.isEnabled()) {
               computedTargetEntity = triggerBotModule.updateAndGetTarget();
            }
         }

         if (computedTargetEntity == null) {
            computedTargetEntity = AimBotModule.INSTANCE.getCurrentTarget();
         }

         int index = computedTargetEntity != null && computedTargetEntity.isAlive() ? 1 : 0;
         if (index != 0) {
            this.targetEntity = computedTargetEntity;
            float progress = event.getTickDelta();
            this.targetCenterPos = new Vec3d(
               MathHelper.lerp(progress, computedTargetEntity.lastRenderX, computedTargetEntity.getX()),
               MathHelper.lerp(progress, computedTargetEntity.lastRenderY, computedTargetEntity.getY()),
               MathHelper.lerp(progress, computedTargetEntity.lastRenderZ, computedTargetEntity.getZ())
            );
            this.height = computedTargetEntity.getHeight();
            this.width = computedTargetEntity.getWidth();
         }

         if (this.targetCenterPos != null) {
            this.renderAnimatedRing(event, (((index) & 1) != 0));
         }
      }
   }

   public void renderSpiralEffect(EventRender3D event, LivingEntity target, Vec3d position, float amount, float inputAmount, float firstAmount) {
      double computedAmount = 1500.0;
      double currentTimeMillis = System.currentTimeMillis() % 3000.0;
      int index = currentTimeMillis > computedAmount ? 1 : 0;
      double secondAmount = currentTimeMillis / computedAmount;
      secondAmount = index != 0 ? secondAmount - 1.0 : 1.0 - secondAmount;
      secondAmount = secondAmount < 0.5 ? 2.0 * secondAmount * secondAmount : 1.0 - Math.pow(-2.0 * secondAmount + 2.0, 2.0) / 2.0;
      double thirdAmount = amount / 2.0 * (secondAmount > 0.5 ? 1.0 - secondAmount : secondAmount) * (index != 0 ? -1.0 : 1.0);
      Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
      float fourthAmount = inputAmount * 0.8F;
      float fifthAmount = (float)(position.x - camera.x);
      float sixthAmount = (float)(position.y + amount * secondAmount - camera.y);
      float seventhAmount = (float)(sixthAmount + thirdAmount);
      float eighthAmount = (float)(position.z - camera.z);
      float targetScale = this.getTargetScale(target);
      int computedIndex = TextRenderHelper.rgb(255, 3, 3);
      Matrix4f matrices = event.getMatrices().peek().getPositionMatrix();
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(770, 1);
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

      for (int firstIndex = 0; firstIndex <= 360; firstIndex++) {
         int value = this.blendTargetColor(this.blendColors(TextRenderHelper.cycleHalfAlphaWithTheme(firstIndex * 5), computedIndex, targetScale), firstAmount);
         float angleRadians = fifthAmount + (float)Math.cos(Math.toRadians(firstIndex)) * fourthAmount;
         float computedAngleRadians = eighthAmount + (float)Math.sin(Math.toRadians(firstIndex)) * fourthAmount;
         instance.vertex(matrices, angleRadians, sixthAmount, computedAngleRadians).color(value);
         instance.vertex(matrices, angleRadians, seventhAmount, computedAngleRadians).color(value & 16777215);
      }

      BufferRenderer.drawWithGlobalProgram(instance.end());
      RenderSystem.lineWidth(2.0F);
      BufferBuilder computedInstance = Tessellator.getInstance().begin(DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

      for (int secondIndex = 0; secondIndex <= 360; secondIndex++) {
         int computedValue = this.blendTargetColor(this.blendColors(TextRenderHelper.cycleHalfAlphaWithTheme(secondIndex * 5), computedIndex, targetScale), firstAmount);
         float firstAngleRadians = fifthAmount + (float)Math.cos(Math.toRadians(secondIndex)) * fourthAmount;
         float secondAngleRadians = eighthAmount + (float)Math.sin(Math.toRadians(secondIndex)) * fourthAmount;
         computedInstance.vertex(matrices, firstAngleRadians, sixthAmount, secondAngleRadians).color(computedValue);
      }

      BufferRenderer.drawWithGlobalProgram(computedInstance.end());
      RenderSystem.lineWidth(1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public void appendGradientQuad(BufferBuilder bufferBuilder, Matrix4f projectionMatrix, float amount, float inputAmount, float firstAmount, float secondAmount, int index, int inputIndex) {
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      int alpha = index >> 24 & 0xFF;
      int thirdIndex = inputIndex >> 16 & 0xFF;
      int fourthIndex = inputIndex >> 8 & 0xFF;
      int fifthIndex = inputIndex & 0xFF;
      int computedAlpha = inputIndex >> 24 & 0xFF;

      for (int sixthIndex = 0; sixthIndex < 96; sixthIndex++) {
         float computedAmount = (float) (Math.PI * 2) * sixthIndex / 96.0F;
         float thirdAmount = (float) (Math.PI * 2) * (sixthIndex + 1) / 96.0F;
         float fourthAmount = MathHelper.cos(computedAmount) * inputAmount;
         float fifthAmount = MathHelper.sin(computedAmount) * inputAmount;
         float sixthAmount = MathHelper.cos(thirdAmount) * inputAmount;
         float seventhAmount = MathHelper.sin(thirdAmount) * inputAmount;
         float eighthAmount = MathHelper.cos(computedAmount) * secondAmount;
         float ninthAmount = MathHelper.sin(computedAmount) * secondAmount;
         float tenthAmount = MathHelper.cos(thirdAmount) * secondAmount;
         float eleventhAmount = MathHelper.sin(thirdAmount) * secondAmount;
         bufferBuilder.vertex(projectionMatrix, fourthAmount, amount, fifthAmount).color(computedIndex, firstIndex, secondIndex, alpha);
         bufferBuilder.vertex(projectionMatrix, sixthAmount, amount, seventhAmount).color(computedIndex, firstIndex, secondIndex, alpha);
         bufferBuilder.vertex(projectionMatrix, tenthAmount, firstAmount, eleventhAmount).color(thirdIndex, fourthIndex, fifthIndex, computedAlpha);
         bufferBuilder.vertex(projectionMatrix, eighthAmount, firstAmount, ninthAmount).color(thirdIndex, fourthIndex, fifthIndex, computedAlpha);
      }
   }

   public void renderCircleSegment(BufferBuilder bufferBuilder, Matrix4f projectionMatrix, float amount, float inputAmount, int index) {
      int computedIndex = index >> 16 & 0xFF;
      int firstIndex = index >> 8 & 0xFF;
      int secondIndex = index & 0xFF;
      int alpha = index >> 24 & 0xFF;

      for (int thirdIndex = 0; thirdIndex < 96; thirdIndex++) {
         float computedAmount = (float) (Math.PI * 2) * thirdIndex / 96.0F;
         float firstAmount = (float) (Math.PI * 2) * (thirdIndex + 1) / 96.0F;
         bufferBuilder.vertex(projectionMatrix, MathHelper.cos(computedAmount) * inputAmount, amount, MathHelper.sin(computedAmount) * inputAmount).color(computedIndex, firstIndex, secondIndex, alpha);
         bufferBuilder.vertex(projectionMatrix, MathHelper.cos(firstAmount) * inputAmount, amount, MathHelper.sin(firstAmount) * inputAmount).color(computedIndex, firstIndex, secondIndex, alpha);
      }
   }

   public boolean isTargetInView(Vec3d vec3d, LivingEntity livingEntity) {
      Box box3 = livingEntity.getBoundingBox();
      Vec3d position = new Vec3d(
         MathHelper.clamp(vec3d.x, box3.minX, box3.maxX), MathHelper.clamp(vec3d.y, box3.minY, box3.maxY), MathHelper.clamp(vec3d.z, box3.minZ, box3.maxZ)
      );
      return IMinecraft.mc.world.raycast(new RaycastContext(vec3d, position, ShapeType.COLLIDER, FluidHandling.NONE, IMinecraft.mc.player)).getType() != Type.BLOCK;
   }

   public float getSpeed(float inputAmount, float speed, float dist) {
      float amount = MathHelper.clamp((dist - inputAmount) / (speed - inputAmount), 0.0F, 1.0F);
      return amount * amount * (3.0F - 2.0F * amount);
   }

   public float calculateRingRadius(LivingEntity target, float lifeProgress, float fadeProgress) {
      float computedAmount = MathHelper.clamp(lifeProgress, 0.0F, 1.0F);
      float firstAmount = target.getWidth() * 0.5F + 0.045F;
      float startValue = firstAmount * 1.02F;
      float computedStartValue = firstAmount * 1.46F;
      float endValue = firstAmount * 1.16F;
      float secondAmount;
      if (computedAmount < 0.48F) {
         secondAmount = MathHelper.lerp(this.getSpeed(0.24F, 0.46F, computedAmount), startValue, computedStartValue);
      } else if (computedAmount > 0.68F) {
         secondAmount = MathHelper.lerp(this.getSpeed(0.68F, 0.84F, computedAmount), computedStartValue, endValue);
      } else {
         secondAmount = computedStartValue;
      }

      float computedSpeed = this.getSpeed(0.0F, 1.0F, fadeProgress);
      return secondAmount * (0.86F + 0.14F * computedSpeed);
   }

   public void renderShaderTarget(
      Entry entry,
      GlUniform UpdatePlayerAbilitiesC2SPacket,
      float fifthAmount,
      float speed,
      float dist,
      float amount,
      float inputAmount,
      int count,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      int count2
   ) {
      RenderSystem.lineWidth(secondAmount);
      if (UpdatePlayerAbilitiesC2SPacket != null) {
         UpdatePlayerAbilitiesC2SPacket.set(fourthAmount);
      }

      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.LINES, VertexFormats.LINES);
      this.renderGlowRings(bufferBuilder, entry, fifthAmount, speed, dist, amount, inputAmount, count, firstAmount, thirdAmount, count2);
      BuiltBuffer builtBuffer = bufferBuilder.endNullable();
      if (builtBuffer != null) {
         BufferRenderer.drawWithGlobalProgram(builtBuffer);
      }
   }

   public void renderGlowRings(
      BufferBuilder bufferBuilder, Entry entry, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, int index, float fourthAmount, float fifthAmount, int inputIndex
   ) {
      byte byteValue = 3;
      byte computedByteValue = 3;
      float computedAmount = this.targetAlpha * 6.0F;
      int computedIndex = (int)computedAmount;
      float sixthAmount = computedAmount - computedIndex;
      float seventhAmount = (float) (Math.PI * 2);

      for (int firstIndex = 0; firstIndex < 3; firstIndex++) {
         float eighthAmount = this.targetAlpha * 1.3F + firstIndex / 3.0F;
         int secondIndex = (int)Math.floor(eighthAmount);
         float ninthAmount = eighthAmount - secondIndex;
         float tenthAmount = MathHelper.clamp(ninthAmount / 0.08F, 0.0F, 1.0F);
         float eleventhAmount = 1.0F - MathHelper.clamp((ninthAmount - 0.42F) / 0.3F, 0.0F, 1.0F);
         float twelfthAmount = MathHelper.clamp(0.55F + 0.45F * interpolateNoise(firstIndex, 900, 0, computedIndex, sixthAmount), 0.0F, 1.0F);
         float thirteenthAmount = tenthAmount * eleventhAmount * twelfthAmount;
         if (!(thirteenthAmount <= 0.01F)) {
            float fourteenthAmount = fourthAmount * thirteenthAmount * fifthAmount;
            float fifteenthAmount = this.targetAlpha * 0.9F;
            float sixteenthAmount = firstAmount * 0.16F * (float)Math.sin(this.targetAlpha * 1.7F + firstIndex * 2.1F);
            float seventeenthAmount = hashCoordNoise(firstIndex, 11, secondIndex) * (float) Math.PI;
            float eighteenthAmount = 0.6F + 0.5F * Math.abs(hashCoordNoise(firstIndex, 12, secondIndex));
            float nineteenthAmount = hashCoordNoise(firstIndex, 13, secondIndex) >= 0.0F ? 1.0F : -1.0F;
            float twentiethAmount = inputAmount + firstAmount * (0.85F + 0.05F * hashCoordNoise(firstIndex, 14, secondIndex));
            float verticalTrailExtent = firstAmount * 0.67F;
            float orbitRadius = thirdAmount * (1.0F + 0.12F * hashCoordNoise(firstIndex, 15, secondIndex));
            float previousPointX = 0.0F;
            float previousPointY = 0.0F;
            float previousPointZ = 0.0F;

            for (int thirdIndex = 0; thirdIndex <= 3; thirdIndex++) {
               float segmentProgress = thirdIndex / 3.0F;
               float orbitAngle = seventeenthAmount + fifteenthAmount + nineteenthAmount * eighteenthAmount * seventhAmount * segmentProgress;
               float pointX = amount + (float)Math.cos(orbitAngle) * orbitRadius;
               float pointZ = secondAmount + (float)Math.sin(orbitAngle) * orbitRadius;
               float pointY = twentiethAmount - verticalTrailExtent * segmentProgress + sixteenthAmount;
               if (thirdIndex > 0) {
                  int fourthIndex = (firstIndex * 131 + thirdIndex) * 17 + secondIndex * 101 | 1;
                  this.renderTargetCylinder(bufferBuilder, entry, previousPointX, previousPointY, previousPointZ, pointX, pointY, pointZ, inputIndex, fourteenthAmount, fourteenthAmount, index, fourthIndex, 0, computedIndex, sixthAmount);
               }

               previousPointX = pointX;
               previousPointY = pointY;
               previousPointZ = pointZ;
            }
         }
      }
   }

   public static void renderBoundingOutline(
      BufferBuilder bufferBuilder, Entry entry, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int index, int inputIndex
   ) {
      float computedAmount = secondAmount - amount;
      float fifthAmount = thirdAmount - inputAmount;
      float sixthAmount = fourthAmount - firstAmount;
      float seventhAmount = (float)Math.sqrt(computedAmount * computedAmount + fifthAmount * fifthAmount + sixthAmount * sixthAmount);
      if (!(seventhAmount < 1.0E-5F)) {
         float eighthAmount = 1.0F / seventhAmount;
         float ninthAmount = computedAmount * eighthAmount;
         float tenthAmount = fifthAmount * eighthAmount;
         float eleventhAmount = sixthAmount * eighthAmount;
         bufferBuilder.vertex(entry, amount, inputAmount, firstAmount).color(index).normal(entry, ninthAmount, tenthAmount, eleventhAmount);
         bufferBuilder.vertex(entry, secondAmount, thirdAmount, fourthAmount).color(inputIndex).normal(entry, ninthAmount, tenthAmount, eleventhAmount);
      }
   }

   public static float hashCoordNoise(int count, int count2, int count3) {
      int index = count * 374761393 + count2 * 668265263 + count3 * 1274126177;
      index = (index ^ index >>> 13) * 1274126177;
      index ^= index >>> 16;
      return (index & 65535) / 32768.0F - 1.0F;
   }

   public static float interpolateNoise(int count, int count2, int count3, int index, float amount) {
      float speed = hashCoordNoise(count, count2, index * 4 + count3);
      float dist = hashCoordNoise(count, count2, (index + 1) * 4 + count3);
      return speed + (dist - speed) * (amount * amount * (3.0F - 2.0F * amount));
   }

   public void renderTargetCylinder(
      BufferBuilder bufferBuilder,
      Entry entry,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      int index,
      float fifthAmount,
      float sixthAmount,
      int inputIndex,
      int firstIndex,
      int secondIndex,
      int thirdIndex,
      float seventhAmount
   ) {
      float computedAmount = secondAmount - amount;
      float eighthAmount = thirdAmount - inputAmount;
      float ninthAmount = fourthAmount - firstAmount;
      float tenthAmount = (float)Math.sqrt(computedAmount * computedAmount + eighthAmount * eighthAmount + ninthAmount * ninthAmount);
      if (index > 0 && !(tenthAmount < 1.0E-4F)) {
         float eleventhAmount = computedAmount / tenthAmount;
         float twelfthAmount = eighthAmount / tenthAmount;
         float thirteenthAmount = ninthAmount / tenthAmount;
         float fourteenthAmount = Math.abs(twelfthAmount) < 0.9F ? 0.0F : 1.0F;
         float fifteenthAmount = Math.abs(twelfthAmount) < 0.9F ? 1.0F : 0.0F;
         float sixteenthAmount = -thirteenthAmount * fifteenthAmount;
         float seventeenthAmount = thirteenthAmount * fourteenthAmount;
         float eighteenthAmount = eleventhAmount * fifteenthAmount - twelfthAmount * fourteenthAmount;
         float nineteenthAmount = (float)Math.sqrt(sixteenthAmount * sixteenthAmount + seventeenthAmount * seventeenthAmount + eighteenthAmount * eighteenthAmount);
         if (nineteenthAmount < 1.0E-5F) {
            nineteenthAmount = 1.0F;
         }

         sixteenthAmount /= nineteenthAmount;
         seventeenthAmount /= nineteenthAmount;
         eighteenthAmount /= nineteenthAmount;
         float twentiethAmount = twelfthAmount * eighteenthAmount - thirteenthAmount * seventeenthAmount;
         float perpendicularY = thirteenthAmount * sixteenthAmount - eleventhAmount * eighteenthAmount;
         float perpendicularZ = eleventhAmount * seventeenthAmount - twelfthAmount * sixteenthAmount;
         float firstNoise = interpolateNoise(firstIndex, 0, 0, thirdIndex, seventhAmount);
         float secondNoise = interpolateNoise(firstIndex, 1, 0, thirdIndex, seventhAmount);
         float jitterAmplitude = tenthAmount * 0.3F;
         float midpointX = (amount + secondAmount) * 0.5F + (sixteenthAmount * firstNoise + twentiethAmount * secondNoise) * jitterAmplitude;
         float midpointY = (inputAmount + thirdAmount) * 0.5F + (seventeenthAmount * firstNoise + perpendicularY * secondNoise) * jitterAmplitude;
         float midpointZ = (firstAmount + fourthAmount) * 0.5F + (eighteenthAmount * firstNoise + perpendicularZ * secondNoise) * jitterAmplitude;
         float midpointWidth = (fifthAmount + sixthAmount) * 0.5F;
         this.renderTargetCylinder(bufferBuilder, entry, amount, inputAmount, firstAmount, midpointX, midpointY, midpointZ, index - 1, fifthAmount, midpointWidth, inputIndex, firstIndex * 2 + 7, secondIndex, thirdIndex, seventhAmount);
         this.renderTargetCylinder(bufferBuilder, entry, midpointX, midpointY, midpointZ, secondAmount, thirdAmount, fourthAmount, index - 1, midpointWidth, sixthAmount, inputIndex, firstIndex * 2 + 9, secondIndex, thirdIndex, seventhAmount);
         if (secondIndex < 2 && index >= 2 && interpolateNoise(firstIndex, 2, 0, thirdIndex, seventhAmount) > 0.45F) {
            float directionNoiseA = interpolateNoise(firstIndex, 3, 0, thirdIndex, seventhAmount);
            float directionNoiseB = interpolateNoise(firstIndex, 4, 0, thirdIndex, seventhAmount);
            float jitterDirectionX = eleventhAmount * 0.4F + sixteenthAmount * directionNoiseA + twentiethAmount * directionNoiseB;
            float jitterDirectionY = twelfthAmount * 0.4F + seventeenthAmount * directionNoiseA + perpendicularY * directionNoiseB;
            float jitterDirectionZ = thirteenthAmount * 0.4F + eighteenthAmount * directionNoiseA + perpendicularZ * directionNoiseB;
            float jitterDirectionLength = (float)Math.sqrt(jitterDirectionX * jitterDirectionX + jitterDirectionY * jitterDirectionY + jitterDirectionZ * jitterDirectionZ);
            if (jitterDirectionLength < 1.0E-5F) {
               jitterDirectionLength = 1.0F;
            }

            float jitterLength = tenthAmount * 0.75F;
            this.renderTargetCylinder(
               bufferBuilder,
               entry,
               midpointX,
               midpointY,
               midpointZ,
               midpointX + jitterDirectionX / jitterDirectionLength * jitterLength,
               midpointY + jitterDirectionY / jitterDirectionLength * jitterLength,
               midpointZ + jitterDirectionZ / jitterDirectionLength * jitterLength,
               Math.min(index - 1, 3),
               midpointWidth * 0.55F,
               0.0F,
               inputIndex,
               firstIndex * 3 + 13,
               secondIndex + 1,
               thirdIndex,
               seventhAmount
            );
         }
      } else {
         renderBoundingOutline(bufferBuilder, entry, amount, inputAmount, firstAmount, secondAmount, thirdAmount, fourthAmount, this.blendTargetColor(inputIndex, fifthAmount), this.blendTargetColor(inputIndex, sixthAmount));
      }
   }

   public void renderParticleRings(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      Quaternionf quaternionf,
      Vector3f vector3f,
      double firstAmount,
      double delta,
      double amount,
      float inputAmount,
      int index,
      int inputIndex,
      int firstIndex,
      int secondIndex,
      int thirdIndex
   ) {
      if (!(inputAmount <= 0.0F)) {
         this.renderRingVertices(bufferBuilder, matrix4f, quaternionf, vector3f, firstAmount, delta, amount, -inputAmount, -inputAmount, 0.0F, 1.0F, index, thirdIndex);
         this.renderRingVertices(bufferBuilder, matrix4f, quaternionf, vector3f, firstAmount, delta, amount, inputAmount, -inputAmount, 1.0F, 1.0F, inputIndex, thirdIndex);
         this.renderRingVertices(bufferBuilder, matrix4f, quaternionf, vector3f, firstAmount, delta, amount, inputAmount, inputAmount, 1.0F, 0.0F, firstIndex, thirdIndex);
         this.renderRingVertices(bufferBuilder, matrix4f, quaternionf, vector3f, firstAmount, delta, amount, -inputAmount, inputAmount, 0.0F, 0.0F, secondIndex, thirdIndex);
      }
   }

   public void renderRingVertices(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      Quaternionf quaternionf,
      Vector3f vector3f,
      double secondAmount,
      double delta,
      double amount,
      float firstAmount,
      float speed,
      float dist,
      float inputAmount,
      int count,
      int count2
   ) {
      vector3f.set(firstAmount, speed, 0.0F).rotate(quaternionf);
      bufferBuilder.vertex(matrix4f, (float)(secondAmount + vector3f.x), (float)(delta + vector3f.y), (float)(amount + vector3f.z))
         .texture(dist, inputAmount)
         .color(count >> 16 & 0xFF, count >> 8 & 0xFF, count & 0xFF, count2);
   }

   @Override
   public void onDisable() {
      this.linearInterpolator.snapTo(0.0F);
      this.fadeInterpolator.snapTo(1.0F);
      this.targetEntity = null;
      this.targetCenterPos = null;
      this.speed = 1.1F;
      this.espVal = 0.0;
      this.lastAnimationNanos = 0L;
      this.espScale = 0.0F;
      this.rotationTimer = 0L;
      this.targetYaw = 0.0F;
      this.espTimer = 0L;
      this.espAlpha = 0.0F;
      this.animTimer = 0L;
      this.targetAlpha = 0.0F;
      this.cylinderTimer = 0L;
      this.setValue();
      super.onDisable();
   }
}
