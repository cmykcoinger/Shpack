package fun.shpak.module.render;

import fun.shpak.event.EventHandler;
import fun.shpak.event.EventItemUse;
import fun.shpak.event.EventPacket;
import fun.shpak.event.EventRender2D;
import fun.shpak.event.EventWorldLoad;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.setting.SingleModeSetting;
import fun.shpak.setting.MultiToggleSetting;
import fun.shpak.setting.SliderSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.notification.PlayerStatusNotificationTracker;
import fun.shpak.util.render.ItemCooldownHud;
import fun.shpak.util.player.PlayerSpeedMeter;
import fun.shpak.util.render.CooldownOverlayRenderer;
import fun.shpak.util.render.DraggableHudElement;
import fun.shpak.util.render.HotbarOverlayRenderer;
import fun.shpak.util.render.StructureTimerOverlay;
import fun.shpak.util.render.NotificationOverlay;
import fun.shpak.util.render.PotionOverlayRenderer;
import fun.shpak.util.render.Render2D;
import fun.shpak.util.render.TargetHudOverlay;
import fun.shpak.util.system.FpsClockOverlay;
import fun.shpak.util.system.HudElementAnchor;
import fun.shpak.util.system.KeybindOverlayRenderer;
import fun.shpak.util.system.StaffListOverlay;
import fun.shpak.util.system.StopwatchTimer;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import org.joml.Vector2f;

