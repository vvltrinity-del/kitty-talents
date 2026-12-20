package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.util.CatSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * 26.3 GuiGraphicsExtractor implementation of Kitty Talents 6.0 anime cutscenes (letterbox bars, banner, particles, sound cues).
 */
public final class CutsceneDirector {
    private static CinematicEventType activeType = null;
    private static int focusEntityId = -1;
    private static int accentArgb = 0xFFDC2626;
    private static String headline = "";
    private static String subtitle = "";
    private static int ageTicks = 0;
    private static int durationTicks = 50;
    private static boolean forcePreview = false;

    private CutsceneDirector() {}

    public static void play(CinematicEventType type, int catEntityId, int accent,
                            String title, String sub, float power, boolean bypassGuards) {
        if (!bypassGuards && !KittyTalentsClientConfig.areCutscenesOn()) return;
        activeType = type;
        focusEntityId = catEntityId;
        accentArgb = accent;
        headline = title != null ? title : "";
        subtitle = sub != null ? sub : "";
        ageTicks = 0;
        durationTicks = type.defaultDurationTicks();
        forcePreview = bypassGuards;

        if (type == CinematicEventType.DIRE_AWAKENING || type == CinematicEventType.ULTIMATE_CAST) {
            ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_ARCANE, accent, 16.0F, true, bypassGuards);
        } else if (type == CinematicEventType.BOSS_FINISHER) {
            ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_CLAW, accent, 18.0F, true, bypassGuards);
        } else if (type == CinematicEventType.NINE_LIVES_CLUTCH) {
            ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_ARCANE, accent, 14.0F, true, bypassGuards);
        } else if (type == CinematicEventType.APOTHECAT_ASCENSION && power >= 1.35F) {
            ImpactFrameRenderer.trigger(CinematicEventType.IMPACT_ARCANE, accent, 14.0F, true, bypassGuards);
        }

        if (KittyTalentsClientConfig.areSoundCuesOn() || bypassGuards) {
            playSoundCue(type);
        }
    }

    public static boolean isCutsceneActive() { return activeType != null; }

    private static void playSoundCue(CinematicEventType type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        switch (type) {
            case DIRE_AWAKENING -> {
                mc.player.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.45F, 1.15F);
                mc.player.playSound(SoundEvents.BEACON_POWER_SELECT, 0.70F, 0.85F);
            }
            case APOTHECAT_ASCENSION -> {
                mc.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.65F, 1.15F);
                mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, 1.25F);
            }
            case ULTIMATE_CAST -> {
                mc.player.playSound(SoundEvents.BEACON_ACTIVATE, 0.60F, 1.35F);
                mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 1.40F);
            }
            case CAPTAIN_RALLY -> {
                mc.player.playSound(SoundEvents.BELL_RESONATE, 0.55F, 1.35F);
                mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.60F, 1.20F);
            }
            case NINE_LIVES_CLUTCH -> mc.player.playSound(SoundEvents.TOTEM_USE, 0.50F, 1.12F);
            case BOSS_FINISHER -> {
                mc.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.60F, 0.92F);
                mc.player.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 0.75F, 0.75F);
            }
            case LEVEL_MILESTONE -> mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.65F, 1.2F);
            case NEW_COMPANION -> mc.player.playSound(CatSounds.purreow(), 0.80F, 1.1F);
            default -> {}
        }
    }

    public static void tick() {
        if (activeType == null) return;
        ageTicks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && focusEntityId >= 0) {
            Entity target = mc.level.getEntity(focusEntityId);
            if (target != null && target.isAlive()) {
                spawnCutsceneParticles(mc, target, activeType, ageTicks);
            }
        }
        if (ageTicks >= durationTicks) {
            activeType = null;
            focusEntityId = -1;
            forcePreview = false;
        }
    }

    private static void spawnCutsceneParticles(Minecraft mc, Entity cat, CinematicEventType type, int tick) {
        ParticleOptions particle = switch (type) {
            case DIRE_AWAKENING -> (tick % 2 == 0) ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
            case APOTHECAT_ASCENSION -> ParticleTypes.END_ROD;
            case ULTIMATE_CAST -> (tick % 2 == 0) ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT;
            case CAPTAIN_RALLY -> ParticleTypes.ELECTRIC_SPARK;
            case NINE_LIVES_CLUTCH -> ParticleTypes.TOTEM_OF_UNDYING;
            case BOSS_FINISHER -> ParticleTypes.CRIT;
            case NEW_COMPANION -> ParticleTypes.HEART;
            default -> ParticleTypes.ENCHANT;
        };
        double angle = tick * 0.45D;
        double rad = 0.75D;
        double px = cat.getX() + Math.cos(angle) * rad;
        double pz = cat.getZ() + Math.sin(angle) * rad;
        double py = cat.getY() + 0.25D + ((tick % 20) * 0.06D);
        mc.level.addParticle(particle, px, py, pz, 0.0D, 0.05D, 0.0D);
        mc.level.addParticle(particle, cat.getX() - Math.cos(angle) * rad, py, cat.getZ() - Math.sin(angle) * rad, 0.0D, 0.05D, 0.0D);
    }

    public static void renderOverlay(GuiGraphicsExtractor g, float partialTick) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCutscenesOn()) {
            activeType = null;
            return;
        }
        float t = Mth.clamp((ageTicks + partialTick) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float easeIn = smoothstep(0.0F, 0.16F, t);
        float easeOut = 1.0F - smoothstep(0.80F, 1.0F, t);
        float alpha = Mth.clamp(easeIn * easeOut, 0.0F, 1.0F);
        int w = g.guiWidth();
        int h = g.guiHeight();
        int rgb = accentArgb & 0x00FFFFFF;

        if (forcePreview || KittyTalentsClientConfig.areLetterboxBarsOn()) {
            int barH = Math.round(h * 0.11F * alpha);
            g.fill(0, 0, w, barH, 0xFF06060A);
            g.fill(0, h - barH, w, h, 0xFF06060A);
            int lineA = Math.round(0xFF * alpha);
            if (barH > 2) {
                g.fill(0, barH - 2, w, barH, (lineA << 24) | rgb);
                g.fill(0, h - barH, w, h - barH + 2, (lineA << 24) | rgb);
            }
        }

        int textA = Math.round(0xFF * alpha);
        if (textA > 16) {
            Minecraft mc = Minecraft.getInstance();
            int cx = w / 2;
            int by = Math.round(h * 0.15F);
            int bw = Math.min(w - 24, 240);
            g.fill(cx - bw / 2, by, cx + bw / 2, by + (subtitle.isEmpty() ? 22 : 34), (Math.round(0xB8 * alpha) << 24) | 0x0D0F18);
            g.fill(cx - bw / 2, by, cx + bw / 2, by + 2, (textA << 24) | rgb);
            g.centeredText(mc.font, headline, cx, by + 6, (textA << 24) | rgb);
            if (!subtitle.isEmpty()) {
                g.centeredText(mc.font, subtitle, cx, by + 19, (textA << 24) | 0xE5E7EB);
            }
        }
    }

    private static float smoothstep(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
