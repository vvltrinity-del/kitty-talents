package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import com.kittytalents.loader.client.event.RenderGuiOverlayEvent;
import com.kittytalents.loader.client.event.ViewportEvent;
import com.kittytalents.loader.client.gui.overlay.VanillaGuiOverlay;
import com.kittytalents.loader.event.TickEvent;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Directs Kitty Talents 6.0 anime cutscenes: eased widescreen letterbox bars, rotating radial light rays,
 * bold splash title banners, dramatic FOV zoom & camera tilt, world particle spirals around the featured cat,
 * and synchronized opening elemental impact frames for Ultimates, Captain Rallies, Dire Awakening, and Ascensions.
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

        // Kick off a synchronized opening Impact Frame for major cutscenes & Ultimate abilities!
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

    public static boolean isCutsceneActive() {
        return activeType != null;
    }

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
            case NEW_COMPANION -> mc.player.playSound(SoundEvents.CAT_PURREOW, 0.80F, 1.1F);
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || activeType == null) return;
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

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (activeType == null) return;
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCutscenesOn()) {
            activeType = null;
            return;
        }

        float t = Mth.clamp((ageTicks + event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float easeIn = smoothstep(0.0F, 0.16F, t);
        float easeOut = 1.0F - smoothstep(0.80F, 1.0F, t);
        float alpha = Mth.clamp(easeIn * easeOut, 0.0F, 1.0F);

        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        boolean isMajor = activeType == CinematicEventType.DIRE_AWAKENING
                || activeType == CinematicEventType.APOTHECAT_ASCENSION
                || activeType == CinematicEventType.ULTIMATE_CAST
                || activeType == CinematicEventType.NINE_LIVES_CLUTCH
                || activeType == CinematicEventType.BOSS_FINISHER;

        if (isMajor) {
            drawSunburstHalo(g.pose().last().pose(), w * 0.5F, h * 0.5F,
                    (float) Math.hypot(w * 0.5F, h * 0.5F), accentArgb, 0.16F * alpha, t * 1.4F);
        }

        if (forcePreview || KittyTalentsClientConfig.areLetterboxBarsOn()) {
            int maxBar = isMajor ? Math.max(26, (int) (h * 0.12F)) : Math.max(16, (int) (h * 0.075F));
            int barH = Math.round(maxBar * alpha);
            if (barH > 0) {
                int black = 0xEE07070B;
                int accentTrim = (Math.round(alpha * 220) << 24) | (accentArgb & 0x00FFFFFF);
                g.fill(0, 0, w, barH, black);
                g.fill(0, barH, w, barH + 2, accentTrim);
                g.fill(0, h - barH, w, h, black);
                g.fill(0, h - barH - 2, w, h - barH, accentTrim);
            }
        }

        Font font = Minecraft.getInstance().font;
        float slideX = (1.0F - smoothstep(0.0F, 0.18F, t)) * -40.0F;
        int bannerY = h - (isMajor ? Math.max(66, (int) (h * 0.25F)) : Math.max(54, (int) (h * 0.20F)));

        int bannerBg = (Math.round(alpha * 175) << 24) | 0x090A12;
        int accentSolid = (Math.round(alpha * 255) << 24) | (accentArgb & 0x00FFFFFF);
        int textWhite = (Math.round(alpha * 255) << 24) | 0xFFFFFF;
        int textSub = (Math.round(alpha * 230) << 24) | 0xE2E8F0;

        int headW = Math.round(font.width(headline) * 1.65F);
        int subW = font.width(subtitle);
        int boxW = Math.max(180, Math.max(headW, subW) + 38);
        int boxX = Math.round((w - boxW) * 0.5F + slideX);

        g.fill(boxX, bannerY, boxX + boxW, bannerY + 38, bannerBg);
        g.fill(boxX, bannerY, boxX + 4, bannerY + 38, accentSolid);
        g.fill(boxX + boxW - 4, bannerY, boxX + boxW, bannerY + 38, accentSolid);
        g.fill(boxX, bannerY, boxX + boxW, bannerY + 1, accentSolid);
        g.fill(boxX, bannerY + 37, boxX + boxW, bannerY + 38, accentSolid);

        PoseStack pose = g.pose();
        pose.pushPose();
        float scale = 1.5F;
        pose.translate(w * 0.5F + slideX, bannerY + 6.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        int scaledHalf = font.width(headline) / 2;
        g.drawString(font, headline, -scaledHalf, 0, accentSolid, true);
        pose.popPose();

        if (!subtitle.isEmpty()) {
            int subX = Math.round((w - subW) * 0.5F + slideX);
            g.drawString(font, subtitle, subX, bannerY + 23, textSub, true);
        }

        if (isMajor && alpha > 0.2F) {
            String tag = activeType == CinematicEventType.ULTIMATE_CAST ? "ULTIMATE" : "KITTY TALENTS";
            g.drawString(font, tag, w - font.width(tag) - 10, 6, textWhite, false);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCameraEffectsOn()) return;

        float t = Mth.clamp((ageTicks + (float) event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float envelope = smoothstep(0.0F, 0.20F, t) * (1.0F - smoothstep(0.75F, 1.0F, t));
        double zoom = switch (activeType) {
            case DIRE_AWAKENING, BOSS_FINISHER, ULTIMATE_CAST -> -11.5D;
            case APOTHECAT_ASCENSION, NINE_LIVES_CLUTCH -> -9.5D;
            case CAPTAIN_RALLY -> -6.0D;
            default -> -5.0D;
        };
        event.setFOV(Math.min(event.getFOV(), Math.max(35.0D, event.getFOV() + zoom * envelope)));
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCameraEffectsOn()) return;

        float t = Mth.clamp((ageTicks + (float) event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float envelope = smoothstep(0.0F, 0.20F, t) * (1.0F - smoothstep(0.78F, 1.0F, t));
        float rollTilt = (float) Math.sin(t * Math.PI * 1.5F) * 2.2F * envelope;
        event.setRoll(event.getRoll() + rollTilt);
    }

    private static void drawSunburstHalo(Matrix4f mat, float cx, float cy, float radius,
                                         int argb, float maxAlpha, float angleOffset) {
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        int rays = 14;
        for (int i = 0; i < rays; i++) {
            float a0 = angleOffset + (float) ((i / (double) rays) * Math.PI * 2.0D);
            float spread = 0.075F;
            float ox1 = cx + Mth.cos(a0 - spread) * radius;
            float oy1 = cy + Mth.sin(a0 - spread) * radius;
            float ox2 = cx + Mth.cos(a0 + spread) * radius;
            float oy2 = cy + Mth.sin(a0 + spread) * radius;
            float ix = cx + Mth.cos(a0) * (radius * 0.45F);
            float iy = cy + Mth.sin(a0) * (radius * 0.45F);

            buf.vertex(mat, ix, iy, 0).color(r, g, b, 0.0F).endVertex();
            buf.vertex(mat, ox1, oy1, 0).color(r, g, b, maxAlpha).endVertex();
            buf.vertex(mat, ox2, oy2, 0).color(r, g, b, maxAlpha).endVertex();
        }

        tess.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