public final class InterfaceModule extends Module {
   public static final InterfaceModule interfaceModule = new InterfaceModule();
   public final fun.shpak.setting.SingleModeSetting color = new fun.shpak.setting.SingleModeSetting("Стиль", "Обычный", "Обычный", "Матовый");
   public final BooleanSetting boolSetting = new BooleanSetting("Блюр", false);
   public final BooleanSetting armorHudSetting = new BooleanSetting("Стекло", false);
   public final fun.shpak.setting.MultiToggleSetting modeSetting = new fun.shpak.setting.MultiToggleSetting(
      "Элементы",
      new BooleanSetting("Ватермарка", true),
      new BooleanSetting("Броня", true),
      new BooleanSetting("Кейбинды", true),
      new BooleanSetting("Серверные бинды", true),
      new BooleanSetting("Эффекты", true),
      new BooleanSetting("Кулдауны", true),
      new BooleanSetting("Стафф", true),
      new BooleanSetting("Информация", true),
      new BooleanSetting("Таргет HUD", true),
      new BooleanSetting("Уведомления", true),
      new BooleanSetting("Структуры", true)
   );
   public final BooleanSetting targetHudSetting = new BooleanSetting("Оповещения об эффектах", true).visible(() -> this.modeSetting.get("Уведомления"));
   public final BooleanSetting keybindListSetting = new BooleanSetting("Оповещения о броне", true).visible(() -> this.modeSetting.get("Уведомления"));
   public final BooleanSetting potionListSetting = new BooleanSetting("Уведомления о свапах", true).visible(() -> this.modeSetting.get("Уведомления"));
   public final SliderSetting hudScaleSlider = new SliderSetting("Громкость оповещений", 0.5F, 0.1F, 1.0F, 0.1F)
      .visible(() -> this.modeSetting.get("Уведомления") && this.keybindListSetting.get());
   public final HudElementAnchor watermarkAnchor = new HudElementAnchor(this, "Watermark", new Vector2f(10.0F, 10.0F));
   public final HudElementAnchor armorAnchor = new HudElementAnchor(this, "Armor HUD", new Vector2f(0.0F, 0.0F));
   public final HudElementAnchor keybindAnchor = new HudElementAnchor(this, "Keybinds", new Vector2f(10.0F, 50.0F));
   public final HudElementAnchor targetHudAnchor = new HudElementAnchor(this, "Server Binds", new Vector2f(10.0F, 120.0F));
   public final HudElementAnchor staffListAnchor = new HudElementAnchor(this, "Effects", new Vector2f(110.0F, 50.0F));
   public final HudElementAnchor fpsAnchor = new HudElementAnchor(this, "Cooldowns", new Vector2f(210.0F, 50.0F));
   public final HudElementAnchor notificationAnchor = new HudElementAnchor(this, "Staffs", new Vector2f(310.0F, 50.0F));
   public final HudElementAnchor speedAnchor = new HudElementAnchor(this, "Information", new Vector2f(10.0F, 220.0F));
   public final HudElementAnchor coordsAnchor = new HudElementAnchor(this, "Target HUD", new Vector2f(180.0F, 220.0F));
   public final HudElementAnchor potionAnchor = new HudElementAnchor(this, "Notifications", new Vector2f(0.0F, 120.0F));
   public final HudElementAnchor inventoryAnchor = new HudElementAnchor(this, "Structures", new Vector2f(310.0F, 120.0F));
   public final FpsClockOverlay fpsClockOverlay = new FpsClockOverlay();
   public final HotbarOverlayRenderer hotbarOverlayRenderer = new HotbarOverlayRenderer();
   public final KeybindOverlayRenderer keybindOverlayRenderer = new KeybindOverlayRenderer();
   public final fun.shpak.util.render.ItemCooldownHud cooldownItemData = new fun.shpak.util.render.ItemCooldownHud();
   public final PotionOverlayRenderer potionOverlayRenderer = new PotionOverlayRenderer();
   public final CooldownOverlayRenderer cooldownOverlay = new CooldownOverlayRenderer();
   public final StaffListOverlay staffListOverlay = new StaffListOverlay();
   public final PlayerSpeedMeter targetUtilri = new PlayerSpeedMeter();
   public final TargetHudOverlay targetHudOverlay = new TargetHudOverlay();
   public final NotificationOverlay notificationOverlay = new NotificationOverlay(true);
   public final fun.shpak.util.render.StructureTimerOverlay keybindListOverlay = new fun.shpak.util.render.StructureTimerOverlay();
   public final fun.shpak.notification.PlayerStatusNotificationTracker boundingBoxMath = new fun.shpak.notification.PlayerStatusNotificationTracker();
   public final HudElementAnchor[] hudElementAnchors = new HudElementAnchor[]{
      this.watermarkAnchor,
      this.armorAnchor,
      this.keybindAnchor,
      this.targetHudAnchor,
      this.staffListAnchor,
      this.fpsAnchor,
      this.notificationAnchor,
      this.speedAnchor,
      this.coordsAnchor,
      this.potionAnchor,
      this.inventoryAnchor
   };
   public final DraggableHudElement draggableHudElement = new DraggableHudElement(this.hudElementAnchors);
   public ClientWorld clientWorld;
   public ClientPlayerEntity clientPlayerEntity;
   public Class<?> classType;
   public boolean overlayScreenAllowed;

   public InterfaceModule() {
      super("Interface", "Минималистичный HUD с биндами, эффектами, кулдаунами и стаффом", Category.RENDER);
      this.addSettings(this.modeSetting, this.targetHudSetting, this.keybindListSetting, this.potionListSetting, this.hudScaleSlider);
      this.watermarkAnchor.setVisibleSupplier(() -> this.modeSetting.get("Ватермарка"));
      this.armorAnchor.setVisibleSupplier(() -> this.modeSetting.get("Броня"));
      this.armorAnchor.autoScaleEnabled = true;
      this.keybindAnchor.setVisibleSupplier(() -> this.modeSetting.get("Кейбинды"));
      this.targetHudAnchor.setVisibleSupplier(() -> this.modeSetting.get("Серверные бинды"));
      this.staffListAnchor.setVisibleSupplier(() -> this.modeSetting.get("Эффекты"));
      this.fpsAnchor.setVisibleSupplier(() -> this.modeSetting.get("Кулдауны"));
      this.notificationAnchor.setVisibleSupplier(() -> this.modeSetting.get("Стафф"));
      this.speedAnchor.setVisibleSupplier(() -> this.modeSetting.get("Информация"));
      this.coordsAnchor.setVisibleSupplier(() -> this.modeSetting.get("Таргет HUD"));
      this.potionAnchor.setVisibleSupplier(() -> this.modeSetting.get("Уведомления"));
      this.potionAnchor.autoAnchor = true;
      this.inventoryAnchor.setVisibleSupplier(() -> this.modeSetting.get("Структуры"));
   }

