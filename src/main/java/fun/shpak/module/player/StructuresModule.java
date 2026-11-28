package fun.shpak.module.player;
import fun.shpak.render.*;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;
import net.minecraft.util.math.Position;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.Vec3i;
import org.joml.Matrix4fc;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventPostTick;
import fun.shpak.event.EventRender2D;
import fun.shpak.event.EventRender3D;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.render.ItemIconRenderer;
import fun.shpak.module.player.StructuresModule.StructureRenderInfo;
import fun.shpak.module.player.StructuresModule.IconDraw;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.NumberFormatUtil;
import fun.shpak.util.render.Fonts;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.FontFace;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

public class StructuresModule extends Module {
   public static final StructuresModule INSTANCE = new StructuresModule();
   public static final HashSet<Block> STRUCTURE_BLOCKS = new HashSet<>();
   public static final ItemStack TRAP_ICON;
   public static final ItemStack PLATFORM_ICON;
   public final ConcurrentHashMap<BlockPos, StructuresModule.StructureEntry> structureEntryMap = new ConcurrentHashMap<>();
   public final ConcurrentHashMap<BlockPos, Block> structureBlockMap = new ConcurrentHashMap<>();
   public final List<IconDraw> iconDrawList = new ArrayList<>();
   public ClientWorld clientWorld;
   public final Matrix4f matrix4f = new Matrix4f();
   public Vec3d originPos = Vec3d.ZERO;

   public StructuresModule() {
      super("Structures", "Отображает время до исчезновения структур трапки и пласта", Category.PLAYER);
   }

   static {
      for (StructuresModule.TrapType trapType : StructuresModule.TrapType.values()) {
         STRUCTURE_BLOCKS.addAll(trapType.blockSet);
      }

      for (StructuresModule.PlastType plastType : StructuresModule.PlastType.values()) {
         STRUCTURE_BLOCKS.addAll(plastType.targetBlocks);
         STRUCTURE_BLOCKS.addAll(plastType.optionalBlocks);
      }

      TRAP_ICON = Items.NETHERITE_SCRAP.getDefaultStack();
      PLATFORM_ICON = Items.DRIED_KELP.getDefaultStack();
   }

