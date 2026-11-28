package fun.shpak.module.render;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.shpak.core.Shpak;
import fun.shpak.event.EventHandler;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.module.misc.ScoreboardHPModule;
import fun.shpak.util.render.FormattedTextTransformer;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.module.render.TrajectoriesModule;
import fun.shpak.event.OverlayRenderEvent;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.player.ModuleCategoryRegistry;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.TextRenderHelper;
import fun.shpak.util.system.ClientLogger;
import fun.shpak.util.render.FontFace;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.AmbientEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.WaterAnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class EntityESPModule extends Module {
   public static final EntityESPModule INSTANCE = new EntityESPModule();
   public final BooleanSetting playersSetting = new BooleanSetting("Игроки", true);
   public final BooleanSetting mobsSetting = new BooleanSetting("Мобы", true);
   public final BooleanSetting animalsSetting = new BooleanSetting("Животные", true);
   public final BooleanSetting itemsSetting = new BooleanSetting("Предметы", true);
   public final fun.shpak.setting.MultiToggleSetting displayModeSetting = new fun.shpak.setting.MultiToggleSetting("Отображать", this.playersSetting, this.mobsSetting, this.animalsSetting, this.itemsSetting);
   public final BooleanSetting tagsSetting = new BooleanSetting("Теги", true);
   public final BooleanSetting armorSetting = new BooleanSetting("Броня", true);
   public final fun.shpak.setting.MultiToggleSetting elementsModeSetting = new fun.shpak.setting.MultiToggleSetting("Элементы", this.tagsSetting, this.armorSetting);
   public final BooleanSetting showOurNicknameSetting = new BooleanSetting("Показывать название предмета", false).visible(this.tagsSetting::get);
   public final SliderSetting nameHeightSetting = new SliderSetting("Высота названия предмета", 0.5F, -60.0F, 60.0F, 0.5F).visible(this.showOurNicknameSetting::get);
   public final BooleanSetting boxSetting = new BooleanSetting("Бокс", true);
   public final BooleanSetting pulseSetting = new BooleanSetting("Пульсировать", true).visible(this.boxSetting::get);
   public final EntityESPModule.EspProjectionHelper espProjectionHelper = new EntityESPModule.EspProjectionHelper();
   public final ItemStack[] armorStacks = new ItemStack[4];
   public int colorValue = -1;
   public boolean espEnabled;
   public boolean espRenderingActive;
   public boolean drawBoxesEnabled;

   public static final int FRIEND_COLOR = NumberFormatUtil.rgbaFloat(88, 230, 138, 1.0F);
   public static final int NEUTRAL_COLOR = NumberFormatUtil.rgbaFloat(255, 190, 60, 1.0F);
   public static final int LOW_HEALTH_COLOR = NumberFormatUtil.rgbaFloat(239, 72, 54, 1.0F);
   public static final int MID_HEALTH_COLOR = NumberFormatUtil.rgbaFloat(255, 186, 56, 1.0F);
   public static final int HIGH_HEALTH_COLOR = NumberFormatUtil.rgbaFloat(66, 224, 120, 1.0F);

   public final List<EntityESPModule.EspEntityTarget> espTargets = new ArrayList<>();

   public final List<float[]> cornerPoints = new ArrayList<>();

   public static final Identifier WHITE_TEXTURE = Identifier.of("minecraft", "textures/misc/white.png");

   public EntityESPModule() {
      super("EntityESP", "Показывает игроков через стену", Category.RENDER);
      this.addSettings(this.displayModeSetting, this.elementsModeSetting);
      this.addSettings(this.showOurNicknameSetting, this.nameHeightSetting);
      this.addSettings(this.boxSetting, this.pulseSetting);
   }

   public boolean isEspEnabled() {
      return this.isEnabled() && this.boxSetting.get();
   }

   @EventHandler(priority = 100)
   public void onRender3D(EventRender3D event) {
      this.espProjectionHelper
         .beginFrame(
            event.getProjectionMatrix(),
            event.getCamera().getRotation(),
            event.getCamera().getPos(),
            event.getCamera().getPitch(),
            event.getCamera().getYaw(),
            event.getTickDelta(),
            (int)Math.ceil(IMinecraft.mc.getWindow().getFramebufferWidth() / 2.0),
            (int)Math.ceil(IMinecraft.mc.getWindow().getFramebufferHeight() / 2.0)
         );
      this.colorValue = TextRenderHelper.getRainbowColor();
      this.drawBoxesEnabled = this.boxSetting.get();
      this.espEnabled = this.tagsSetting.get();
      this.espRenderingActive = this.armorSetting.get();
      if (this.drawBoxesEnabled && IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         MatrixStack matrices = event.getMatrices();
         float progress = event.getTickDelta();
         boolean computedEnabled = this.pulseSetting.get();

         for (Entity entity : IMinecraft.mc.world.getEntities()) {
            if (this.isEnabled(entity) && !this.espProjectionHelper.shouldCullEntity(entity)) {
               this.drawEntityBox(matrices, entity, progress, computedEnabled, this.colorValue);
            }
         }
      }
   }

   public boolean shouldDrawTags() {
      return this.isEnabled() && this.tagsSetting.get();
   }

   public void drawEntityBox(MatrixStack matrices, Entity entity, float progress, boolean inputEnabled, int index) {
      if (IMinecraft.mc.gameRenderer != null) {
         Vec3d camera = IMinecraft.mc.gameRenderer.getCamera().getPos();
         double x = MathHelper.lerp(progress, entity.lastRenderX, entity.getX()) - camera.x;
         double y = MathHelper.lerp(progress, entity.lastRenderY, entity.getY()) - camera.y;
         double z = MathHelper.lerp(progress, entity.lastRenderZ, entity.getZ()) - camera.z;
         Box boundingBox = entity.getBoundingBox().offset(-entity.getX(), -entity.getY(), -entity.getZ());
         matrices.push();
         matrices.translate(x, y, z);
         boolean computedEnabled = isFriend(entity);
         int computedIndex = TrajectoriesModule.trajectoriesModule != null && TrajectoriesModule.trajectoriesModule.isTrackingProjectile(entity) ? 1 : 0;
         long currentTimeMillis = System.currentTimeMillis();
         double fifthAmount = currentTimeMillis / 1000.0;
         int color;
         if (computedIndex != 0) {
            color = TextRenderHelper.blendQuadColors(255, 60, 60, 255);
         } else if (computedEnabled) {
            float endValue = (float)((Math.sin(currentTimeMillis / 600.0) + 1.0) * 0.5);
            int computedColor = TextRenderHelper.blendQuadColors(40, 255, 80, 255);
            int firstColor = TextRenderHelper.blendQuadColors(90, 255, 140, 255);
            color = TextRenderHelper.interpolateColor(computedColor, firstColor, endValue);
         } else {
            color = index;
         }

         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         Matrix4f positionMatrix = matrices.peek().getPositionMatrix();
         Tessellator instance = Tessellator.getInstance();
         render3dBoxOutline(instance, positionMatrix, boundingBox, color, inputEnabled, fifthAmount);
         float amount = inputEnabled ? 0.65F + 0.35F * (float)((Math.sin(fifthAmount * 0.7 * 2.0 * Math.PI) + 1.0) * 0.5) : 0.85F;
         render3dBoxFill(instance, positionMatrix, boundingBox, color, amount);
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
         matrices.pop();
      }
   }

   public boolean isValidPlayerTarget(PlayerEntity player) {
      return this.shouldRenderPlayer(player, true);
   }

   public boolean isValidItemTarget(ItemEntity itemEntity) {
      return this.itemsSetting.get() && itemEntity.isAlive();
   }

   public static void renderBoxFace(
      BufferBuilder bufferBuilder,
      Matrix4f matrix4f,
      float sixthAmount,
      float speed,
      float dist,
      float amount,
      float inputAmount,
      float firstAmount,
      float secondAmount,
      float thirdAmount,
      float fourthAmount,
      float fifthAmount
   ) {
      bufferBuilder.vertex(matrix4f, sixthAmount, speed, dist).color(secondAmount, thirdAmount, fourthAmount, fifthAmount);
      bufferBuilder.vertex(matrix4f, amount, inputAmount, firstAmount).color(secondAmount, thirdAmount, fourthAmount, fifthAmount);
   }

   public static void render3dBoxFill(Tessellator tessellator, Matrix4f matrix4f, Box box3, int count, float fifthAmount) {
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      RenderSystem.lineWidth(1.0F);
      BufferBuilder bufferBuilder = tessellator.begin(DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
      float speed = (float)box3.minX;
      float dist = (float)box3.minY;
      float amount = (float)box3.minZ;
      float computedAmount = (float)box3.maxX;
      float firstAmount = (float)box3.maxY;
      float secondAmount = (float)box3.maxZ;
      float redFloat = TextRenderHelper.getRedFloat(count);
      float greenFloat = TextRenderHelper.getGreenFloat(count);
      float blueFloat = TextRenderHelper.getBlueFloat(count);
      renderBoxFace(bufferBuilder, matrix4f, speed, dist, amount, computedAmount, dist, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, dist, amount, computedAmount, dist, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, dist, secondAmount, speed, dist, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, speed, dist, secondAmount, speed, dist, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, speed, firstAmount, amount, computedAmount, firstAmount, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, firstAmount, amount, computedAmount, firstAmount, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, firstAmount, secondAmount, speed, firstAmount, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, speed, firstAmount, secondAmount, speed, firstAmount, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, speed, dist, amount, speed, firstAmount, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, dist, amount, computedAmount, firstAmount, amount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, computedAmount, dist, secondAmount, computedAmount, firstAmount, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      renderBoxFace(bufferBuilder, matrix4f, speed, dist, secondAmount, speed, firstAmount, secondAmount, redFloat, greenFloat, blueFloat, fifthAmount);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public static void render3dBoxOutline(Tessellator tessellator, Matrix4f matrix4f, Box box3, int count, boolean enabled, double fifthAmount) {
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      BufferBuilder bufferBuilder = tessellator.begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
      float secondAmount = (float)box3.minX;
      float speed = (float)box3.minY;
      float dist = (float)box3.minZ;
      float amount = (float)box3.maxX;
      float computedAmount = (float)box3.maxY;
      float firstAmount = (float)box3.maxZ;
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, dist, 0.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, dist, 1.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, firstAmount, 1.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, firstAmount, 0.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, dist, 0.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, firstAmount, 0.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, firstAmount, 1.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, dist, 1.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, dist, 0.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, dist, 0.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, dist, 1.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, dist, 1.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, firstAmount, 0.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, firstAmount, 1.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, firstAmount, 1.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, firstAmount, 0.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, dist, 0.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, speed, firstAmount, 0.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, firstAmount, 0.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, secondAmount, computedAmount, dist, 0.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, dist, 1.0F, 0.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, dist, 1.0F, 1.0F, 0.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, computedAmount, firstAmount, 1.0F, 1.0F, 1.0F, count, enabled, fifthAmount);
      drawBox(bufferBuilder, matrix4f, amount, speed, firstAmount, 1.0F, 0.0F, 1.0F, count, enabled, fifthAmount);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
   }

   public static boolean isFriend(Entity entity) {
      if (entity instanceof PlayerEntity player && Shpak.INSTANCE != null && Shpak.INSTANCE.friendStorage != null) {
         String computedName = player.getName().getString();
         String text = player.getGameProfile() != null ? player.getGameProfile().getName() : null;

         for (String firstText : Shpak.INSTANCE.friendStorage.getFriendNames()) {
            if (firstText.equalsIgnoreCase(computedName) || text != null && firstText.equalsIgnoreCase(text)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @EventHandler(priority = 100)
   public void onRenderOverlay(fun.shpak.event.OverlayRenderEvent event) {
      if (this.espProjectionHelper.frameReady && IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         int index = !this.espEnabled && !this.espRenderingActive ? 0 : 1;
         if (index != 0) {
            byte byteValue = 0;

            try {
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               RenderSystem.disableDepthTest();
               RenderSystem.depthMask(false);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               byteValue = (byte)(!Render2D.isFrameActive() ? 1 : 0);
               if (byteValue != 0) {
                  Render2D.beginFrame(event.getContext());
               }

               int computedIndex = 0;
               boolean computedEnabled = this.showOurNicknameSetting.get();
               this.espTargets.clear();

               for (Entity entity : IMinecraft.mc.world.getEntities()) {
                  try {
                     if (entity instanceof PlayerEntity firstEntity) {
                        if (this.isValidPlayerTarget(firstEntity) && !this.espProjectionHelper.shouldCullEntity(firstEntity)) {
                           EntityESPModule.EspBox2D rect = this.espProjectionHelper.projectEntityBox(firstEntity, 0.1);
                           if (rect != null) {
                              this.espTargets
                                 .add(new EntityESPModule.EspEntityTarget(firstEntity, rect, firstEntity.squaredDistanceTo(this.espProjectionHelper.cameraPos), 0));
                           }
                        }
                     } else if (entity instanceof ItemEntity itemEntity) {
                        if (this.espEnabled && this.isValidItemTarget(itemEntity) && computedIndex < 48 && !this.espProjectionHelper.shouldCullEntity(itemEntity)) {
                           EntityESPModule.EspBox2D computedRect = this.espProjectionHelper.projectEntityBox(itemEntity, 0.1);
                           if (computedRect != null) {
                              this.espTargets
                                 .add(new EntityESPModule.EspEntityTarget(itemEntity, computedRect, itemEntity.squaredDistanceTo(this.espProjectionHelper.cameraPos), 2));
                              computedIndex++;
                           }
                        }
                     } else if (entity instanceof LivingEntity secondEntity && this.isEnabled(secondEntity) && !this.espProjectionHelper.shouldCullEntity(secondEntity)) {
                        EntityESPModule.EspBox2D firstRect = this.espProjectionHelper.projectEntityBox(secondEntity, 0.1);
                        if (firstRect != null && this.espEnabled) {
                           this.espTargets
                              .add(new EntityESPModule.EspEntityTarget(secondEntity, firstRect, secondEntity.squaredDistanceTo(this.espProjectionHelper.cameraPos), 1));
                        }
                     }
                  } catch (Throwable exception) {
                     ClientLogger.logException("espEntity", "Сущность не отрисована в ESP", exception);
                  }
               }

               this.sortProjectedTargets(computedEnabled, event.getPartialTicks());
            } finally {
               if (byteValue != 0 && Render2D.isFrameActive()) {
                  Render2D.endRender();
               }

               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
         }
      }
   }

   public boolean isEnabled(Entity entity) {
      if (entity == null || entity.isRemoved() || entity instanceof ArmorStandEntity) {
         return false;
      } else if (entity instanceof PlayerEntity player) {
         return this.shouldRenderPlayer(player, false);
      } else if (!(entity instanceof ItemEntity itemEntity)) {
         if (!(entity instanceof LivingEntity target && target.isAlive())) {
            return false;
         } else if (isPassiveEntity(entity)) {
            return this.animalsSetting.get();
         } else {
            return isMonsterEntity(entity) ? this.mobsSetting.get() : false;
         }
      } else {
         return this.itemsSetting.get() && itemEntity.isAlive();
      }
   }

   public static void drawBox(
      BufferBuilder bufferBuilder, Matrix4f projectionMatrix, float amount, float inputAmount, float firstAmount, float secondAmount, float thirdAmount, float fourthAmount, int color, boolean inputEnabled, double fifthAmount
   ) {
      float redFloat = TextRenderHelper.getRedFloat(color);
      float greenFloat = TextRenderHelper.getGreenFloat(color);
      float blueFloat = TextRenderHelper.getBlueFloat(color);
      float sixthAmount;
      if (inputEnabled) {
         double computedAmount = Math.atan2(fourthAmount - 0.5, secondAmount - 0.5);
         double seventhAmount = fifthAmount * (Math.PI * 7.0 / 5.0) + thirdAmount * (Math.PI * 3.0 / 2.0) + computedAmount * 0.75 + Math.sin(thirdAmount * Math.PI + computedAmount) * 0.45;
         float eighthAmount = (float)((Math.sin(seventhAmount) + 1.0) * 0.5);
         sixthAmount = 0.1F + 0.18F * eighthAmount;
         float ninthAmount = eighthAmount * 0.35F;
         redFloat = Math.min(1.0F, redFloat + (1.0F - redFloat) * ninthAmount);
         greenFloat = Math.min(1.0F, greenFloat + (1.0F - greenFloat) * ninthAmount);
         blueFloat = Math.min(1.0F, blueFloat + (1.0F - blueFloat) * ninthAmount);
      } else {
         sixthAmount = 0.14F;
      }

      bufferBuilder.vertex(projectionMatrix, amount, inputAmount, firstAmount).color(redFloat, greenFloat, blueFloat, sixthAmount);
   }

   public void sortProjectedTargets(boolean inputEnabled, float amount) {
      if (!this.espTargets.isEmpty()) {
         if (this.espTargets.size() > 1) {
            this.espTargets.sort((espEntityTarget, inputEspEntityTarget) -> Double.compare(inputEspEntityTarget.distanceSq(), espEntityTarget.distanceSq()));
         }

         this.cornerPoints.clear();

         for (EntityESPModule.EspEntityTarget firstEspEntityTarget : this.espTargets) {
            try {
               EntityESPModule.EspBox2D espBox2D = firstEspEntityTarget.rect();
               int index = firstEspEntityTarget.kind() == 0 && this.espRenderingActive ? 1 : 0;
               String text = this.getTargetLabel(firstEspEntityTarget);
               float computedAmount = Float.MAX_VALUE;
               float firstAmount = Float.MAX_VALUE;
               float secondAmount = -Float.MAX_VALUE;
               float thirdAmount = -Float.MAX_VALUE;
               if (text != null) {
                  float tagWidth = this.getTagWidth(text);
                  float tagYPosition = this.getTagYPosition(espBox2D);
                  computedAmount = espBox2D.centerX() - tagWidth / 2.0F;
                  secondAmount = espBox2D.centerX() + tagWidth / 2.0F;
                  firstAmount = tagYPosition;
                  thirdAmount = tagYPosition + this.getSpeed();
               }

               if (index != 0) {
                  float fourthAmount = (this.espEnabled ? this.getTagYPosition(espBox2D) - 0.5F : espBox2D.minY() - 5.0F) - 8.0F;
                  computedAmount = Math.min(computedAmount, espBox2D.centerX() - 40.0F);
                  secondAmount = Math.max(secondAmount, espBox2D.centerX() + 40.0F);
                  firstAmount = Math.min(firstAmount, fourthAmount);
                  thirdAmount = Math.max(thirdAmount, fourthAmount + 8.0F);
               }

               int computedIndex = secondAmount > computedAmount ? 1 : 0;
               if (computedIndex != 0 && this.isBoxOffscreen(computedAmount, firstAmount, secondAmount, thirdAmount)) {
                  if (Render2D.isFrameActive()) {
                     Render2D.setupRender();
                  }

                  this.cornerPoints.clear();
               }

               switch (firstEspEntityTarget.kind()) {
                  case 0:
                     PlayerEntity player = (PlayerEntity)firstEspEntityTarget.entity();
                     if (text != null) {
                        this.drawNameTag(espBox2D.centerX(), this.getTagYPosition(espBox2D), text, isFriend(player));
                     }

                     if (this.espRenderingActive) {
                        this.renderArmorItems(player, espBox2D, this.espEnabled);
                     }

                     if (this.espEnabled) {
                        this.renderEntityNameTag(player, espBox2D, inputEnabled);
                     }
                     break;
                  case 1:
                     this.drawNameTag(espBox2D.centerX(), this.getTagYPosition(espBox2D), text, false);
                     this.renderEntityNameTag((LivingEntity)firstEspEntityTarget.entity(), espBox2D, inputEnabled);
                     break;
                  case 2:
                     this.drawNameTag(espBox2D.centerX(), this.getTagYPosition(espBox2D), text, false);
               }

               if (computedIndex != 0) {
                  this.cornerPoints.add(new float[]{computedAmount, firstAmount, secondAmount, thirdAmount});
               }
            } catch (Throwable exception) {
               ClientLogger.logException("espEntity", "Сущность не отрисована в ESP", exception);
            }
         }
      }
   }

   public static String formatItemStackLabel(ItemStack itemStack) {
      int count = itemStack.getCount();
      return formatItemName(itemStack) + (count > 1 ? " §7×" + count : "");
   }

   public String formatEntityTag(String text, boolean enabled, float inputAmount, float speed, float dist, boolean flag2) {
      if (text == null) {
         return null;
      }

      StringBuilder stringBuilder = new StringBuilder(text);
      if (enabled) {
         int count = Math.max(0, Math.round(inputAmount));
         int count2 = Math.max(0, Math.round(dist));
         float amount = Math.max(speed, inputAmount);
         float computedAmount = amount <= 0.0F ? 0.0F : MathHelper.clamp(inputAmount / amount, 0.0F, 1.0F);
         int count3 = flag2 ? FRIEND_COLOR : getHealthGradientColor(computedAmount);
         stringBuilder.append(" §#AAAAAA[§").append(formatRgbHex(count3)).append(count);
         if (count2 > 0) {
            stringBuilder.append("§#AAAAAA/§").append(formatRgbHex(NEUTRAL_COLOR)).append(count2);
         }

         stringBuilder.append("§#AAAAAA]");
      }

      if (flag2) {
         stringBuilder.append(" §#55FF55[Friend]");
      }

      return stringBuilder.toString();
   }

   public static String formatRgbHex(int index) {
      return "#" + String.format("%06X", index & 16777215);
   }

   public static String protectName(String text) {
      NameProtectModule nameProtectModule = ModuleCategoryRegistry.nameProtectModule;
      return nameProtectModule != null && nameProtectModule.isEnabled() ? nameProtectModule.replacePlayerName(text) : text;
   }

   public static String toLegacyFormattedString(Text text) {
      if (text == null) {
         return "";
      }

      StringBuilder builder = new StringBuilder();
      int[] intValues = new int[]{-1};
      boolean[] booleanValues = new boolean[]{false};
      boolean[] computedBooleanValues = new boolean[]{false};
      boolean[] firstBooleanValues = new boolean[]{false};
      boolean[] secondBooleanValues = new boolean[]{false};
      boolean[] thirdBooleanValues = new boolean[]{false};
      text.visit(
         (style, inputText) -> {
            int index = style != null && style.isBold() ? 1 : 0;
            int computedIndex = style != null && style.isItalic() ? 1 : 0;
            int firstIndex = style != null && style.isUnderlined() ? 1 : 0;
            int secondIndex = style != null && style.isStrikethrough() ? 1 : 0;
            int thirdIndex = style != null && style.isObfuscated() ? 1 : 0;
            int fourthIndex = !booleanValues[0] && !computedBooleanValues[0] && !firstBooleanValues[0] && !secondBooleanValues[0] && !thirdBooleanValues[0] ? 0 : 1;
            int fifthIndex = fourthIndex == 0
                  || (!booleanValues[0] || index != 0) && (!computedBooleanValues[0] || computedIndex != 0) && (!firstBooleanValues[0] || firstIndex != 0) && (!secondBooleanValues[0] || secondIndex != 0) && (!thirdBooleanValues[0] || thirdIndex != 0)
               ? 0
               : 1;
            if (fifthIndex != 0) {
               builder.append("§r");
               intValues[0] = -1;
               booleanValues[0] = false;
               computedBooleanValues[0] = false;
               firstBooleanValues[0] = false;
               secondBooleanValues[0] = false;
               thirdBooleanValues[0] = false;
            }

            if (style != null && style.getColor() != null) {
               int color = style.getColor().getRgb() & 16777215;
               if (color != intValues[0]) {
                  builder.append("§#");
                  String computedText = Integer.toHexString(color);

                  for (int sixthIndex = computedText.length(); sixthIndex < 6; sixthIndex++) {
                     builder.append('0');
                  }

                  builder.append(computedText);
                  intValues[0] = color;
               }
            } else if (intValues[0] != -1) {
               if (fifthIndex == 0) {
                  builder.append("§r");
               }

               intValues[0] = -1;
            }

            if (index != 0 && !booleanValues[0]) {
               builder.append("§l");
            }

            if (computedIndex != 0 && !computedBooleanValues[0]) {
               builder.append("§o");
            }

            if (firstIndex != 0 && !firstBooleanValues[0]) {
               builder.append("§n");
            }

            if (secondIndex != 0 && !secondBooleanValues[0]) {
               builder.append("§m");
            }

            if (thirdIndex != 0 && !thirdBooleanValues[0]) {
               builder.append("§k");
            }

            booleanValues[0] = (((index) & 1) != 0);
            computedBooleanValues[0] = (((computedIndex) & 1) != 0);
            firstBooleanValues[0] = (((firstIndex) & 1) != 0);
            secondBooleanValues[0] = (((secondIndex) & 1) != 0);
            thirdBooleanValues[0] = (((thirdIndex) & 1) != 0);
            builder.append(inputText);
            return Optional.empty();
         },
         Style.EMPTY
      );
      return builder.toString();
   }

   public boolean isBoxOffscreen(float amount, float inputAmount, float firstAmount, float secondAmount) {
      for (int index = 0; index < this.cornerPoints.size(); index++) {
         float[] floatValues = this.cornerPoints.get(index);
         if (amount < floatValues[2] && firstAmount > floatValues[0] && inputAmount < floatValues[3] && secondAmount > floatValues[1]) {
            return true;
         }
      }

      return false;
   }

   public static fun.shpak.util.render.FontFace getWidth() {
      return Fonts.fontBold;
   }

   public void renderEntityNameTag(LivingEntity target, EntityESPModule.EspBox2D espBox2D, boolean inputEnabled) {
      if (inputEnabled) {
         float amount = espBox2D.bottomCenterX();
         float value = espBox2D.maxY() + this.nameHeightSetting.getValue();
         ItemStack mainHandStack = target.getMainHandStack();
         if (!mainHandStack.isEmpty()) {
            value = this.renderHeldItem(mainHandStack, amount, value);
         }

         ItemStack offHandStack = target.getOffHandStack();
         if (!offHandStack.isEmpty()) {
            this.renderHeldItem(offHandStack, amount, value);
         }
      }
   }

   public static int getHealthGradientColor(float amount) {
      return amount < 0.5F ? NumberFormatUtil.getColor(LOW_HEALTH_COLOR, MID_HEALTH_COLOR, amount * 2.0F) : NumberFormatUtil.getColor(MID_HEALTH_COLOR, HIGH_HEALTH_COLOR, (amount - 0.5F) * 2.0F);
   }

   public float getTagYPosition(EntityESPModule.EspBox2D espBox2D) {
      return espBox2D.minY() - 5.0F - this.getSpeed();
   }

   public String getTargetLabel(EntityESPModule.EspEntityTarget espEntityTarget) {
      return switch (espEntityTarget.kind()) {
         case 0 -> {
            if (!this.espEnabled) {
               yield null;
            } else {
               PlayerEntity player = (PlayerEntity)espEntityTarget.entity();
               String text = fun.shpak.util.render.FormattedTextTransformer.replaceGlyphs(protectName(toLegacyFormattedString(getProtectedPlayerName(player))));
               yield this.formatEntityTag(text, true, ScoreboardHPModule.getHealth(player), player.getMaxHealth(), player.getAbsorptionAmount(), isFriend(player));
            }
         }
         case 1 -> {
            LivingEntity target = (LivingEntity)espEntityTarget.entity();
            String displayName = fun.shpak.util.render.FormattedTextTransformer.replaceGlyphs(toLegacyFormattedString(target.getDisplayName()));
            yield this.formatEntityTag(displayName, true, ScoreboardHPModule.getHealth(target), target.getMaxHealth(), target.getAbsorptionAmount(), false);
         }
         default -> formatItemStackLabel(((ItemEntity)espEntityTarget.entity()).getStack());
      };
   }

   public void renderArmorItems(PlayerEntity player, EntityESPModule.EspBox2D espBox2D, boolean inputEnabled) {
      int index = 0;

      for (ItemStack itemStack : player.getArmorItems()) {
         if (index >= 4) {
            break;
         }

         this.armorStacks[index++] = itemStack;
      }

      while (index < 4) {
         this.armorStacks[index++] = ItemStack.EMPTY;
      }

      ItemStack mainHandStack = player.getMainHandStack();
      ItemStack offHandStack = player.getOffHandStack();
      int computedIndex = 0;

      for (int firstIndex = 0; firstIndex < 4; firstIndex++) {
         if (!this.armorStacks[firstIndex].isEmpty()) {
            computedIndex++;
         }
      }

      if (!offHandStack.isEmpty()) {
         computedIndex++;
      }

      if (!mainHandStack.isEmpty()) {
         computedIndex++;
      }

      if (computedIndex != 0) {
         float height = 8.0F;
         float amount = height + 1.5F;
         float computedAmount = computedIndex * height + (computedIndex - 1) * 1.5F;
         float x = espBox2D.centerX() - computedAmount / 2.0F;
         float y = inputEnabled ? espBox2D.minY() - 5.0F - this.getSpeed() - 0.5F - height : espBox2D.minY() - 5.0F - height;

         for (int secondIndex = 3; secondIndex >= 0; secondIndex--) {
            ItemStack computedItemStack = this.armorStacks[secondIndex];
            if (!computedItemStack.isEmpty()) {
               this.renderItemIcon(computedItemStack, x, y, height);
               x += amount;
            }
         }

         if (!offHandStack.isEmpty()) {
            this.renderItemIcon(offHandStack, x, y, height);
            x += amount;
         }

         if (!mainHandStack.isEmpty()) {
            this.renderItemIcon(mainHandStack, x, y, height);
         }
      }
   }

   public static String formatItemName(ItemStack itemStack) {
      String computedName = toLegacyFormattedString(itemStack.getName());
      if (!computedName.contains("§")) {
         int index = getItemNameColor(itemStack) & 16777215;
         String text = Integer.toHexString(index);
         StringBuilder builder = new StringBuilder("§#");

         for (int computedIndex = text.length(); computedIndex < 6; computedIndex++) {
            builder.append('0');
         }

         builder.append(text);
         computedName = builder.toString() + computedName;
      }

      return fun.shpak.util.render.FormattedTextTransformer.replaceGlyphs(computedName);
   }

   public float getSpeed() {
      return getWidth().getLineHeight(6.5F) + 2.5F;
   }

   public float getTagWidth(String text) {
      return getWidth().getStringWidth(text, 6.5F) + 4.0F;
   }

   public void drawNameTag(float amount, float y, String text, boolean inputEnabled) {
      if (text != null) {
         fun.shpak.util.render.FontFace fontFace = getWidth();
         float width = this.getTagWidth(text);
         float height = this.getSpeed();
         float x = amount - width / 2.0F;
         Render2D.drawQuad(x, y, width, height, inputEnabled ? -871355880 : -871099376);
         float computedY = fontFace.getRightAlignedX("A0", y + height / 2.0F, 6.5F);
         fontFace.drawString(text, x + 2.0F, computedY, 6.5F, -1);
      }
   }

   public static Text getProtectedPlayerName(PlayerEntity player) {
      Text displayName = player.getDisplayName();
      NameProtectModule nameProtectModule = ModuleCategoryRegistry.nameProtectModule;
      return nameProtectModule != null && nameProtectModule.isEnabled() ? nameProtectModule.protectText(displayName) : displayName;
   }

   public static boolean isArmorPiece(ItemStack itemStack) {
      return itemStack.isIn(ItemTags.HEAD_ARMOR) || itemStack.isIn(ItemTags.CHEST_ARMOR) || itemStack.isIn(ItemTags.LEG_ARMOR) || itemStack.isIn(ItemTags.FOOT_ARMOR);
   }

   public float renderHeldItem(ItemStack itemStack, float amount, float speed) {
      this.drawNameTag(amount, speed, formatItemStackLabel(itemStack), false);
      return speed + this.getSpeed() + 1.5F;
   }

   public static boolean isMonsterEntity(Entity entity) {
      return entity instanceof MobEntity && !isPassiveEntity(entity) && !(entity instanceof PlayerEntity);
   }

   public static boolean isVisible(PlayerEntity playerEntity) {
      SeeInvisiblesModule seeInvisiblesModule = ModuleCategoryRegistry.seeInvisiblesModule;
      return seeInvisiblesModule != null && seeInvisiblesModule.isVisible(playerEntity);
   }

   public static boolean isPassiveEntity(Entity entity) {
      return entity instanceof AnimalEntity || entity instanceof WaterAnimalEntity || entity instanceof AmbientEntity;
   }

   public boolean shouldRenderPlayer(PlayerEntity playerEntity, boolean inputEnabled) {
      if (!this.playersSetting.get()) {
         return false;
      } else if (playerEntity == null || !playerEntity.isAlive()) {
         return false;
      } else {
         return playerEntity == IMinecraft.mc.player && this.isCameraValid() ? false : !inputEnabled || !playerEntity.isInvisible() || isVisible(playerEntity);
      }
   }

   public void renderItemIcon(ItemStack itemStack, float x, float y, float height) {
      Render2D.drawQuad(x, y, height, height, -871099376);
      Integer integer = getDurabilityColor(itemStack);
      if (integer != null) {
         float currentTimeMillis = (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.006283185307179587));
         int index = Math.round((0.3F + 0.55F * currentTimeMillis) * 255.0F);
         Render2D.drawQuad(x, y, height, height, index << 24 | integer);
      }

      float amount = (height - 1.5F) / 16.0F;
      float computedAmount = x + 0.75F;
      float firstAmount = y + 0.75F;
      ItemIconRenderer.renderItemIcon(itemStack, computedAmount, firstAmount, amount, 1.0F);
      renderDurabilityBar(itemStack, computedAmount, firstAmount, amount);
   }

   public static void renderDurabilityBar(ItemStack itemStack, float amount, float inputAmount, float firstAmount) {
      if (itemStack.isItemBarVisible()) {
         float computedAmount = 16.0F * firstAmount;
         float secondAmount = Math.max(2.0F * firstAmount, 1.0F);
         float thirdAmount = amount + 2.0F * firstAmount;
         float fourthAmount = computedAmount - 4.0F * firstAmount;
         float fifthAmount = inputAmount + computedAmount - secondAmount;
         float sixthAmount = secondAmount / 2.0F;
         Render2D.drawTexturedRectDetailed(WHITE_TEXTURE, thirdAmount, fifthAmount, fourthAmount, secondAmount, 0.0F, 0.0F, 1.0F, 1.0F, NumberFormatUtil.rgbaFloat(0, 0, 0, 0.8F), 1.0F, sixthAmount);
         float seventhAmount = fourthAmount * itemStack.getItemBarStep() / 13.0F;
         if (seventhAmount > 0.35F) {
            int color = itemStack.getItemBarColor();
            Render2D.drawTexturedRectDetailed(
               WHITE_TEXTURE,
               thirdAmount,
               fifthAmount,
               seventhAmount,
               secondAmount,
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               NumberFormatUtil.rgbaFloat(NumberFormatUtil.getRed(color), NumberFormatUtil.getGreen(color), NumberFormatUtil.getBlue(color), 1.0F),
               1.0F,
               sixthAmount
            );
         }
      }
   }

   public boolean isCameraValid() {
      return IMinecraft.mc != null && IMinecraft.mc.gameRenderer != null && !IMinecraft.mc.gameRenderer.getCamera().isThirdPerson();
   }

   public static int getItemNameColor(ItemStack itemStack) {
      Text computedName = itemStack.getName();
      if (computedName != null) {
         int[] intValues = new int[]{0};
         boolean[] booleanValues = new boolean[]{false};
         computedName.visit((style, text) -> {
            if (!booleanValues[0] && style != null && style.getColor() != null) {
               intValues[0] = 0xFF000000 | style.getColor().getRgb();
               booleanValues[0] = true;
            }

            return booleanValues[0] ? Optional.of(text) : Optional.empty();
         }, Style.EMPTY);
         if (booleanValues[0]) {
            return intValues[0];
         }
      }
      return switch (itemStack.getRarity()) {
         case UNCOMMON -> TextRenderHelper.blendQuadColors(255, 255, 85, 255);
         case RARE -> TextRenderHelper.blendQuadColors(85, 255, 255, 255);
         case EPIC -> TextRenderHelper.blendQuadColors(255, 85, 255, 255);
         case COMMON -> -1;
         default -> throw new MatchException(null, null);
      };
   }

   public static Integer getDurabilityColor(ItemStack itemStack) {
      ItemEnchantmentsComponent orDefault = (ItemEnchantmentsComponent)itemStack.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
      if (orDefault.getEnchantments().isEmpty()) {
         return null;
      }

      int index = 0;
      int computedIndex = 0;

      for (RegistryEntry registryEntry : orDefault.getEnchantments()) {
         int level = orDefault.getLevel(registryEntry);
         if (registryEntry.matchesKey(Enchantments.MENDING)) {
            index = Math.max(index, level);
         } else if (registryEntry.matchesKey(Enchantments.KNOCKBACK)) {
            computedIndex = Math.max(computedIndex, level);
         }
      }

      if (index >= 2 && isArmorPiece(itemStack)) {
         return 14826042;
      } else if (index == 1 && isArmorPiece(itemStack)) {
         return 2278986;
      } else {
         return computedIndex >= 1 && itemStack.isIn(ItemTags.SWORDS) ? 14729248 : null;
      }
   }

   @Override
   public void onDisable() {
      this.espProjectionHelper.render2dEsp();
      super.onDisable();
   }

   public record EspBox2D(float centerX, float minY, float bottomCenterX, float maxY) {
   }

   public record EspEntityTarget(Entity entity, EntityESPModule.EspBox2D rect, double distanceSq, int kind) {
   }

   public static final class EspProjectionHelper {

      public final Matrix4f matrix = new Matrix4f();
      public final Quaternionf rotation = new Quaternionf();
      public Vec3d cameraPos = Vec3d.ZERO;
      public float tickDelta;
      public int scaledWidth;
      public int scaledHeight;
      public boolean frameReady;
      public final Vector3f tempVec = new Vector3f();
      public final Vector4f clipVec = new Vector4f();
      public final EntityESPModule.Vector3fHolder holder = new EntityESPModule.Vector3fHolder();
      public final Vector3f lookVector = new Vector3f();

      public void render2dEsp() {
         this.frameReady = false;
      }

      public void beginFrame(Matrix4f proj, Quaternionf rot, Vec3d camPos, float pitch, float yaw, float tickDelta, int fbW, int fbH) {
         this.frameReady = true;
         this.matrix.set(proj);
         this.cameraPos = camPos;
         this.rotation.set(rot).conjugate();
         Vec3d look = Vec3d.fromPolar(pitch, yaw);
         this.lookVector.set((float)look.x, (float)look.y, (float)look.z);
         this.tickDelta = tickDelta;
         this.scaledWidth = fbW;
         this.scaledHeight = fbH;
      }

      public EntityESPModule.EspBox2D projectEntityBox(Entity entity, double amount) {
         double x = MathHelper.lerp(this.tickDelta, entity.lastRenderX, entity.getX());
         double y = MathHelper.lerp(this.tickDelta, entity.lastRenderY, entity.getY());
         double z = MathHelper.lerp(this.tickDelta, entity.lastRenderZ, entity.getZ());
         if (!this.worldToScreen(x, y + entity.getHeight() + amount, z, this.holder)) {
            return null;
         }

         float centerX = this.holder.screenX;
         float minY = this.holder.screenY;
         if (!this.worldToScreen(x, y, z, this.holder)) {
            return null;
         }

         float bottomCenterX = this.holder.screenX;
         float maxY = this.holder.screenY;
         return !this.isPointOnScreen(centerX, minY) && !this.isPointOnScreen(bottomCenterX, maxY) ? null : new EntityESPModule.EspBox2D(centerX, minY, bottomCenterX, maxY);
      }

      public boolean shouldCullEntity(Entity entity) {
         if (entity == null) {
            return true;
         }

         double x = entity.getX() - this.cameraPos.x;
         double y = entity.getY() + entity.getHeight() * 0.5 - this.cameraPos.y;
         double z = entity.getZ() - this.cameraPos.z;
         double amount = x * x + y * y + z * z;
         if (amount > 16384.0) {
            return true;
         }

         if (amount > 16.0) {
            double computedAmount = x * this.lookVector.x + y * this.lookVector.y + z * this.lookVector.z;
            if (computedAmount < -2.0) {
               return true;
            }
         }

         return false;
      }

      public boolean isPointOnScreen(float x, float y) {
         return x >= -120.0F && x <= this.scaledWidth + 120.0F && y >= -120.0F && y <= this.scaledHeight + 120.0F;
      }

      public boolean worldToScreen(double amount, double inputAmount, double firstAmount, EntityESPModule.Vector3fHolder vector3fHolder) {
         this.tempVec.set((float)(amount - this.cameraPos.x), (float)(inputAmount - this.cameraPos.y), (float)(firstAmount - this.cameraPos.z));
         this.tempVec.rotate(this.rotation);
         this.clipVec.set(this.tempVec.x, this.tempVec.y, this.tempVec.z, 1.0F);
         this.matrix.transform(this.clipVec);
         float computedAmount = this.clipVec.w;
         if (computedAmount <= 0.05F) {
            return false;
         } else {
            float screenX = (this.clipVec.x / computedAmount * 0.5F + 0.5F) * this.scaledWidth;
            float screenY = (1.0F - (this.clipVec.y / computedAmount * 0.5F + 0.5F)) * this.scaledHeight;
            if (!Float.isNaN(screenX) && !Float.isNaN(screenY) && !Float.isInfinite(screenX) && !Float.isInfinite(screenY)) {
               vector3fHolder.screenX = screenX;
               vector3fHolder.screenY = screenY;
               vector3fHolder.screenDepth = this.clipVec.z / computedAmount;
               return true;
            } else {
               return false;
            }
         }
      }
   }

   public static final class Vector3fHolder {
      public float screenX;
      public float screenY;
      public float screenDepth;
   }
}
