package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Live in-game settings screen for Kitty Talents 6.0+ Cinematics, Impact Frames, and Procedural Cat Animations.
 */
public final class KittyTalentsSettingsScreen extends Screen {
    private static final int PANEL_W = 280;
    private static final int PANEL_H = 228;
    private final Screen parent;

    public KittyTalentsSettingsScreen(Screen parent) {
        super(Component.literal("Kitty Talents - Cinematics"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        int fullW = PANEL_W - 24;
        int halfW = (fullW - 6) / 2;
        int x1 = left + 12;
        int x2 = x1 + halfW + 6;
        int y = top + 30;

        addToggle(x1, y, 78, "Cat HUD", KittyTalentsClientConfig.SHOW_COMPANION_HUD.get(), () -> {
            KittyTalentsClientConfig.SHOW_COMPANION_HUD.set(!KittyTalentsClientConfig.SHOW_COMPANION_HUD.get());
            KittyTalentsClientConfig.save();
            init();
        });
        var paw = addToggle(x1 + 82, y, 62, "Paw", KittyTalentsClientConfig.isPawButtonOn(), () -> {
            KittyTalentsClientConfig.PAW_BUTTON.set(KittyTalentsClientConfig.PAW_BUTTON.get().next());
            if (!KittyTalentsClientConfig.isPawButtonOn()) com.kittytalents.client.gui.PawPanel.close(); // nothing would close it any more
            KittyTalentsClientConfig.save();
            init();
        });
        paw.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Paw button in the inventory: tap buttons for everything that needs a key. Auto: only on phones (Android launchers)")));
        if (KittyTalentsClientConfig.PAW_BUTTON.get() == KittyTalentsClientConfig.PawButton.AUTO) {
            paw.setMessage(Component.literal("Paw: ").append(Component.literal("Auto").withStyle(ChatFormatting.AQUA)));
        }
        addToggle(x1 + 148, y, fullW - 148, "Cinematics", KittyTalentsClientConfig.CINEMATICS_MASTER.get(), () -> {
            KittyTalentsClientConfig.enableAllCinematicsLive(!KittyTalentsClientConfig.CINEMATICS_MASTER.get());
            init();
        });
        y += 24;
        addToggle(x1, y, halfW, "Cutscenes", KittyTalentsClientConfig.CINEMATICS_CUTSCENES.get(), () -> {
            KittyTalentsClientConfig.CINEMATICS_CUTSCENES.set(!KittyTalentsClientConfig.CINEMATICS_CUTSCENES.get());
            KittyTalentsClientConfig.save();
            init();
        });
        addToggle(x2, y, halfW, "Impact Frames", KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.get(), () -> {
            KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.set(!KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.get());
            KittyTalentsClientConfig.save();
            init();
        });
        y += 24;
        addToggle(x1, y, halfW, "Cat Animations", KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.get(), () -> {
            KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.set(!KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.get());
            KittyTalentsClientConfig.save();
            init();
        });
        addToggle(x2, y, halfW, "Sound Cues", KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.get(), () -> {
            KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.set(!KittyTalentsClientConfig.CINEMATICS_SOUND_CUES.get());
            KittyTalentsClientConfig.save();
            init();
        });
        y += 24;
        addToggle(x1, y, halfW / 2 - 2, "Bars", KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.get(), () -> {
            KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.set(!KittyTalentsClientConfig.CINEMATICS_LETTERBOX_BARS.get());
            KittyTalentsClientConfig.save();
            init();
        });
        addToggle(x1 + halfW / 2 + 2, y, halfW / 2 - 2, "Twine", KittyTalentsClientConfig.TWINE_ANIMATION.get(), () -> {
            KittyTalentsClientConfig.TWINE_ANIMATION.set(!KittyTalentsClientConfig.TWINE_ANIMATION.get());
            KittyTalentsClientConfig.save();
            init();
        }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Twine animation: turn into light and stream into your cat, and burst out of it again")));
        addRenderableWidget(Button.builder(
                Component.literal("Trigger: " + KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get().label()),
                b -> {
                    KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.set(KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get().next());
                    KittyTalentsClientConfig.save();
                    init();
                }).bounds(x2, y, halfW, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(
                Component.literal("Intensity: " + KittyTalentsClientConfig.IMPACT_INTENSITY.get().label()),
                b -> {
                    KittyTalentsClientConfig.IMPACT_INTENSITY.set(KittyTalentsClientConfig.IMPACT_INTENSITY.get().next());
                    KittyTalentsClientConfig.save();
                    init();
                }).bounds(x1, y, halfW, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Spacing: " + KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get() + "t"),
                b -> {
                    int next = KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get() + 6;
                    if (next > 56) next = 8;
                    KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.set(next);
                    KittyTalentsClientConfig.save();
                    init();
                }).bounds(x2, y, halfW, 20).build());
        y += 28;
        addRenderableWidget(Button.builder(Component.literal("Preview Impact"), b ->
                ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_CLAW, 0xFFEF4444, 16.0F, true, true))
                .bounds(x1, y, halfW, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Preview Cutscene"), b ->
                CutsceneDirector.play(CinematicEventType.ULTIMATE_CAST, -1, 0xFFF97316, "SOUL FLAME BARRAGE", "Preview", 1.5F, true))
                .bounds(x2, y, halfW, 20).build());
        y += 26;
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x1, y, fullW, 20).build());
    }

    private Button addToggle(int x, int y, int w, String label, boolean on, Runnable action) {
        Component text = Component.literal(label + ": ")
                .append(Component.literal(on ? "ON" : "OFF").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
        return addRenderableWidget(Button.builder(text, b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        g.fill(0, 0, this.width, this.height, 0x80000000);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE10121B);
        g.fill(left, top, left + PANEL_W, top + 2, 0xFFF59E0B);
        g.fill(left, top + PANEL_H - 2, left + PANEL_W, top + PANEL_H, 0xFFF59E0B);
        g.centeredText(this.font, Component.literal("Kitty Talents - Cinematics").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), this.width / 2, top + 11, 0xFFFFFFFF);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