   @EventHandler
   public void onRender2D(EventRender2D event) {
      if (IMinecraft.mc.world != null && IMinecraft.mc.player != null && !this.structureEntryMap.isEmpty()) {
         int index = !Render2D.isFrameActive() ? 1 : 0;
         if (index != 0) {
            Render2D.beginFrame(event.getDrawContext());
         }

         try {
            this.iconDrawList.clear();

            for (StructuresModule.StructureEntry entry : this.structureEntryMap.values()) {
               if (!(IMinecraft.mc.player.getPos().distanceTo(entry.centerPos) > 100.0)
                  && (entry.structureBox == null || !this.isPlayerInside(entry.structureBox))) {
                  Vector2f position = this.projectToScreen(entry.centerPos);
                  if (position != null) {
                     this.drawStructureLabel(entry, position.x, position.y, 1.0F);
                  }
               }
            }

            Render2D.setupRender();

            for (IconDraw iconDraw : this.iconDrawList) {
               ItemIconRenderer.render(event.getDrawContext(), iconDraw.stack(), iconDraw.x(), iconDraw.y(), iconDraw.size() / 16.0F, iconDraw.alpha());
            }
         } finally {
            if (index != 0) {
               Render2D.endRender();
            }
         }
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (event.getDirection() == EventPacket.Direction.RECEIVE && IMinecraft.mc.world != null && IMinecraft.mc.player != null) {
         if (event.getPacket() instanceof ChunkDeltaUpdateS2CPacket chunkDeltaUpdateS2CPacket) {
            IMinecraft.mc.execute(() -> chunkDeltaUpdateS2CPacket.visitUpdates((blockPos, blockState) -> {
               if (!blockState.isAir() && STRUCTURE_BLOCKS.contains(blockState.getBlock())) {
                  this.structureBlockMap.put(blockPos.toImmutable(), blockState.getBlock());
               }
            }));
         } else {
            if (event.getPacket() instanceof BlockUpdateS2CPacket blockUpdateS2CPacket && !blockUpdateS2CPacket.getState().isAir() && STRUCTURE_BLOCKS.contains(blockUpdateS2CPacket.getState().getBlock())) {
               IMinecraft.mc.execute(() -> this.structureBlockMap.put(blockUpdateS2CPacket.getPos().toImmutable(), blockUpdateS2CPacket.getState().getBlock()));
            }
         }
      }
   }

   @EventHandler
   public void onRender3D(EventRender3D event) {
      this.matrix4f.set(event.getProjectionMatrix()).mul(event.getPositionMatrix());
      this.originPos = event.getCamera().getPos();
   }

   @EventHandler
   public void onPostTick(EventPostTick event) {
      this.structureEntryMap.entrySet().removeIf(entry -> System.currentTimeMillis() - entry.getValue().spawnTime > entry.getValue().structureTimestamp);
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         if (IMinecraft.mc.world != this.clientWorld) {
            this.clientWorld = IMinecraft.mc.world;
            this.structureBlockMap.clear();
            this.structureEntryMap.clear();
         }

         if (!this.structureBlockMap.isEmpty()) {
            if (this.structureBlockMap.size() >= 2) {
               HashSet entries = new HashSet<>(this.structureBlockMap.values());
               StructuresModule.TrapType trapType = null;

               for (StructuresModule.TrapType firstTrapType : StructuresModule.TrapType.values()) {
                  if (firstTrapType.blockSet.equals(entries)) {
                     trapType = firstTrapType;
                     break;
                  }
               }

               StructuresModule.PlastType plastType = null;
               StructuresModule.PlastType[] plastTypeArray = StructuresModule.PlastType.values();
               int minY = plastTypeArray.length;
               int minZ = 0;

               label79: {
                  StructuresModule.PlastType firstPlastType;
                  while (true) {
                     if (minZ >= minY) {
                        break label79;
                     }

                     firstPlastType = plastTypeArray[minZ];
                     if (firstPlastType.targetBlocks.equals(entries)) {
                        break;
                     }

                     if (!firstPlastType.optionalBlocks.isEmpty()) {
                        HashSet computedEntries = new HashSet<>(firstPlastType.targetBlocks);
                        computedEntries.addAll(firstPlastType.optionalBlocks);
                        if (computedEntries.equals(entries)) {
                           break;
                        }
                     }

                     minZ++;
                  }

                  plastType = firstPlastType;
               }

               if (trapType != null || plastType != null) {
                  int minX = Integer.MAX_VALUE;
                  minY = Integer.MAX_VALUE;
                  minZ = Integer.MAX_VALUE;
                  int maxX = Integer.MIN_VALUE;
                  int maxY = Integer.MIN_VALUE;
                  int maxZ = Integer.MIN_VALUE;

                  for (BlockPos blockPos : this.structureBlockMap.keySet()) {
                     minX = Math.min(minX, blockPos.getX());
                     minY = Math.min(minY, blockPos.getY());
                     minZ = Math.min(minZ, blockPos.getZ());
                     maxX = Math.max(maxX, blockPos.getX() + 1);
                     maxY = Math.max(maxY, blockPos.getY() + 1);
                     maxZ = Math.max(maxZ, blockPos.getZ() + 1);
                  }

                  Box structureBox = new Box(minX, minY, minZ, maxX, maxY, maxZ);
                  BlockPos center = BlockPos.ofFloored(structureBox.getCenter());
                  int index = IMinecraft.mc.getCurrentServerEntry() != null
                        && IMinecraft.mc.getCurrentServerEntry().address.toLowerCase(Locale.ROOT).contains("spooky")
                     ? 1
                     : 0;
                  if (trapType != null) {
                     this.structureEntryMap.put(center, new StructuresModule.StructureEntry(center, trapType.name, TRAP_ICON, trapType.durationMillis, structureBox));
                  } else {
                     this.structureEntryMap
                        .put(
                           center,
                           new StructuresModule.StructureEntry(
                              center,
                              plastType.name2,
                              PLATFORM_ICON,
                              plastType == StructuresModule.PlastType.DRAGON && index != 0 ? 20000L : (structureBox.getLengthY() <= 2.0 ? 60000L : 20000L),
                              structureBox
                           )
                        );
                  }
               }
            }

            this.structureBlockMap.clear();
         }
      } else {
         this.structureBlockMap.clear();
      }
   }

