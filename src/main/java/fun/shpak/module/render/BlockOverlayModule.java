package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.render.ThemeWaveColorCache;
import net.minecraft.block.BlockState;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

public class BlockOverlayModule extends Module {
   public static final BlockOverlayModule INSTANCE = new BlockOverlayModule();
   public final fun.shpak.setting.SingleModeSetting boxColorSetting = new fun.shpak.setting.SingleModeSetting("Режим", "Пиксели", "Пиксели", "Матрица", "Сетка", "Точки", "Только обводка");
   public final fun.shpak.setting.SingleModeSetting fillColorSetting = new fun.shpak.setting.SingleModeSetting("Стиль подсветки", "Курсор", "Курсор", "Волна", "Дыхание")
      .visible(() -> !this.boxColorSetting.is("Только обводка"));
   public final BooleanSetting outlineSetting = new BooleanSetting("Только целевая грань", false).visible(() -> !this.boxColorSetting.is("Только обводка"));
   public final BooleanSetting fillSetting = new BooleanSetting("3D Обводка", true);
   public final BooleanSetting fadeSetting = new BooleanSetting("Мини-обводка", true);
   public final BooleanSetting depthSetting = new BooleanSetting("Сквозь стены", true);
   public final SliderSetting outlineWidthSlider = new SliderSetting("Размер пикселей", 0.75F, 0.2F, 1.0F, 0.05F)
      .visible(() -> this.boxColorSetting.is("Пиксели") || this.boxColorSetting.is("Матрица"));
   public final SliderSetting fillAlphaSlider = new SliderSetting("Яркость пикселей", 0.55F, 0.1F, 1.0F, 0.05F)
      .visible(() -> !this.boxColorSetting.is("Только обводка"));
   public final SliderSetting outlineAlphaSlider = new SliderSetting("Заливка", 0.12F, 0.0F, 1.0F, 0.01F);
   public final SliderSetting animSpeedSlider = new SliderSetting("Толщина линий", 1.5F, 0.5F, 4.0F, 0.1F);
   public final SliderSetting expandSlider = new SliderSetting("Размер уголков", 0.24F, 0.1F, 0.5F, 0.02F).visible(this.fadeSetting::get);
   public final SliderSetting shrinkSlider = new SliderSetting("Плавность", 12.0F, 2.0F, 30.0F, 1.0F);
   public final SliderSetting fadeTimeSlider = new SliderSetting("Скорость затухания", 5.5F, 1.0F, 15.0F, 0.5F);
   public final BooleanSetting rainbowSetting = new BooleanSetting("Ванильная обводка", false);
   public Box targetBox = null;
   public Box renderBox = null;
   public BlockPos targetPos = null;
   public Direction blockDirection = null;
   public Vec3d blockCenterPos = null;
   public float breakProgress = 0.0F;
   public long renderTimer = 0L;

   public BlockOverlayModule() {
      super("BlockOverlay", "Красивая подсветка и 3D обводка блоков", Category.RENDER);
      this.addSettings(
         this.boxColorSetting,
         this.fillColorSetting,
         this.outlineSetting,
         this.fillSetting,
         this.fadeSetting,
         this.depthSetting,
         this.expandSlider,
         this.outlineWidthSlider,
         this.fillAlphaSlider,
         this.outlineAlphaSlider,
         this.animSpeedSlider,
         this.shrinkSlider,
         this.fadeTimeSlider,
         this.rainbowSetting
      );
   }

   public void drawBlockOutline(EventRender3D event, Box box3, float amount, long timestamp) {
      Vec3d vec3d = event.getCamera().getPos();
      MatrixStack matrixStack = event.getMatrices();
      matrixStack.push();
      matrixStack.translate(-vec3d.x, -vec3d.y, -vec3d.z);
      Matrix4f matrix4f = matrixStack.peek().getPositionMatrix();
      int count = fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0);
      int waveColor = fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(120);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      if (this.depthSetting.get()) {
         RenderSystem.disableDepthTest();
      } else {
         RenderSystem.enableDepthTest();
      }

      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      if (this.outlineAlphaSlider.getValue() > 0.005F) {
         this.renderSolidBox(matrix4f, box3, count, waveColor, amount * this.outlineAlphaSlider.getValue());
      }