   static {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> Render2D.cleanupRenderState());
   }

   public CooldownOverlayRenderer getCooldownOverlay() {
      return this.cooldownOverlay;
   }

   public void resetOverlays() {
      this.boundingBoxMath.reset();
      this.fpsClockOverlay.reset();
      this.watermarkAnchor.elementVisible = false;
      this.watermarkAnchor.elementSize.set(0.0F, 0.0F);
      this.hotbarOverlayRenderer.reset();
      this.armorAnchor.elementVisible = false;
      this.armorAnchor.elementSize.set(0.0F, 0.0F);
      this.targetHudOverlay.setTargetEntity();
      this.coordsAnchor.elementVisible = false;
      this.coordsAnchor.elementSize.set(0.0F, 0.0F);
      this.staffListOverlay.reset();
      this.targetUtilri.reset();
      this.notificationAnchor.elementVisible = false;
      this.notificationAnchor.elementSize.set(0.0F, 0.0F);
      this.speedAnchor.elementVisible = false;
      this.speedAnchor.elementSize.set(0.0F, 0.0F);
      this.notificationOverlay.reset();
      this.potionAnchor.elementVisible = false;
      this.potionAnchor.elementSize.set(0.0F, 0.0F);
      this.keybindOverlayRenderer.reset();
      this.cooldownItemData.reset();
      this.potionOverlayRenderer.reset();
      this.cooldownOverlay.reset();
      this.keybindAnchor.elementVisible = false;
      this.keybindAnchor.elementSize.set(0.0F, 0.0F);
      this.targetHudAnchor.elementVisible = false;
      this.targetHudAnchor.elementSize.set(0.0F, 0.0F);
      this.staffListAnchor.elementVisible = false;
      this.staffListAnchor.elementSize.set(0.0F, 0.0F);
      this.fpsAnchor.elementVisible = false;
      this.fpsAnchor.elementSize.set(0.0F, 0.0F);
      this.keybindListOverlay.reset();
      this.inventoryAnchor.elementVisible = false;
      this.inventoryAnchor.elementSize.set(0.0F, 0.0F);
   }

   public boolean checkPlayerWorld() {
      if (this.clientWorld != IMinecraft.mc.world || this.clientPlayerEntity != IMinecraft.mc.player) {
         this.resetOverlays();
         this.draggableHudElement.reset();
         this.clientWorld = IMinecraft.mc.world;
         this.clientPlayerEntity = IMinecraft.mc.player;
      }

      return IMinecraft.mc.player != null && IMinecraft.mc.world != null;
   }

   @EventHandler
   public void onRender2D(EventRender2D event) {
      if (this.isEnabled() && this.checkPlayerWorld() && !this.isHudVisible()) {
         for (HudElementAnchor hudElementAnchor : this.hudElementAnchors) {
            hudElementAnchor.syncFromElement();
         }

         StopwatchTimer.reset();

         try {
            Render2D.beginFrame(event.getDrawContext());
            this.draggableHudElement.finishDragAnimation();
            this.onRenderOverlay(event);
            this.draggableHudElement.drawAnchorHandles();

            for (HudElementAnchor firstHudElementAnchor : this.hudElementAnchors) {
               firstHudElementAnchor.applyToElement();
            }
         } finally {
            try {
               Render2D.endRender();
            } finally {
               StopwatchTimer.resetStopwatch();
            }
         }
      }
   }

   public boolean isHudVisible() {
      if (IMinecraft.mc.currentScreen == null) {
         return false;
      }

      Class computedClassType = IMinecraft.mc.currentScreen.getClass();
      if (computedClassType == this.classType) {
         return this.overlayScreenAllowed;
      }

      this.classType = computedClassType;
      String simpleName = computedClassType.getSimpleName().toLowerCase(Locale.ROOT);
      String computedName = computedClassType.getName().toLowerCase(Locale.ROOT);
      this.overlayScreenAllowed = ((((!simpleName.contains("loading")
            && !simpleName.contains("progress")
            && !simpleName.contains("connecting")
            && !simpleName.contains("downloading")
            && !simpleName.contains("terrain")
            && !simpleName.contains("generating")
            && !simpleName.contains("saving")
            && !simpleName.contains("reload")
            && !simpleName.contains("resource")
            && !simpleName.contains("pack")
            && !computedName.contains("mojang")
         ? 0
         : 1)) & 1) != 0);
      return this.overlayScreenAllowed;
   }

   public void onRenderOverlay(EventRender2D event) {
      if (IMinecraft.mc.player != null && IMinecraft.mc.world != null && this.isEnabled()) {
         if (this.modeSetting.get("Ватермарка")) {
            this.renderAnchor(this.watermarkAnchor, () -> this.fpsClockOverlay.render(this.watermarkAnchor));
         } else {
            this.fpsClockOverlay.reset();
            this.watermarkAnchor.elementVisible = false;
            this.watermarkAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Броня")) {
            this.hotbarOverlayRenderer.renderHotbarOverlay(this.armorAnchor, event);
         } else {
            this.hotbarOverlayRenderer.reset();
            this.armorAnchor.elementVisible = false;
            this.armorAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Кейбинды")) {
            this.renderAnchor(this.keybindAnchor, () -> this.keybindOverlayRenderer.render(this.keybindAnchor));
         } else {
            this.keybindOverlayRenderer.reset();
            this.keybindAnchor.elementVisible = false;
            this.keybindAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Серверные бинды")) {
            this.renderAnchor(this.targetHudAnchor, () -> this.cooldownItemData.render(this.targetHudAnchor));
         } else {
            this.cooldownItemData.reset();
            this.targetHudAnchor.elementVisible = false;
            this.targetHudAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Эффекты")) {
            this.renderAnchor(this.staffListAnchor, () -> this.potionOverlayRenderer.render(this.staffListAnchor, event));
         } else {
            this.potionOverlayRenderer.reset();
            this.staffListAnchor.elementVisible = false;
            this.staffListAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Кулдауны")) {
            this.renderAnchor(this.fpsAnchor, () -> this.cooldownOverlay.render(this.fpsAnchor, event));
         } else {
            this.cooldownOverlay.clearEntries();
            this.fpsAnchor.elementVisible = false;
            this.fpsAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Стафф")) {
            float amount = this.keybindAnchor.elementSize.x / Math.max(0.01F, (float)this.keybindAnchor.scaleAnimation.getCurrentValue());
            this.renderAnchor(this.notificationAnchor, () -> this.staffListOverlay.render(this.notificationAnchor, Math.max(90.0F, amount)));
         } else {
            this.staffListOverlay.reset();
            this.notificationAnchor.elementVisible = false;
            this.notificationAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Информация")) {
            this.renderAnchor(this.speedAnchor, () -> this.targetUtilri.render(this.speedAnchor));
         } else {
            this.targetUtilri.reset();
            this.speedAnchor.elementVisible = false;
            this.speedAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Таргет HUD")) {
            this.renderAnchor(this.coordsAnchor, () -> this.targetHudOverlay.render(this.coordsAnchor, event));
         } else {
            this.targetHudOverlay.setTargetEntity();
            this.coordsAnchor.elementVisible = false;
            this.coordsAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Уведомления")) {
            this.renderAnchor(this.potionAnchor, () -> this.notificationOverlay.render(this.potionAnchor, event));
         } else {
            this.potionAnchor.elementVisible = false;
            this.potionAnchor.elementSize.set(0.0F, 0.0F);
         }

         if (this.modeSetting.get("Структуры")) {
            this.renderAnchor(this.inventoryAnchor, () -> this.keybindListOverlay.render(this.inventoryAnchor, event));
         } else {
            this.keybindListOverlay.reset();
            this.inventoryAnchor.elementVisible = false;
            this.inventoryAnchor.elementSize.set(0.0F, 0.0F);
         }
      }
   }

   @EventHandler
   public void onItemUse(EventItemUse event) {
      if (this.isEnabled() && !event.getStack().isEmpty()) {
         this.cooldownOverlay.renderCooldownStack(event.getStack());
      }
   }

   @EventHandler
   public void onPacket(EventPacket event) {
      if (this.isEnabled() && event.getDirection() == EventPacket.Direction.SEND && IMinecraft.mc.player != null) {
         if (event.getPacket() instanceof PlayerInteractItemC2SPacket playerInteractItemC2SPacket) {
            this.cooldownOverlay.renderCooldownStack(IMinecraft.mc.player.getStackInHand(playerInteractItemC2SPacket.getHand()));
         } else if (event.getPacket() instanceof PlayerInteractBlockC2SPacket playerInteractBlockC2SPacket) {
            this.cooldownOverlay.renderCooldownStack(IMinecraft.mc.player.getStackInHand(playerInteractBlockC2SPacket.getHand()));
         }
      }
   }

   public void renderAnchor(HudElementAnchor hudElementAnchor, Runnable runnable) {
      float renderScale = hudElementAnchor.getAnimatedScale();
      float posZ = hudElementAnchor.autoAnchor ? (float)Math.ceil(IMinecraft.mc.getWindow().getFramebufferWidth() / 2.0) / 2.0F : hudElementAnchor.targetPos.x;
      Render2D.setRenderScale(posZ, hudElementAnchor.targetPos.y, renderScale);

      try {
         runnable.run();
      } finally {
         Render2D.resetRenderScale();
      }

      hudElementAnchor.elementSize.mul(renderScale);
      if (hudElementAnchor.autoAnchor) {
         hudElementAnchor.targetPos.x = posZ - hudElementAnchor.elementSize.x / 2.0F;
         hudElementAnchor.renderPos.x = hudElementAnchor.targetPos.x;
      }
   }

   @EventHandler
   public void onWorldLoad(EventWorldLoad event) {
      if (this.isEnabled() && this.checkPlayerWorld()) {
         if (this.modeSetting.get("Стафф")) {
            this.staffListOverlay.collectOnlineStaff();
         }

         if (this.modeSetting.get("Уведомления")) {
            this.notificationOverlay.updateModuleNotifications();
            this.boundingBoxMath.updateNotifications(this.keybindListSetting.get(), this.targetHudSetting.get(), this.hudScaleSlider.getValue());
         } else {
            this.notificationOverlay.reset();
            this.boundingBoxMath.reset();
         }
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.resetOverlays();
      this.draggableHudElement.reset();
   }

   @Override
   public void onEnable() {
      this.resetOverlays();
      this.clientWorld = IMinecraft.mc.world;
      this.clientPlayerEntity = IMinecraft.mc.player;
      super.onEnable();
   }

   public DraggableHudElement getHudOverlay() {
      return this.draggableHudElement;
   }

   public static boolean isArmorHudEnabled() {
      InterfaceModule computedInterfaceModule = interfaceModule;
      return computedInterfaceModule != null && computedInterfaceModule.isEnabled() && computedInterfaceModule.modeSetting.get("Уведомления");
   }
}