   public static String formatRemainingTime(long timestamp) {
      return formatDuration(timestamp);
   }

   public List<StructureRenderInfo> getStructureRenderInfos() {
      ArrayList structureRenderInfos = new ArrayList();
      if (this.isEnabled() && IMinecraft.mc.player != null && IMinecraft.mc.world != null) {
         long currentTimeMillis = System.currentTimeMillis();

         for (StructuresModule.StructureEntry structureEntry : this.structureEntryMap.values()) {
            if (structureEntry.structureBox != null && this.isPlayerInside(structureEntry.structureBox)) {
               long remainingMs = Math.max(0L, structureEntry.structureTimestamp - (currentTimeMillis - structureEntry.spawnTime));
               if (remainingMs > 0L) {
                  structureRenderInfos.add(new StructureRenderInfo(structureEntry.centerBlockPos, structureEntry.structureName, structureEntry.icon, remainingMs, structureEntry.structureTimestamp));
               }
            }
         }

         return structureRenderInfos;
      } else {
         return structureRenderInfos;
      }
   }

   public boolean isPlayerInside(Box box) {
      return IMinecraft.mc.player.getX() >= box.minX
         && IMinecraft.mc.player.getX() < box.maxX
         && IMinecraft.mc.player.getZ() >= box.minZ
         && IMinecraft.mc.player.getZ() < box.maxZ
         && IMinecraft.mc.player.getY() >= box.minY - 1.0
         && IMinecraft.mc.player.getY() < box.maxY + 1.0;
   }

   public static String formatDuration(long timestamp) {
      return timestamp >= 60000L ? timestamp / 60000L + "мин" : (timestamp + 999L) / 1000L + "с";
   }

   public Vector2f projectToScreen(Vec3d position) {
      if (this.originPos == null) {
         return null;
      }

      Vector4f vector4f = new Vector4f((float)(position.x - this.originPos.x), (float)(position.y - this.originPos.y), (float)(position.z - this.originPos.z), 1.0F);
      this.matrix4f.transform(vector4f);
      return Float.isFinite(vector4f.w) && !(vector4f.w <= 0.001F) && !(Math.abs(vector4f.x / vector4f.w) > 1.5F) && !(Math.abs(vector4f.y / vector4f.w) > 1.5F)
         ? new Vector2f(
            (vector4f.x / vector4f.w + 1.0F) * IMinecraft.mc.getWindow().getFramebufferWidth() * 0.25F,
            (1.0F - vector4f.y / vector4f.w) * IMinecraft.mc.getWindow().getFramebufferHeight() * 0.25F
         )
         : null;
   }

