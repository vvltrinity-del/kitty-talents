package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * 26.3 GuiGraphicsExtractor implementation of Kitty Talents 6.0 anime Attack Impact Frames.
 */
public final class ImpactFrameRenderer {
    private static CinematicEventType activeType = null;
    private static int accentArgb = 0xFFEF4444;
    private static int ageTicks = 0;
    private static int durationTicks = 5;
    private static float intensityScale = 1.0F;
    private static int cooldownTicks = 0;
    private static boolean forcePreview = false;

    private ImpactFrameRenderer() {}

    public static void trigger(CinematicEventType type, int accent, float power, boolean critOrKill, boolean bypassGuards) {
        if (!bypassGuards) {
            if (!KittyTalentsClientConfig.areImpactFramesOn()) return;
            if (cooldownTicks > 0) return;
            KittyTalentsClientConfig.ImpactTriggerMode mode = KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get();
            if (mode == KittyTalentsClientConfig.ImpactTriggerMode.CRITS_AND_KILLS && !critOrKill) return;
            if (mode == KittyTalentsClientConfig.ImpactTriggerMode.HEAVY_HITS && !critOrKill && power < 8.0F) return;
        }
        activeType = type;
        accentArgb = accent;
        ageTicks = 0;
        KittyTalentsClientConfig.ImpactIntensity intensity = KittyTalentsClientConfig.IMPACT_INTENSITY.get();
        durationTicks = type.defaultDurationTicks() + (intensity == KittyTalentsClientConfig.ImpactIntensity.OVERDRIVE ? 1 : 0);
        intensityScale = intensity.visualScale() * Mth.clamp(0.85F + (power * 0.025F), 0.85F, 1.35F);
        cooldownTicks = bypassGuards ? 2 : KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get();
        forcePreview = bypassGuards;

        if (KittyTalentsClientConfig.areSoundCuesOn() || bypassGuards) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                float pitch = type == CinematicEventType.IMPACT_GUN ? 1.45F
                        : (type == CinematicEventType.IMPACT_POUNCE ? 1.30F : 0.88F);
                mc.player.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 0.42F, pitch);
            }
        }
    }

    public static void tick() {
        if (cooldownTicks > 0) cooldownTicks--;
        if (activeType != null) {
            ageTicks++;
            if (ageTicks >= durationTicks) {
                activeType = null;
                forcePreview = false;
            }
        }
    }

    public static void renderOverlay(GuiGraphicsExtractor g, float partialTick) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areImpactFramesOn()) {
            activeType = null;
            return;
        }
        float progress = Mth.clamp((ageTicks + partialTick) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        int w = g.guiWidth();
        int h = g.guiHeight();
        float vis = Mth.clamp(intensityScale, 0.4F, 1.4F);

        if (progress < 0.36F) {
            int alpha = Mth.clamp(Math.round(0xA8 * vis), 0x40, 0xCC);
            g.fill(0, 0, w, h, (alpha << 24) | 0x06060A);
            drawFrameBorder(g, w, h, 8, (0xD0 << 24) | 0xFFFFFF);
            drawCrossSlash(g, w / 2, h / 2, Math.min(w, h) / 3, accentArgb);
        } else if (progress < 0.72F) {
            int alpha = Mth.clamp(Math.round(0x66 * vis), 0x28, 0x8E);
            g.fill(0, 0, w, h, (alpha << 24) | (accentArgb & 0x00FFFFFF));
            drawFrameBorder(g, w, h, 6, (0xD8 << 24) | 0x05050A);
        } else {
            float fade = 1.0F - ((progress - 0.72F) / 0.28F);
            int alpha = Mth.clamp(Math.round(0x88 * fade * vis), 0, 0xAA);
            drawFrameBorder(g, w, h, 4, (alpha << 24) | (accentArgb & 0x00FFFFFF));
        }
    }

    private static void drawFrameBorder(GuiGraphicsExtractor g, int w, int h, int t, int color) {
        g.fill(0, 0, w, t, color);
        g.fill(0, h - t, w, h, color);
        g.fill(0, 0, t, h, color);
        g.fill(w - t, 0, w, h, color);
    }

    private static void drawCrossSlash(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
        int steps = 16;
        int col = (0xE0 << 24) | (color & 0x00FFFFFF);
        for (int i = -steps; i <= steps; i++) {
            int dx = (i * r) / steps;
            int dy = (i * r) / (steps * 2);
            g.fill(cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2, col);
            g.fill(cx + dx - 1, cy - dy - 1, cx + dx + 1, cy - dy + 1, 0xE0FFFFFF);
        }
    }
}
