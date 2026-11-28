package fun.shpak.util.player;

import fun.shpak.module.api.Module;
import fun.shpak.module.combat.AimBotModule;
import fun.shpak.module.combat.AttackAuraModule;
import fun.shpak.module.combat.AutoSwapModule;
import fun.shpak.module.combat.AutoTotemModule;
import fun.shpak.module.combat.BackTrackModule;
import fun.shpak.module.combat.MaceHelperModule;
import fun.shpak.module.combat.TriggerBotModule;
import fun.shpak.module.misc.AucHelperModule;
import fun.shpak.module.misc.AutoAcceptModule;
import fun.shpak.module.misc.AutoMessageModule;
import fun.shpak.module.misc.AutoSellModule;
import fun.shpak.module.misc.ClickFriendModule;
import fun.shpak.module.misc.ClickPearlModule;
import fun.shpak.module.misc.ClientSoundsModule;
import fun.shpak.module.misc.ElytraSwapModule;
import fun.shpak.module.misc.NameProtectModule;
import fun.shpak.module.misc.ScoreboardHPModule;
import fun.shpak.module.misc.ServerHelperModule;
import fun.shpak.module.movement.AirStuckModule;
import fun.shpak.module.movement.FreeCamModule;
import fun.shpak.module.movement.InventoryWalkModule;
import fun.shpak.module.movement.NoPushModule;
import fun.shpak.module.movement.SprintModule;
import fun.shpak.module.player.AutoArmorModule;
import fun.shpak.module.player.AutoAuthModule;
import fun.shpak.module.player.AutoExpModule;
import fun.shpak.module.player.AutoToolModule;
import fun.shpak.module.player.ChestStealerModule;
import fun.shpak.module.player.FastExpModule;
import fun.shpak.module.player.ItemScrollerModule;
import fun.shpak.module.player.LockSlotModule;
import fun.shpak.module.player.NoJumpDelayModule;
import fun.shpak.module.player.SendCordModule;
import fun.shpak.module.player.SoundReducerModule;
import fun.shpak.module.player.StructuresModule;
import fun.shpak.module.player.UseTrackerModule;
import fun.shpak.module.render.AspectRatioModule;
import fun.shpak.module.render.BlockOverlayModule;
import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.module.render.CustomFOGModule;
import fun.shpak.module.render.CustomWorldModule;
import fun.shpak.module.render.EntityESPModule;
import fun.shpak.module.render.FreeLookModule;
import fun.shpak.module.render.FullBrightModule;
import fun.shpak.module.render.HandUtilModule;
import fun.shpak.module.render.InterfaceModule;
import fun.shpak.module.render.NoVignetteModule;
import fun.shpak.module.render.ParticlesModule;
import fun.shpak.module.render.PredictionsModule;
import fun.shpak.module.render.RemovalsModule;
import fun.shpak.module.render.SeeInvisiblesModule;
import fun.shpak.module.render.SkyModule;
import fun.shpak.module.render.TargetESPModule;
import fun.shpak.module.render.TrailsModule;
import java.util.List;