   public void drawStructureLabel(StructuresModule.StructureEntry entry, float screenX, float screenY, float alpha) {
      long remainingMs = Math.max(0L, entry.structureTimestamp - (System.currentTimeMillis() - entry.spawnTime));
      String timeStr = " " + formatDuration(remainingMs);
      fun.shpak.util.render.FontFace font = Fonts.fontBold;
      float fontHeight = font.getLineHeight(6.5F);
      float boxHeight = fontHeight + 2.5F;
      float iconSize = Math.round(fontHeight * 2.0F) / 2.0F;
      float textGap = 2.0F;
      float nameWidth = font.getStringWidth(entry.structureName, 6.5F);
      float timeWidth = font.getStringWidth(timeStr, 6.5F);
      float boxWidth = 2.0F + iconSize + textGap + nameWidth + timeWidth + 2.0F;
      float boxX = Math.round((screenX - boxWidth / 2.0F) * 2.0F) / 2.0F;
      float boxY = Math.round((screenY - boxHeight / 2.0F) * 2.0F) / 2.0F;
      float centerY = boxY + boxHeight / 2.0F;
      float textY = font.getRightAlignedX("A0", centerY, 6.5F);
      float textX = boxX + 2.0F + iconSize + textGap;
      Render2D.drawQuad(boxX, boxY, boxWidth, boxHeight, NumberFormatUtil.adjustAlpha(-871099376, alpha));
      font.drawString(entry.structureName, textX, textY, 6.5F, NumberFormatUtil.rgbaFloat(255, 255, 255, alpha));
      font.drawString(timeStr, textX + nameWidth, textY, 6.5F, NumberFormatUtil.rgbaFloat(170, 170, 170, alpha));
      this.iconDrawList.add(new IconDraw(entry.icon, boxX + 2.0F + iconSize / 2.0F, centerY, iconSize, alpha));
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.structureEntryMap.clear();
      this.structureBlockMap.clear();
      this.iconDrawList.clear();
   }

   @Override
   public void onEnable() {
      this.structureEntryMap.clear();
      this.structureBlockMap.clear();
      super.onEnable();
   }

   public enum PlastType {
      DEFAULT("Обычный", Set.of(Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.DEAD_TUBE_CORAL_BLOCK), Set.of()),
      DRAGON(
         "Драконий",
         Set.of(
            Blocks.CHISELED_POLISHED_BLACKSTONE,
            Blocks.LODESTONE,
            Blocks.POLISHED_BASALT,
            Blocks.POLISHED_BLACKSTONE,
            Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.SMOOTH_STONE
         ),
         Set.of(Blocks.NETHERITE_BLOCK)
      ),
      PEARL("Жемчужный", Set.of(Blocks.DARK_PRISMARINE, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS), Set.of()),
      MYSTIC("Мистический", Set.of(Blocks.END_STONE_BRICKS, Blocks.PURPLE_STAINED_GLASS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR), Set.of()),
      GHOST("Призрачный", Set.of(Blocks.CHISELED_QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.SMOOTH_QUARTZ, Blocks.WHITE_STAINED_GLASS), Set.of()),
      NIGHTMARISH("Кошмарный", Set.of(Blocks.BLACKSTONE, Blocks.BONE_BLOCK, Blocks.POLISHED_BASALT), Set.of()),
      SPOOKY(
         "Зловещий",
         Set.of(Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.INFESTED_STONE_BRICKS, Blocks.LODESTONE),
         Set.of(Blocks.INFESTED_CHISELED_STONE_BRICKS)
      ),
      LETHAL("Смертельный", Set.of(Blocks.CHISELED_NETHER_BRICKS, Blocks.MAGMA_BLOCK, Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICKS), Set.of()),
      CRUEL(
         "Жестокий",
         Set.of(Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.GILDED_BLACKSTONE, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS),
         Set.of()
      ),
      ICY("Ледяной", Set.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK), Set.of()),
      INSIDIOUS("Коварный", Set.of(Blocks.CHISELED_NETHER_BRICKS, Blocks.NETHER_BRICKS, Blocks.NETHER_WART_BLOCK, Blocks.RED_NETHER_BRICKS), Set.of()),
      CURSED(
         "Проклятый",
         Set.of(Blocks.BLACKSTONE, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RESPAWN_ANCHOR),
         Set.of()
      ),
      EXCRUCIATING("Мучительный", Set.of(Blocks.BLACKSTONE, Blocks.COAL_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS), Set.of()),
      ROYAL(
         "Царский", Set.of(Blocks.DIORITE, Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_DIORITE), Set.of(Blocks.GILDED_BLACKSTONE)
      ),
      SINGULAR("Сингулярный", Set.of(Blocks.BLACK_CONCRETE, Blocks.COAL_BLOCK), Set.of()),
      UNVOIDABLE("Неизбежный", Set.of(Blocks.ANDESITE, Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.POLISHED_BASALT), Set.of());

