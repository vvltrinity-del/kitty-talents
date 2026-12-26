package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Unified Kitty Talents 6.0 Live Settings Screen (Pause -> Mods -> Kitty Talents -> Config OR `/ktcinematics`).
 * Every HUD and Cinematics toggle updates live with ZERO game restart required!
 */
public final class KittyTalentsSettingsScreen extends Screen {
    private static final int PANEL_W = 324;
    private static final int PANEL_H = 248;

    private final Screen parent;

    private Button btnHud;
    private Button btnTouch;
    private Button btnTwine;
    private Button btnMaster;
    private Button btnCutscenes;
    private Button btnImpact;
    private Button btnAnimations;
    private Button btnTriggerMode;
    private Button btnIntensity;
    private Button btnCooldown;
    private Button btnCamera;
    private Button btnLetterbox;
    private Button btnSounds;

    public KittyTalentsSettingsScreen(Screen parent) {
        super(Component.literal("Kitty Talents 6.0 — Live Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        int fullW = PANEL_W - 24;
        int halfW = (fullW - 8) / 2;
        int x1 = left + 12;
        int x2 = x1 + halfW + 8;

        // Row 1: Companion HUD + Master Cinematics
        btnHud = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.SHOW_COMPANION_HUD.set(!KittyTalentsClientConfig.SHOW_COMPANION_HUD.get());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x1, top + 28, halfW / 2 + 16, 20).build());

        btnTouch = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.PAW_BUTTON.set(KittyTalentsClientConfig.PAW_BUTTON.get().next());
            if (!KittyTalentsClientConfig.isPawButtonOn()) com.kittytalents.client.gui.PawPanel.close(); // nothing would close it any more
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x1 + halfW / 2 + 20, top + 28, halfW / 2 - 20, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Paw button in the inventory: tap buttons for everything that needs a key. Auto: only on phones (Android launchers)"))).build());

        btnMaster = addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean next = !KittyTalentsClientConfig.CINEMATICS_MASTER.get();
            KittyTalentsClientConfig.enableAllCinematicsLive(next);
            refreshLabels();
        }).bounds(x2, top + 28, halfW, 20).build());

        // Row 2: Cutscenes + Attack Impact Frames
        btnCutscenes = addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean next = !KittyTalentsClientConfig.CINEMATICS_CUTSCENES.get();
            KittyTalentsClientConfig.CINEMATICS_CUTSCENES.set(next);
            if (next) KittyTalentsClientConfig.CINEMATICS_MASTER.set(true);
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x1, top + 54, halfW, 20).build());

        btnImpact = addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean next = !KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.get();
            KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.set(next);
            if (next) KittyTalentsClientConfig.CINEMATICS_MASTER.set(true);
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x2, top + 54, halfW, 20).build());

        // Row 3: Dynamic Cat Animations + Impact Trigger Mode
        btnAnimations = addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean next = !KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.get();
            KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.set(next);
            if (next) KittyTalentsClientConfig.CINEMATICS_MASTER.set(true);
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x1, top + 80, halfW, 20).build());

        btnTriggerMode = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.set(
                    KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get().next());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x2, top + 80, halfW, 20).build());

        // Row 4: Impact Intensity + Impact Spacing Cooldown
        btnIntensity = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.IMPACT_INTENSITY.set(
                    KittyTalentsClientConfig.IMPACT_INTENSITY.get().next());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x1, top + 106, halfW, 20).build());

        btnCooldown = addRenderableWidget(Button.builder(Component.empty(), b -> {
            int cur = KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get();
            int next = cur < 18 ? 26 : (cur < 36 ? 45 : 10);
            KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.set(next);
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(x2, top + 106, halfW, 20).build());

        // Row 5: Camera Punch + Letterbox Bars + Sound Cues
        int optW = (fullW - 12) / 4;
        int ox1 = x1;
        int ox2 = ox1 + optW + 4;
        int ox3 = ox2 + optW + 4;

        btnCamera = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.CINEMATICS_CAMERA_EFFECTS.set(
                    !KittyTalentsClientConfig.CINEMATICS_CAMERA_EFFECTS.get());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(ox1, top + 132, optW, 20).build());

        btnLetterbox = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.set(
                    !KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.get());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(ox2, top + 132, optW, 20).build());

        btnSounds = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.set(
                    !KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.get());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(ox3, top + 132, optW, 20).build());

        btnTwine = addRenderableWidget(Button.builder(Component.empty(), b -> {
            KittyTalentsClientConfig.TWINE_ANIMATION.set(!KittyTalentsClientConfig.TWINE_ANIMATION.get());
            KittyTalentsClientConfig.save();
            refreshLabels();
        }).bounds(ox3 + optW + 4, top + 132, optW, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Twine animation: turn into light and stream into your cat, and burst out of it again"))).build());

        // Row 6 & 7: Instant Live Previews (active when in a world!)
        boolean inWorld = Minecraft.getInstance().level != null && Minecraft.getInstance().player != null;

        Button previewImpact = addRenderableWidget(Button.builder(
                Component.literal("Impact Preview").withStyle(ChatFormatting.GOLD), b -> {
                    Minecraft.getInstance().setScreen(null);
                    ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_CLAW, 0xFFEF4444, 16.0F, true, true);
                }).bounds(x1, top + 162, halfW, 20).build());
        previewImpact.active = inWorld;

        Button previewUltimate = addRenderableWidget(Button.builder(
                Component.literal("Ultimate Cutscene").withStyle(ChatFormatting.LIGHT_PURPLE), b -> {
                    int catId = findNearestCatId();
                    Minecraft.getInstance().setScreen(null);
                    CutsceneDirector.play(CinematicEventType.ULTIMATE_CAST, catId, 0xFFF97316,
                            "SOUL FLAME BARRAGE", "Fire Ultimate · Live Preview", 1.5F, true);
                    if (catId >= 0) {
                        CatAnimationRenderer.triggerPulse(catId, CinematicEventType.ANIM_ASCEND_LEVITATE, 1.4F, true);
                    }
                }).bounds(x2, top + 162, halfW, 20).build());
        previewUltimate.active = inWorld;

        Button previewReload = addRenderableWidget(Button.builder(
                Component.literal("Cat Reload Preview").withStyle(ChatFormatting.AQUA), b -> {
                    int catId = findNearestCatId();
                    Minecraft.getInstance().setScreen(null);
                    if (catId >= 0) {
                        CatAnimationRenderer.triggerPulse(catId, CinematicEventType.ANIM_GUN_RELOAD, 1.0F, true);
                    }
                }).bounds(x1, top + 188, halfW, 20).build());
        previewReload.active = inWorld;

        Button openEmotes = addRenderableWidget(Button.builder(
                Component.literal("Cat Emotes...").withStyle(ChatFormatting.YELLOW), b -> {
                    Minecraft.getInstance().setScreen(new CatEmoteScreen(this));
                }).bounds(x2, top + 188, halfW, 20).build());
        openEmotes.active = inWorld;

        // Bottom Done button
        addRenderableWidget(Button.builder(Component.literal("Done (Applies Live — No Restart)"), b -> onClose())
                .bounds(x1, top + 218, fullW, 20).build());

        refreshLabels();
    }

    private void refreshLabels() {
        boolean hud = KittyTalentsClientConfig.SHOW_COMPANION_HUD.get();
        boolean master = KittyTalentsClientConfig.CINEMATICS_MASTER.get();
        boolean cutscenes = KittyTalentsClientConfig.CINEMATICS_CUTSCENES.get();
        boolean impact = KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.get();
        boolean anims = KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.get();
        boolean cam = KittyTalentsClientConfig.CINEMATICS_CAMERA_EFFECTS.get();
        boolean bars = KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.get();
        boolean sounds = KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.get();

        btnHud.setMessage(Component.literal("Cat HUD: ").append(onOff(hud)));
        btnTouch.setMessage(Component.literal("Paw: ").append(switch (KittyTalentsClientConfig.PAW_BUTTON.get()) {
            case AUTO -> Component.literal("Auto").withStyle(ChatFormatting.AQUA);
            case ON -> onOff(true);
            case OFF -> onOff(false);
        }));
        btnTwine.setMessage(Component.literal("Twine: ").append(onOff(KittyTalentsClientConfig.TWINE_ANIMATION.get())));
        btnMaster.setMessage(Component.literal("Cinematics: ").append(onOff(master)));
        btnCutscenes.setMessage(Component.literal("Cutscenes: ").append(onOff(cutscenes)));
        btnImpact.setMessage(Component.literal("Impact Frames: ").append(onOff(impact)));
        btnAnimations.setMessage(Component.literal("Cat Animations: ").append(onOff(anims)));
        btnTriggerMode.setMessage(Component.literal("Hits: ")
                .append(Component.literal(KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get().label())
                        .withStyle(ChatFormatting.AQUA)));
        btnIntensity.setMessage(Component.literal("Intensity: ")
                .append(Component.literal(KittyTalentsClientConfig.IMPACT_INTENSITY.get().label())
                        .withStyle(ChatFormatting.GOLD)));
        int cd = KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get();
        String cdLabel = cd <= 12 ? "Fast (" + cd + "t)" : (cd <= 32 ? "Punchy (" + cd + "t)" : "Calm (" + cd + "t)");
        btnCooldown.setMessage(Component.literal("Spacing: ")
                .append(Component.literal(cdLabel).withStyle(ChatFormatting.AQUA)));
        btnCamera.setMessage(Component.literal("Cam: ").append(onOff(cam)));
        btnLetterbox.setMessage(Component.literal("Bars: ").append(onOff(bars)));
        btnSounds.setMessage(Component.literal("SFX: ").append(onOff(sounds)));
    }

    private static Component onOff(boolean value) {
        return Component.literal(value ? "ON" : "OFF")
                .withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD);
    }

    private static int findNearestCatId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return -1;
        List<TalentedCat> cats = mc.level.getEntitiesOfClass(
                TalentedCat.class, mc.player.getBoundingBox().inflate(24.0D));
        return cats.isEmpty() ? -1 : cats.get(0).getId();
    }

    /** Drawn first in {@link #render}: 1.21's Screen.render would paint (and blur) it over our panel. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE10121B);
        g.fill(left, top, left + PANEL_W, top + 2, 0xFFFF8000);
        g.fill(left, top + PANEL_H - 2, left + PANEL_W, top + PANEL_H, 0xFFFF8000);
        g.fill(left, top, left + 2, top + PANEL_H, 0xFFFF8000);
        g.fill(left + PANEL_W - 2, top, left + PANEL_W, top + PANEL_H, 0xFFFF8000);

        g.drawCenteredString(this.font,
                Component.literal("Kitty Talents 6.0 — Live Settings").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                this.width / 2, top + 9, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        KittyTalentsClientConfig.save();
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