public final class ModuleCategoryRegistry {
   public static final List<Module> MODULES = List.of(
      fun.shpak.module.misc.ClickFriendModule.INSTANCE,
      fun.shpak.module.render.FullBrightModule.INSTANCE,
      fun.shpak.module.player.StructuresModule.INSTANCE,
      fun.shpak.module.render.NoVignetteModule.INSTANCE,
      fun.shpak.module.misc.ClientSoundsModule.INSTANCE,
      fun.shpak.module.misc.AucHelperModule.INSTANCE,
      fun.shpak.module.misc.ItemDumperModule.INSTANCE,
      fun.shpak.module.player.NoJumpDelayModule.INSTANCE,
      fun.shpak.module.player.AutoAuthModule.INSTANCE,
      fun.shpak.module.movement.AirStuckModule.INSTANCE,
      fun.shpak.module.render.AspectRatioModule.INSTANCE,
      fun.shpak.module.misc.AutoAcceptModule.INSTANCE,
      fun.shpak.module.misc.ServerHelperModule.INSTANCE,
      fun.shpak.module.render.CustomFOGModule.INSTANCE,
      fun.shpak.module.render.JumpCircleModule.INSTANCE,
      fun.shpak.module.misc.ClickPearlModule.INSTANCE,
      fun.shpak.module.combat.AutoSwapModule.INSTANCE,
      fun.shpak.module.render.PredictionsModule.INSTANCE,
      fun.shpak.module.misc.AutoMessageModule.INSTANCE,
      fun.shpak.module.combat.AutoTotemModule.INSTANCE,
      fun.shpak.module.combat.BackTrackModule.INSTANCE,
      fun.shpak.module.render.CustomWorldModule.INSTANCE,
      fun.shpak.module.render.HandUtilModule.INSTANCE,
      fun.shpak.module.misc.ElytraSwapModule.INSTANCE,
      fun.shpak.module.player.ChestStealerModule.INSTANCE,
      fun.shpak.module.player.LockSlotModule.INSTANCE,
      fun.shpak.module.player.FastExpModule.INSTANCE,
      fun.shpak.module.player.ItemScrollerModule.INSTANCE,
      fun.shpak.module.player.AutoExpModule.INSTANCE,
      fun.shpak.module.render.TrajectoriesModule.trajectoriesModule,
      fun.shpak.module.render.FreeLookModule.INSTANCE,
      fun.shpak.module.render.TargetESPModule.INSTANCE,
      fun.shpak.module.misc.NameProtectModule.INSTANCE,
      fun.shpak.module.combat.AimBotModule.INSTANCE,
      fun.shpak.module.misc.AutoSellModule.INSTANCE,
      fun.shpak.module.render.SkyModule.INSTANCE,
      fun.shpak.module.misc.ScoreboardHPModule.INSTANCE,
      fun.shpak.module.render.ClickGuiModule.clickGuiModule,
      fun.shpak.module.player.SoundReducerModule.INSTANCE,
      fun.shpak.module.player.UseTrackerModule.INSTANCE,
      fun.shpak.module.player.SendCordModule.INSTANCE,
      fun.shpak.module.movement.NoSlowModule.INSTANCE,
      fun.shpak.module.combat.TriggerBotModule.INSTANCE,
      fun.shpak.module.render.SeeInvisiblesModule.INSTANCE,
      fun.shpak.module.combat.DebugKillauraModule.INSTANCE,
      fun.shpak.module.combat.MaceHelperModule.INSTANCE,
      fun.shpak.module.movement.InventoryWalkModule.INSTANCE,
      fun.shpak.module.movement.SprintModule.INSTANCE,
      fun.shpak.module.player.AutoToolModule.INSTANCE,
      fun.shpak.module.player.FakeLagsModule.INSTANCE,
      fun.shpak.module.render.InterfaceModule.interfaceModule,
      fun.shpak.module.render.ParticlesModule.INSTANCE,
      fun.shpak.module.movement.NoPushModule.INSTANCE,
      fun.shpak.module.movement.FreeCamModule.INSTANCE,
      fun.shpak.module.render.TrailsModule.INSTANCE,
      fun.shpak.module.render.EntityESPModule.INSTANCE,
      fun.shpak.module.player.AutoArmorModule.INSTANCE,
      fun.shpak.module.render.BlockOverlayModule.INSTANCE,
      fun.shpak.module.combat.AttackAuraModule.INSTANCE,
      fun.shpak.module.render.RemovalsModule.INSTANCE
   );
   public static final AirStuckModule airStuckModule = AirStuckModule.INSTANCE;
   public static final AttackAuraModule attackAuraModule = AttackAuraModule.INSTANCE;
   public static final TriggerBotModule triggerBotModule = TriggerBotModule.INSTANCE;
   public static final BlockOverlayModule blockOverlayModule = BlockOverlayModule.INSTANCE;
   public static final ClickGuiModule clickGuiModule = ClickGuiModule.clickGuiModule;
   public static final CustomFOGModule customFogModule = CustomFOGModule.INSTANCE;
   public static final EntityESPModule entityEspModule = EntityESPModule.INSTANCE;
   public static final FreeCamModule freeCamModule = FreeCamModule.INSTANCE;
   public static final InterfaceModule interfaceModule = InterfaceModule.interfaceModule;
   public static final InventoryWalkModule inventoryWalkModule = InventoryWalkModule.INSTANCE;
   public static final LockSlotModule lockSlotModule = LockSlotModule.INSTANCE;
   public static final NameProtectModule nameProtectModule = NameProtectModule.INSTANCE;
   public static final NoPushModule noPushModule = NoPushModule.INSTANCE;
   public static final NoVignetteModule noVignetteModule = NoVignetteModule.INSTANCE;
   public static final PredictionsModule predictionsModule = PredictionsModule.INSTANCE;
   public static final RemovalsModule removalsModule = RemovalsModule.INSTANCE;
   public static final SeeInvisiblesModule seeInvisiblesModule = SeeInvisiblesModule.INSTANCE;
   public static final SkyModule skyModule = SkyModule.INSTANCE;
   public static final SoundReducerModule soundReducerModule = SoundReducerModule.INSTANCE;
   public static final SprintModule sprintModule = SprintModule.INSTANCE;
   public static final HandUtilModule handUtilModule = HandUtilModule.INSTANCE;
   public static final CustomWorldModule customWorldModule = CustomWorldModule.INSTANCE;

   private ModuleCategoryRegistry() {
   }
}