      if (!this.boxColorSetting.is("Только обводка") && this.fillAlphaSlider.getValue() > 0.01F) {
         this.renderAnimatedOverlay(matrix4f, box3, amount, timestamp);
      }

      if (this.fadeSetting.get()) {
         this.renderThickOutline(matrix4f, box3, count, amount);
      }

      if (this.fillSetting.get()) {
         this.renderOutline(matrix4f, box3, waveColor, amount);
      }

      RenderSystem.enableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      matrixStack.pop();
   }

   public void renderSolidBox(Matrix4f matrix4f, Box box3, int fillColor, int outlineColor, float alpha) {
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
      float minX = (float)box3.minX;
      float minY = (float)box3.minY;
      float minZ = (float)box3.minZ;
      float maxX = (float)box3.maxX;
      float maxY = (float)box3.maxY;
      float maxZ = (float)box3.maxZ;
      int alphaInt = (int)(255.0F * MathHelper.clamp(alpha, 0.0F, 1.0F));
      int subAlphaInt = (int)(255.0F * MathHelper.clamp(alpha * 0.75F, 0.0F, 1.0F));
      int topColor = TextRenderHelper.blendColors(fillColor, alphaInt);
      int botColor = TextRenderHelper.blendColors(outlineColor, subAlphaInt);
      bufferBuilder.vertex(matrix4f, minX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, minX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, minX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, maxZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, minY, maxZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, minY, maxZ).color(botColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, maxZ).color(botColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, minX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, minX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, minY, maxZ).color(botColor);
      bufferBuilder.vertex(matrix4f, minX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, minX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, minZ).color(botColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, minZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, maxY, maxZ).color(topColor);
      bufferBuilder.vertex(matrix4f, maxX, minY, maxZ).color(botColor);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public boolean isRainbowEnabled() {
      return this.rainbowSetting.get();
   }

   public void renderThickOutline(Matrix4f matrix4f, Box box3, int count, float inputValue) {
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      RenderSystem.lineWidth(this.animSpeedSlider.getValue() * 1.65F);
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      int blendedOutlineColor = TextRenderHelper.blendColors(count, (int)(255.0F * MathHelper.clamp(inputValue, 0.0F, 1.0F)));
      float speed = (float)box3.minX;
      float dist = (float)box3.minY;
      float amount = (float)box3.minZ;
      float computedAmount = (float)box3.maxX;
      float firstAmount = (float)box3.maxY;
      float secondAmount = (float)box3.maxZ;
      float value = this.expandSlider.getValue();
      float thirdAmount = (computedAmount - speed) * value;
      float fourthAmount = (firstAmount - dist) * value;
      float fifthAmount = (secondAmount - amount) * value;
      this.renderCornerLines(bufferBuilder, matrix4f, speed, dist, amount, thirdAmount, fourthAmount, fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, computedAmount, dist, amount, -thirdAmount, fourthAmount, fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, speed, dist, secondAmount, thirdAmount, fourthAmount, -fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, computedAmount, dist, secondAmount, -thirdAmount, fourthAmount, -fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, speed, firstAmount, amount, thirdAmount, -fourthAmount, fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, computedAmount, firstAmount, amount, -thirdAmount, -fourthAmount, fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, speed, firstAmount, secondAmount, thirdAmount, -fourthAmount, -fifthAmount, blendedOutlineColor);
      this.renderCornerLines(bufferBuilder, matrix4f, computedAmount, firstAmount, secondAmount, -thirdAmount, -fourthAmount, -fifthAmount, blendedOutlineColor);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public void renderAnimatedOverlay(Matrix4f matrix4f, Box box3, float amount, long timestamp) {
      float computedAmount = (float)(timestamp % 100000000000L) / 1.0E9F;
      int index = !this.boxColorSetting.is("Пиксели") && !this.boxColorSetting.is("Матрица") && !this.boxColorSetting.is("Точки") ? 0 : 1;
      int computedIndex = !this.boxColorSetting.is("Сетка") && !this.boxColorSetting.is("Матрица") ? 0 : 1;
      Direction[] directionArray = Direction.values();
      if (index != 0) {
         RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
         BufferBuilder instance = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);

         for (Direction direction : directionArray) {
            if ((!this.outlineSetting.get() || this.blockDirection == null || direction == this.blockDirection) && this.canRenderFace(direction)) {
               this.renderFaceBorder(instance, matrix4f, box3, direction, amount, computedAmount);
            }
         }

         BufferRenderer.drawWithGlobalProgram(instance.end());
      }

      if (computedIndex != 0) {
         RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
         RenderSystem.lineWidth(1.0F);
         BufferBuilder computedInstance = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

         for (Direction firstDirection : directionArray) {
            if ((!this.outlineSetting.get() || this.blockDirection == null || firstDirection == this.blockDirection) && this.canRenderFace(firstDirection)) {
               this.renderFaceGlow(computedInstance, matrix4f, box3, firstDirection, amount);
            }
         }

         BufferRenderer.drawWithGlobalProgram(computedInstance.end());
      }
   }

   public void renderOutline(Matrix4f matrix4f, Box box3, int count, float inputAmount) {
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      RenderSystem.lineWidth(this.animSpeedSlider.getValue());
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      int blendedOutlineColor = TextRenderHelper.blendColors(count, (int)(255.0F * MathHelper.clamp(inputAmount * 0.75F, 0.0F, 1.0F)));
      float speed = (float)box3.minX;
      float dist = (float)box3.minY;
      float amount = (float)box3.minZ;
      float computedAmount = (float)box3.maxX;
      float firstAmount = (float)box3.maxY;
      float secondAmount = (float)box3.maxZ;
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, dist, amount, computedAmount, dist, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, dist, amount, computedAmount, dist, secondAmount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, dist, secondAmount, speed, dist, secondAmount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, dist, secondAmount, speed, dist, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, firstAmount, amount, computedAmount, firstAmount, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, firstAmount, amount, computedAmount, firstAmount, secondAmount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, firstAmount, secondAmount, speed, firstAmount, secondAmount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, firstAmount, secondAmount, speed, firstAmount, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, dist, amount, speed, firstAmount, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, dist, amount, computedAmount, firstAmount, amount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, computedAmount, dist, secondAmount, computedAmount, firstAmount, secondAmount, blendedOutlineColor);
      this.renderBlockOutline(bufferBuilder, matrix4f, speed, dist, secondAmount, speed, firstAmount, secondAmount, blendedOutlineColor);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      if (this.isEnabled() && IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         long computedRenderTimer = System.nanoTime();
         if (this.renderTimer == 0L) {
            this.renderTimer = computedRenderTimer;
         }

         float amount = MathHelper.clamp((float)(computedRenderTimer - this.renderTimer) / 1.0E9F, 5.0E-4F, 0.05F);
         this.renderTimer = computedRenderTimer;
         byte byteValue = 0;
         if (IMinecraft.mc.crosshairTarget instanceof BlockHitResult blockHit && blockHit.getType() == Type.BLOCK) {
            BlockPos computedTargetPos = blockHit.getBlockPos();
            BlockState blockState = IMinecraft.mc.world.getBlockState(computedTargetPos);
            if (!blockState.isAir() && IMinecraft.mc.world.getWorldBorder().contains(computedTargetPos)) {
               VoxelShape outlineShape = blockState.getOutlineShape(IMinecraft.mc.world, computedTargetPos);
               this.renderBox = !outlineShape.isEmpty() ? outlineShape.getBoundingBox().offset(computedTargetPos) : new Box(computedTargetPos);
               this.targetPos = computedTargetPos;
               this.blockDirection = blockHit.getSide();
               this.blockCenterPos = blockHit.getPos();
               byteValue = 1;
            }
         }

         if (byteValue != 0) {
            this.breakProgress = this.breakProgress + (1.0F - this.breakProgress) * Math.min(1.0F, amount * this.fadeTimeSlider.getValue() * 2.2F);
         } else {
            this.breakProgress = this.breakProgress + (0.0F - this.breakProgress) * Math.min(1.0F, amount * this.fadeTimeSlider.getValue() * 1.6F);
         }

         if (this.breakProgress <= 0.002F) {
            this.targetBox = null;
         } else {
            if (this.targetBox == null) {
               this.targetBox = this.renderBox;
            } else if (this.renderBox != null) {
               float progress = 1.0F - (float)Math.pow(1.0E-4, amount * this.shrinkSlider.getValue());
               double minX = MathHelper.lerp(progress, this.targetBox.minX, this.renderBox.minX);
               double minY = MathHelper.lerp(progress, this.targetBox.minY, this.renderBox.minY);
               double minZ = MathHelper.lerp(progress, this.targetBox.minZ, this.renderBox.minZ);
               double maxX = MathHelper.lerp(progress, this.targetBox.maxX, this.renderBox.maxX);
               double maxY = MathHelper.lerp(progress, this.targetBox.maxY, this.renderBox.maxY);
               double maxZ = MathHelper.lerp(progress, this.targetBox.maxZ, this.renderBox.maxZ);
               this.targetBox = new Box(minX, minY, minZ, maxX, maxY, maxZ);
            }

            if (this.targetBox != null) {
               Box computedTargetBox = this.targetBox;
               if (byteValue == 0 && this.breakProgress < 0.99F) {
                  double computedProgress = (1.0F - this.breakProgress) * 0.035;
                  double endValue = (this.targetBox.minX + this.targetBox.maxX) * 0.5;
                  double computedEndValue = (this.targetBox.minY + this.targetBox.maxY) * 0.5;
                  double firstEndValue = (this.targetBox.minZ + this.targetBox.maxZ) * 0.5;
                  computedTargetBox = new Box(
                     MathHelper.lerp(computedProgress, this.targetBox.minX, endValue),
                     MathHelper.lerp(computedProgress, this.targetBox.minY, computedEndValue),
                     MathHelper.lerp(computedProgress, this.targetBox.minZ, firstEndValue),
                     MathHelper.lerp(computedProgress, this.targetBox.maxX, endValue),
                     MathHelper.lerp(computedProgress, this.targetBox.maxY, computedEndValue),
                     MathHelper.lerp(computedProgress, this.targetBox.maxZ, firstEndValue)
                  );
               }

               this.drawBlockOutline(event, computedTargetBox, this.breakProgress, computedRenderTimer);
            }
         }
      }
   }

   public void renderCornerLines(BufferBuilder bufferBuilder, Matrix4f matrix4f, float secondAmount, float speed, float dist, float amount, float inputAmount, float firstAmount, int count) {
      bufferBuilder.vertex(matrix4f, secondAmount, speed, dist).color(count);
      bufferBuilder.vertex(matrix4f, secondAmount + amount, speed, dist).color(count);
      bufferBuilder.vertex(matrix4f, secondAmount, speed, dist).color(count);
      bufferBuilder.vertex(matrix4f, secondAmount, speed + inputAmount, dist).color(count);
      bufferBuilder.vertex(matrix4f, secondAmount, speed, dist).color(count);
      bufferBuilder.vertex(matrix4f, secondAmount, speed, dist + firstAmount).color(count);
   }

   public void renderBlockOutline(BufferBuilder bufferBuilder, Matrix4f matrix4f, float secondAmount, float speed, float dist, float amount, float inputAmount, float firstAmount, int count) {
      bufferBuilder.vertex(matrix4f, secondAmount, speed, dist).color(count);
      bufferBuilder.vertex(matrix4f, amount, inputAmount, firstAmount).color(count);
   }

   public void renderFaceBorder(BufferBuilder bufferBuilder, Matrix4f matrix4f, Box box3, Direction direction, float amount, float inputAmount) {
      float value = this.boxColorSetting.is("Точки") ? 0.32F : this.outlineWidthSlider.getValue();
      float computedAmount = (1.0F - value) * 0.5F;
      float firstAmount = (float)(box3.maxX - box3.minX);
      float secondAmount = (float)(box3.maxY - box3.minY);
      float thirdAmount = (float)(box3.maxZ - box3.minZ);
      float fourthAmount = 0.0018F;

      for (int index = 0; index < 16; index++) {
         float fifthAmount = index / 16.0F;
         float sixthAmount = (index + 1) / 16.0F;
         float seventhAmount = (sixthAmount - fifthAmount) * computedAmount;
         float progress = fifthAmount + seventhAmount;
         float computedProgress = sixthAmount - seventhAmount;

         for (int computedIndex = 0; computedIndex < 16; computedIndex++) {
            float eighthAmount = computedIndex / 16.0F;
            float ninthAmount = (computedIndex + 1) / 16.0F;
            float tenthAmount = (ninthAmount - eighthAmount) * computedAmount;
            float firstProgress = eighthAmount + tenthAmount;
            float secondProgress = ninthAmount - tenthAmount;
            float thirdProgress = (index + 0.5F) / 16.0F;
            float fourthProgress = (computedIndex + 0.5F) / 16.0F;
            Vec3d facePoint = this.calculateFacePoint(box3, direction, thirdProgress, fourthProgress, fourthAmount);
            float waveFactor = this.calculateWaveFactor(facePoint, index, computedIndex, inputAmount);
            if (!(waveFactor <= 0.01F)) {
               float computedValue = waveFactor * this.fillAlphaSlider.getValue() * amount;
               int waveColor = fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor((index * 14 + computedIndex * 14) % 360);
               int firstIndex = TextRenderHelper.blendColors(waveColor, (int)(255.0F * MathHelper.clamp(computedValue, 0.0F, 1.0F)));
               this.renderFaceQuad(bufferBuilder, matrix4f, box3, direction, progress, computedProgress, firstProgress, secondProgress, fourthAmount, firstIndex);
            }
         }
      }
   }

   public void renderFaceGlow(BufferBuilder bufferBuilder, Matrix4f matrix4f, Box box3, Direction direction, float amount) {
      int count = TextRenderHelper.blendColors(fun.shpak.util.render.ThemeWaveColorCache.INSTANCE.getWaveColor(0), (int)(255.0F * amount * 0.22F));
      float speed = 0.0014F;

      for (int index = 0; index <= 16; index++) {
         float dist = index / 16.0F;
         Vec3d vec3d = this.calculateFacePoint(box3, direction, dist, 0.0F, speed);
         Vec3d facePoint = this.calculateFacePoint(box3, direction, dist, 1.0F, speed);
         bufferBuilder.vertex(matrix4f, (float)vec3d.x, (float)vec3d.y, (float)vec3d.z).color(count);
         bufferBuilder.vertex(matrix4f, (float)facePoint.x, (float)facePoint.y, (float)facePoint.z).color(count);
         Vec3d computedFacePoint = this.calculateFacePoint(box3, direction, 0.0F, dist, speed);
         Vec3d firstFacePoint = this.calculateFacePoint(box3, direction, 1.0F, dist, speed);
         bufferBuilder.vertex(matrix4f, (float)computedFacePoint.x, (float)computedFacePoint.y, (float)computedFacePoint.z).color(count);
         bufferBuilder.vertex(matrix4f, (float)firstFacePoint.x, (float)firstFacePoint.y, (float)firstFacePoint.z).color(count);
      }
   }

   public boolean canRenderFace(Direction direction) {
      if (this.blockDirection == direction) {
         return true;
      } else if (this.targetPos != null && IMinecraft.mc.world != null) {
         BlockState blockState = IMinecraft.mc.world.getBlockState(this.targetPos.offset(direction));
         return !blockState.isOpaqueFullCube();
      } else {
         return true;
      }
   }

   public float calculateWaveFactor(Vec3d vec3d, int count, int count2, float inputAmount) {
      if (this.fillColorSetting.is("Курсор") && this.blockCenterPos != null) {
         double amount = vec3d.x - this.blockCenterPos.x;
         double delta = vec3d.y - this.blockCenterPos.y;
         double computedAmount = vec3d.z - this.blockCenterPos.z;
         float speed = (float)Math.sqrt(amount * amount + delta * delta + computedAmount * computedAmount);
         float dist = (float)Math.sin(inputAmount * 5.2F - speed * 7.5F) * 0.5F + 0.5F;
         float firstAmount = Math.max(0.0F, 1.0F - speed * 1.15F);
         return MathHelper.clamp(dist * 0.55F + firstAmount * 0.45F, 0.05F, 1.0F);
      }

      if (this.fillColorSetting.is("Волна")) {
         return (float)Math.sin(inputAmount * 4.2F + (count + count2) * 0.42F) * 0.42F + 0.58F;
      }

      float secondAmount = (float)Math.sin(inputAmount * 3.4F) * 0.35F + 0.65F;
      float thirdAmount = (float)Math.cos((count - 7.5F) * 0.3F) * (float)Math.cos((count2 - 7.5F) * 0.3F);
      return MathHelper.clamp(secondAmount * 0.8F + thirdAmount * 0.2F, 0.05F, 1.0F);
   }
   public Vec3d calculateFacePoint(Box boundingBox, Direction direction, float progress, float inputProgress, float amount) {
      double startValue = boundingBox.minX;
      double computedStartValue = boundingBox.minY;
      double firstStartValue = boundingBox.minZ;
      double endValue = boundingBox.maxX;
      double computedEndValue = boundingBox.maxY;
      double firstEndValue = boundingBox.maxZ;

      return switch (direction) {
         case UP -> new Vec3d(MathHelper.lerp(progress, startValue, endValue), computedEndValue + amount, MathHelper.lerp(inputProgress, firstStartValue, firstEndValue));
         case DOWN -> new Vec3d(MathHelper.lerp(progress, startValue, endValue), computedStartValue - amount, MathHelper.lerp(inputProgress, firstStartValue, firstEndValue));
         case NORTH -> new Vec3d(MathHelper.lerp(progress, startValue, endValue), MathHelper.lerp(inputProgress, computedStartValue, computedEndValue), firstStartValue - amount);
         case SOUTH -> new Vec3d(MathHelper.lerp(progress, startValue, endValue), MathHelper.lerp(inputProgress, computedStartValue, computedEndValue), firstEndValue + amount);
         case WEST -> new Vec3d(startValue - amount, MathHelper.lerp(inputProgress, computedStartValue, computedEndValue), MathHelper.lerp(progress, firstStartValue, firstEndValue));
         case EAST -> new Vec3d(endValue + amount, MathHelper.lerp(inputProgress, computedStartValue, computedEndValue), MathHelper.lerp(progress, firstStartValue, firstEndValue));
         default -> throw new MatchException(null, null);
      };
   }

   public void renderFaceQuad(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, Box box3, Direction direction, float inputProgress, float speed, float dist, float progress, float amount, int count
   ) {
      Vec3d vec3d = this.calculateFacePoint(box3, direction, inputProgress, dist, amount);
      Vec3d facePoint = this.calculateFacePoint(box3, direction, inputProgress, progress, amount);
      Vec3d computedFacePoint = this.calculateFacePoint(box3, direction, speed, progress, amount);
      Vec3d firstFacePoint = this.calculateFacePoint(box3, direction, speed, dist, amount);
      bufferBuilder.vertex(matrix4f, (float)vec3d.x, (float)vec3d.y, (float)vec3d.z).color(count);
      bufferBuilder.vertex(matrix4f, (float)facePoint.x, (float)facePoint.y, (float)facePoint.z).color(count);
      bufferBuilder.vertex(matrix4f, (float)computedFacePoint.x, (float)computedFacePoint.y, (float)computedFacePoint.z).color(count);
      bufferBuilder.vertex(matrix4f, (float)firstFacePoint.x, (float)firstFacePoint.y, (float)firstFacePoint.z).color(count);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.breakProgress = 0.0F;
      this.targetBox = null;
      this.renderBox = null;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.breakProgress = 0.0F;
      this.targetBox = null;
      this.renderBox = null;
      this.targetPos = null;
      this.blockDirection = null;
      this.blockCenterPos = null;
      this.renderTimer = System.nanoTime();
   }
}
