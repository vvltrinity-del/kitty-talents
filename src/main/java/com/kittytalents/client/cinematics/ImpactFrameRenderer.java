package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import com.kittytalents.loader.client.event.RenderGuiOverlayEvent;
import com.kittytalents.loader.client.event.ViewportEvent;
import com.kittytalents.loader.client.gui.overlay.VanillaGuiOverlay;
import com.kittytalents.loader.event.TickEvent;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Renders crisp 2-beat anime Attack Impact Frames (stark ink flash -> inverted white/accent flash,
 * radial manga speedline wedges, directional claw slashes / pounce tunnel / gun crosshair / elemental burst)
 * plus spring-damped FOV punch and directional micro-screen shake.
 */
public final class ImpactFrameRenderer {
    private static CinematicEventType activeType = null;
    private static int accentArgb = 0xFFEF4444;
    private static int ageTicks = 0;
    private static int durationTicks = 5;
    private static float intensityScale = 1.0F;
    private static long seed = 1L;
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
        seed = System.nanoTime();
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

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (cooldownTicks > 0) cooldownTicks--;
        if (activeType != null) {
            ageTicks++;
            if (ageTicks >= durationTicks) {
                activeType = null;
                forcePreview = false;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (activeType == null) return;
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        if (!forcePreview && !KittyTalentsClientConfig.areImpactFramesOn()) {
            activeType = null;
            return;
        }

        float progress = Mth.clamp((ageTicks + event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        Matrix4f mat = event.getGuiGraphics().pose().last().pose();

        float vis = Mth.clamp(intensityScale, 0.4F, 1.4F);
        float rAcc = ((accentArgb >> 16) & 0xFF) / 255.0F;
        float gAcc = ((accentArgb >> 8) & 0xFF) / 255.0F;
        float bAcc = (accentArgb & 0xFF) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        float cx = w * 0.5F;
        float cy = h * 0.5F;
        float radius = (float) Math.hypot(cx, cy) * 1.15F;

        if (progress < 0.36F) {
            float inkAlpha = Mth.clamp(0.68F * vis, 0.25F, 0.82F);
            fillRect(buf, mat, 0, 0, w, h, 0.03F, 0.03F, 0.05F, inkAlpha);
            drawRadialSpeedlines(buf, mat, cx, cy, radius, 26, 0.42F, 1.0F, 1.0F, 1.0F, 0.85F * vis, seed);
            drawAttackMotif(buf, mat, cx, cy, w, h, activeType, 1.0F, 1.0F, 1.0F, rAcc, gAcc, bAcc, 0.92F * vis, seed);
        } else if (progress < 0.72F) {
            float flashAlpha = Mth.clamp(0.42F * vis, 0.16F, 0.56F);
            fillRect(buf, mat, 0, 0, w, h,
                    Mth.lerp(0.32F, 1.0F, rAcc),
                    Mth.lerp(0.32F, 1.0F, gAcc),
                    Mth.lerp(0.32F, 1.0F, bAcc),
                    flashAlpha);
            drawRadialSpeedlines(buf, mat, cx, cy, radius, 30, 0.36F, 0.02F, 0.02F, 0.04F, 0.88F * vis, seed + 17L);
            drawAttackMotif(buf, mat, cx, cy, w, h, activeType, rAcc, gAcc, bAcc, 0.04F, 0.04F, 0.06F, 0.95F * vis, seed);
        } else {
            float fade = 1.0F - ((progress - 0.72F) / 0.28F);
            drawRadialSpeedlines(buf, mat, cx, cy, radius, 18, 0.55F, rAcc, gAcc, bAcc, 0.55F * fade * vis, seed + 31L);
            drawAttackMotif(buf, mat, cx, cy, w, h, activeType, rAcc, gAcc, bAcc, 1.0F, 1.0F, 1.0F, 0.65F * fade * vis, seed);
        }

        tess.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCameraEffectsOn()) return;

        float progress = Mth.clamp((ageTicks + (float) event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float punch = (float) Math.sin(progress * Math.PI);
        float camScale = KittyTalentsClientConfig.IMPACT_INTENSITY.get().cameraScale();
        double deltaFov = -6.5D * punch * camScale;
        event.setFOV(Math.min(event.getFOV(), Math.max(30.0D, event.getFOV() + deltaFov))); // never out of a spyglass
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (activeType == null) return;
        if (!forcePreview && !KittyTalentsClientConfig.areCameraEffectsOn()) return;

        float progress = Mth.clamp((ageTicks + (float) event.getPartialTick()) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
        float decay = (1.0F - progress) * KittyTalentsClientConfig.IMPACT_INTENSITY.get().cameraScale();
        float dir = ((seed & 1L) == 0L) ? 1.0F : -1.0F;
        float shakeRoll = (float) Math.sin(progress * Math.PI * 3.0F) * 2.8F * decay * dir;
        float shakePitch = (float) Math.cos(progress * Math.PI * 2.5F) * 1.4F * decay;
        event.setRoll(event.getRoll() + shakeRoll);
        event.setPitch(event.getPitch() + shakePitch);
    }

    private static void drawRadialSpeedlines(BufferBuilder buf, Matrix4f mat,
                                             float cx, float cy, float radius, int count, float innerRatio,
                                             float r, float g, float b, float a, long s) {
        float clampedA = Mth.clamp(a, 0.0F, 1.0F);
        for (int i = 0; i < count; i++) {
            float hash = frac(Math.sin((i + 1) * 12.9898F + (s & 1023L) * 0.13F) * 43758.5453F);
            float baseAngle = (float) ((i / (double) count) * Math.PI * 2.0D + (hash - 0.5F) * 0.14F);
            float halfSpread = 0.016F + hash * 0.026F;
            float tipDist = radius * (innerRatio + hash * 0.24F);

            float tipX = cx + Mth.cos(baseAngle) * tipDist;
            float tipY = cy + Mth.sin(baseAngle) * tipDist;
            float outerX1 = cx + Mth.cos(baseAngle - halfSpread) * radius;
            float outerY1 = cy + Mth.sin(baseAngle - halfSpread) * radius;
            float outerX2 = cx + Mth.cos(baseAngle + halfSpread) * radius;
            float outerY2 = cy + Mth.sin(baseAngle + halfSpread) * radius;

            buf.vertex(mat, tipX, tipY, 0).color(r, g, b, 0.0F).endVertex();
            buf.vertex(mat, outerX1, outerY1, 0).color(r, g, b, clampedA).endVertex();
            buf.vertex(mat, outerX2, outerY2, 0).color(r, g, b, clampedA).endVertex();
        }
    }

    private static void drawAttackMotif(BufferBuilder buf, Matrix4f mat,
                                        float cx, float cy, float w, float h,
                                        CinematicEventType type,
                                        float r1, float g1, float b1,
                                        float r2, float g2, float b2,
                                        float alpha, long s) {
        float a = Mth.clamp(alpha, 0.0F, 1.0F);
        float dir = ((s & 2L) == 0L) ? 1.0F : -1.0F;
        switch (type) {
            case IMPACT_CLAW -> {
                float baseAngle = dir > 0 ? -0.46F : 0.46F;
                float len = Math.max(w, h) * 0.62F;
                for (int k = -1; k <= 1; k++) {
                    float offX = -Mth.sin(baseAngle) * k * 24.0F;
                    float offY = Mth.cos(baseAngle) * k * 24.0F;
                    float thick = k == 0 ? 11.0F : 7.0F;
                    drawSlashRibbon(buf, mat, cx + offX, cy + offY, baseAngle, len, thick, r1, g1, b1, a);
                    drawSlashRibbon(buf, mat, cx + offX, cy + offY, baseAngle, len * 0.85F, thick * 0.45F, r2, g2, b2, a);
                }
            }
            case IMPACT_POUNCE -> {
                float sz = Math.min(w, h) * 0.24F;
                drawDiamond(buf, mat, cx, cy, sz, sz * 1.15F, r1, g1, b1, a * 0.65F);
                drawSlashRibbon(buf, mat, cx, cy, -0.78F, sz * 2.5F, 9.0F, r2, g2, b2, a);
                drawSlashRibbon(buf, mat, cx, cy, 0.78F, sz * 2.5F, 9.0F, r2, g2, b2, a);
            }
            case IMPACT_GUN -> {
                float arm = Math.min(w, h) * 0.42F;
                drawSlashRibbon(buf, mat, cx, cy, 0.0F, arm, 8.0F, r1, g1, b1, a);
                drawSlashRibbon(buf, mat, cx, cy, (float) (Math.PI * 0.5D), arm, 8.0F, r1, g1, b1, a);
                drawSlashRibbon(buf, mat, cx, cy, 0.785F, arm * 0.55F, 5.0F, r2, g2, b2, a * 0.85F);
                drawSlashRibbon(buf, mat, cx, cy, -0.785F, arm * 0.55F, 5.0F, r2, g2, b2, a * 0.85F);
            }
            case IMPACT_ARCANE -> {
                float arm = Math.min(w, h) * 0.46F;
                for (int i = 0; i < 4; i++) {
                    float ang = (float) (i * Math.PI * 0.25D + 0.18D);
                    drawSlashRibbon(buf, mat, cx, cy, ang, arm * (i % 2 == 0 ? 1.0F : 0.72F), 7.5F, r1, g1, b1, a);
                }
                drawDiamond(buf, mat, cx, cy, 24.0F, 24.0F, r2, g2, b2, a);
            }
            default -> drawSlashRibbon(buf, mat, cx, cy, -0.45F, Math.max(w, h) * 0.55F, 10.0F, r1, g1, b1, a);
        }
    }

    private static void drawSlashRibbon(BufferBuilder buf, Matrix4f mat,
                                        float cx, float cy, float angle, float halfLen, float halfThick,
                                        float r, float g, float b, float a) {
        float dx = Mth.cos(angle) * halfLen;
        float dy = Mth.sin(angle) * halfLen;
        float nx = -Mth.sin(angle) * halfThick;
        float ny = Mth.cos(angle) * halfThick;

        buf.vertex(mat, cx - dx, cy - dy, 0).color(r, g, b, 0.0F).endVertex();
        buf.vertex(mat, cx + nx, cy + ny, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, cx - nx, cy - ny, 0).color(r, g, b, a).endVertex();

        buf.vertex(mat, cx + dx, cy + dy, 0).color(r, g, b, 0.0F).endVertex();
        buf.vertex(mat, cx - nx, cy - ny, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, cx + nx, cy + ny, 0).color(r, g, b, a).endVertex();
    }

    private static void drawDiamond(BufferBuilder buf, Matrix4f mat,
                                    float cx, float cy, float rx, float ry,
                                    float r, float g, float b, float a) {
        buf.vertex(mat, cx, cy - ry, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, cx + rx, cy, 0).color(r, g, b, 0.0F).endVertex();
        buf.vertex(mat, cx - rx, cy, 0).color(r, g, b, 0.0F).endVertex();

        buf.vertex(mat, cx, cy + ry, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, cx - rx, cy, 0).color(r, g, b, 0.0F).endVertex();
        buf.vertex(mat, cx + rx, cy, 0).color(r, g, b, 0.0F).endVertex();
    }

    private static void fillRect(BufferBuilder buf, Matrix4f mat,
                                 float x1, float y1, float x2, float y2,
                                 float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x1, y2, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x2, y2, 0).color(r, g, b, a).endVertex();

        buf.vertex(mat, x1, y1, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x2, y2, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x2, y1, 0).color(r, g, b, a).endVertex();
    }

    private static float frac(double v) {
        return (float) (v - Math.floor(v));
    }
}