      public final String name2;
      public final Set<Block> targetBlocks;
      public final Set<Block> optionalBlocks;

      private PlastType(String text, Set<Block> inputTargetBlocks, Set<Block> inputOptionalBlocks) {
         this.name2 = text + " пласт";
         this.targetBlocks = inputTargetBlocks;
         this.optionalBlocks = inputOptionalBlocks;
      }
   }

   public static final class StructureEntry {
      public final BlockPos centerBlockPos;
      public final Vec3d centerPos;
      public final String structureName;
      public final ItemStack icon;
      public final long spawnTime;
      public final long structureTimestamp;
      public final Box structureBox;

      public StructureEntry(BlockPos blockPos, String inputStructureName, ItemStack inputIcon, long inputStructureTimestamp, Box inputStructureBox) {
         this.centerBlockPos = blockPos.toImmutable();
         this.centerPos = inputStructureBox == null ? Vec3d.ofCenter(blockPos) : inputStructureBox.getCenter();
         this.structureName = inputStructureName;
         this.icon = inputIcon;
         this.spawnTime = System.currentTimeMillis();
         this.structureTimestamp = inputStructureTimestamp;
         this.structureBox = inputStructureBox;
      }
   }

   public enum TrapType {
      DEFAULT("Обычная", 15000L, Set.of(Blocks.ANDESITE, Blocks.ANDESITE_STAIRS, Blocks.COBBLESTONE, Blocks.DEAD_TUBE_CORAL_BLOCK)),
      DRAGON(
         "Драконья",
         30000L,
         Set.of(
            Blocks.CHISELED_POLISHED_BLACKSTONE,
            Blocks.LODESTONE,
            Blocks.NETHERITE_BLOCK,
            Blocks.POLISHED_BASALT,
            Blocks.POLISHED_BLACKSTONE,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
            Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.RESPAWN_ANCHOR,
            Blocks.SMOOTH_STONE_SLAB
         )
      ),
      PEARL(
         "Жемчужная",
         15000L,
         Set.of(
            Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.SEA_LANTERN
         )
      ),
      MYSTIC(
         "Мистическая",
         15000L,
         Set.of(
            Blocks.END_STONE,
            Blocks.END_STONE_BRICK_WALL,
            Blocks.END_STONE_BRICKS,
            Blocks.PURPLE_STAINED_GLASS,
            Blocks.PURPUR_BLOCK,
            Blocks.PURPUR_PILLAR,
            Blocks.PURPUR_STAIRS
         )
      ),
      GHOST(
         "Призрачная",
         15000L,
         Set.of(
            Blocks.CHISELED_QUARTZ_BLOCK,
            Blocks.DIORITE,
            Blocks.QUARTZ_PILLAR,
            Blocks.QUARTZ_STAIRS,
            Blocks.SEA_LANTERN,
            Blocks.SMOOTH_QUARTZ_SLAB,
            Blocks.WHITE_STAINED_GLASS
         )
      ),
      NIGHTMARISH(
         "Кошмарная", 15000L, Set.of(Blocks.BLACKSTONE, Blocks.BLACKSTONE_SLAB, Blocks.BONE_BLOCK, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.POLISHED_BASALT)
      ),
      SPOOKY(
         "Зловещая",
         15000L,
         Set.of(
            Blocks.INFESTED_CHISELED_STONE_BRICKS,
            Blocks.INFESTED_CRACKED_STONE_BRICKS,
            Blocks.INFESTED_MOSSY_STONE_BRICKS,
            Blocks.INFESTED_STONE_BRICKS,
            Blocks.LODESTONE,
            Blocks.STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_WALL
         )
      ),
      LETHAL(
         "Смертельная",
         15000L,
         Set.of(
            Blocks.CHISELED_NETHER_BRICKS,
            Blocks.MAGMA_BLOCK,
            Blocks.NETHER_BRICKS,
            Blocks.RED_NETHER_BRICK_STAIRS,
            Blocks.RED_NETHER_BRICK_WALL,
            Blocks.RED_NETHER_BRICKS
         )
      ),
      CRUEL(
         "Жестокая",
         15000L,
         Set.of(
            Blocks.BLACKSTONE,
            Blocks.BLACKSTONE_SLAB,
            Blocks.CRYING_OBSIDIAN,
            Blocks.GILDED_BLACKSTONE,
            Blocks.NETHERITE_BLOCK,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
            Blocks.POLISHED_BLACKSTONE_BRICKS
         )
      ),
      ICY("Ледяная", 15000L, Set.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.WHITE_CONCRETE)),
      INSIDIOUS(
         "Коварная",
         15000L,
         Set.of(
            Blocks.CHISELED_NETHER_BRICKS,
            Blocks.NETHER_BRICK_SLAB,
            Blocks.NETHER_BRICK_STAIRS,
            Blocks.NETHER_BRICKS,
            Blocks.NETHER_WART_BLOCK,
            Blocks.RED_NETHER_BRICK_STAIRS,
            Blocks.RED_NETHER_BRICKS
         )
      ),
      CURSED(
         "Проклятая",
         15000L,
         Set.of(
            Blocks.BLACKSTONE,
            Blocks.BLACKSTONE_SLAB,
            Blocks.BLACKSTONE_STAIRS,
            Blocks.CHISELED_POLISHED_BLACKSTONE,
            Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.CRYING_OBSIDIAN,
            Blocks.NETHERITE_BLOCK,
            Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.RESPAWN_ANCHOR
         )
      ),
      EXCRUCIATING(
         "Мучительная",
         15000L,
         Set.of(
            Blocks.BLACK_CONCRETE,
            Blocks.BLACKSTONE,
            Blocks.BLACKSTONE_STAIRS,
            Blocks.COAL_BLOCK,
            Blocks.NETHERITE_BLOCK,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
            Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.POLISHED_BLACKSTONE_WALL
         )
      ),
      ROYAL(
         "Царская",
         15000L,
         Set.of(
            Blocks.DIORITE,
            Blocks.DIORITE_STAIRS,
            Blocks.DIORITE_WALL,
            Blocks.GILDED_BLACKSTONE,
            Blocks.LIGHT_GRAY_STAINED_GLASS,
            Blocks.NETHERITE_BLOCK,
            Blocks.POLISHED_DIORITE,
            Blocks.POLISHED_DIORITE_SLAB
         )
      ),
      SINGULAR("Сингулярная", 15000L, Set.of(Blocks.BLACK_CONCRETE, Blocks.BLACKSTONE_SLAB, Blocks.COAL_BLOCK)),
      UNVOIDABLE("Неизбежная", 15000L, Set.of(Blocks.ANDESITE, Blocks.ANDESITE_STAIRS, Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.POLISHED_BASALT));

      public final String name;
      public final long durationMillis;
      public final Set<Block> blockSet;

      private TrapType(String text, long inputTimer, Set<Block> inputBlockSet) {
         this.name = text + " трапка";
         this.durationMillis = inputTimer;
         this.blockSet = inputBlockSet;
      }
   }

    public record IconDraw(ItemStack stack, float x, float y, float size, float alpha) {
   }

    public record StructureRenderInfo(BlockPos key, String title, ItemStack icon, long remainingMs, long lifeMs) {
   }
}
