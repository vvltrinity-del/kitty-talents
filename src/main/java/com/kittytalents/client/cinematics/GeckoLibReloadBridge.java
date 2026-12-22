package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.3 procedural 13-clip skeletal animation driver for {@link KTCatModel}.
 * GeckoLib 4 is optional on 1.20.1 and not targeted on 26.3, so this drives the cat's head, body, limbs, and tail
 * directly with smooth blended curves for every clip and emote.
 */
public final class GeckoLibReloadBridge {
    public enum SkeletalClip {
        CLAW_LUNGE(10),
        POUNCE_LEAP(14),
        GUN_RECOIL(7),
        GUN_RELOAD(28),
        PET_BOUNCE(14),
        ASCEND_LEVITATE(56),
        EMOTE_SALUTE(34),
        EMOTE_FLIP(24),
        EMOTE_ROLL(30),
        EMOTE_CROUCH(36),
        DODGE(8),
        ABILITY_CAST(12),
        GROOM(40);

        private final int durationTicks;
        SkeletalClip(int durationTicks) { this.durationTicks = durationTicks; }
        public int durationTicks() { return durationTicks; }
    }

    private record ActiveClip(SkeletalClip clip, long startedAtTick, boolean forcePreview) {}

    private static final Map<Integer, ActiveClip> ACTIVE = new ConcurrentHashMap<>();

    private GeckoLibReloadBridge() {}

    public static void triggerEvent(int entityId, CinematicEventType type, boolean forcePreview) {
        if (type == null) return;
        SkeletalClip clip = switch (type) {
            case ANIM_CLAW_LUNGE -> SkeletalClip.CLAW_LUNGE;
            case ANIM_POUNCE_LEAP -> SkeletalClip.POUNCE_LEAP;
            case ANIM_GUN_RECOIL -> SkeletalClip.GUN_RECOIL;
            case ANIM_GUN_RELOAD -> SkeletalClip.GUN_RELOAD;
            case ANIM_PET_BOUNCE -> SkeletalClip.PET_BOUNCE;
            case ANIM_ASCEND_LEVITATE -> SkeletalClip.ASCEND_LEVITATE;
            case ANIM_EMOTE_SALUTE -> SkeletalClip.EMOTE_SALUTE;
            case ANIM_EMOTE_FLIP -> SkeletalClip.EMOTE_FLIP;
            case ANIM_EMOTE_ROLL -> SkeletalClip.EMOTE_ROLL;
            case ANIM_EMOTE_CROUCH -> SkeletalClip.EMOTE_CROUCH;
            default -> null;
        };
        if (clip != null) triggerClip(entityId, clip, forcePreview);
    }

    public static void triggerClip(int entityId, SkeletalClip clip, boolean forcePreview) {
        if (!forcePreview && !KittyTalentsClientConfig.areCatAnimationsOn()) return;
        if (clip == null) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        ACTIVE.put(entityId, new ActiveClip(clip, now, forcePreview));
    }

    public static boolean isHandlingOneShot(TalentedCat cat) {
        ActiveClip ac = activeFor(cat);
        return ac != null;
    }

    private static ActiveClip activeFor(TalentedCat cat) {
        ActiveClip ac = ACTIVE.get(cat.getId());
        if (ac == null) return null;
        if (!ac.forcePreview && !KittyTalentsClientConfig.areCatAnimationsOn()) {
            ACTIVE.remove(cat.getId(), ac);
            return null;
        }
        long now = cat.level().getGameTime();
        if (now - ac.startedAtTick >= ac.clip.durationTicks() || now < ac.startedAtTick) {
            ACTIVE.remove(cat.getId(), ac);
            return null;
        }
        return ac;
    }

    private record Timing(float t, float p, float w) {}

    private static Timing computeTiming(TalentedCat cat, ActiveClip ac, float partialTick) {
        float t = Math.max(0.0F, (cat.level().getGameTime() - ac.startedAtTick) + partialTick);
        float dur = Math.max(1.0F, ac.clip.durationTicks());
        float p = Mth.clamp(t / dur, 0.0F, 1.0F);
        float in = Mth.clamp(t / 3.0F, 0.0F, 1.0F);
        float out = Mth.clamp((dur - t) / 3.0F, 0.0F, 1.0F);
        float w = Math.min(in, out);
        w = w * w * (3.0F - 2.0F * w);
        return new Timing(t, p, w);
    }

    /**
     * Whole-entity transforms applied in {@code TalentedCatRenderer.setupRotations} so head, body, limbs, tail,
     * armor, collar, accessories, pack, wings, and weapons move together as one cohesive body.
     */
    public static void applyEntityPose(TalentedCat cat, float partialTick, com.mojang.blaze3d.vertex.PoseStack poseStack) {
        if (cat == null || cat.isIncapacitated()) return;
        ActiveClip ac = activeFor(cat);
        if (ac == null) return;
        Timing tm = computeTiming(cat, ac, partialTick);
        float t = tm.t();
        float p = tm.p();
        float w = tm.w();

        switch (ac.clip) {
            case EMOTE_FLIP -> {
                float hop = Mth.sin(p * (float) Math.PI) * 0.65F;
                poseStack.translate(0.0F, hop + 0.34F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(-p * 360.0F));
                poseStack.translate(0.0F, -0.34F, 0.0F);
            }
            case EMOTE_ROLL -> {
                float sway = Mth.sin(p * (float) Math.PI) * 0.22F;
                poseStack.translate(sway, 0.24F - 0.05F * w, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.ZP.rotationDegrees(p * 360.0F));
                poseStack.translate(0.0F, -0.24F, 0.0F);
            }
            case ASCEND_LEVITATE -> {
                float lift = (0.30F + Mth.sin(t * 0.35F) * 0.08F) * w;
                poseStack.translate(0.0F, lift, 0.0F);
                poseStack.translate(0.0F, 0.30F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(10.0F * w));
                poseStack.translate(0.0F, -0.30F, 0.0F);
            }
            case POUNCE_LEAP -> {
                float pitchDeg = Mth.lerp(p, 22.0F, -16.0F) * w;
                poseStack.translate(0.0F, 0.30F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(pitchDeg));
                poseStack.translate(0.0F, -0.30F, 0.0F);
            }
            case CLAW_LUNGE -> {
                float lunge = Mth.sin(p * (float) Math.PI) * w;
                poseStack.translate(0.0F, 0.04F * lunge, -0.10F * lunge);
                poseStack.translate(0.0F, 0.30F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(-10.0F * lunge));
                poseStack.translate(0.0F, -0.30F, 0.0F);
            }
            case GUN_RECOIL -> {
                float kick = (1.0F - p) * w;
                poseStack.translate(0.0F, 0.0F, 0.05F * kick);
                poseStack.translate(0.0F, 0.30F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(6.0F * kick));
                poseStack.translate(0.0F, -0.30F, 0.0F);
            }
            case DODGE -> {
                poseStack.translate(0.0F, 0.28F, 0.0F);
                poseStack.rotate(com.mojang.math.Axis.ZP.rotationDegrees(16.0F * w));
                poseStack.translate(0.0F, -0.28F, 0.0F);
            }
            case EMOTE_CROUCH -> poseStack.translate(0.0F, -0.11F * w, 0.0F);
            default -> {}
        }
    }

    public static void applyToCatModel(KTCatModel m, TalentedCat cat, float age) {
        applyToCatModel(m, cat, age, 0.0F);
    }

    public static void applyToCatModel(KTCatModel m, TalentedCat cat, float age, float partialTick) {
        ActiveClip ac = activeFor(cat);
        if (ac == null) return;
        Timing tm = computeTiming(cat, ac, partialTick);
        float t = tm.t();
        float p = tm.p();
        float w = tm.w();

        switch (ac.clip) {
            case CLAW_LUNGE -> {
                float slash = Mth.sin(p * (float) Math.PI) * w;
                m.rightFrontLeg.xRot -= 1.35F * slash;
                m.leftFrontLeg.xRot -= 0.90F * slash;
                m.head.xRot -= 0.35F * w;
                m.tailRoot.yRot += Mth.sin(t * 1.1F) * 0.35F * w;
            }
            case POUNCE_LEAP -> {
                m.leftFrontLeg.xRot = Mth.lerp(w, m.leftFrontLeg.xRot, -1.35F);
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -1.35F);
                m.leftHindLeg.xRot = Mth.lerp(w, m.leftHindLeg.xRot, 1.15F);
                m.rightHindLeg.xRot = Mth.lerp(w, m.rightHindLeg.xRot, 1.15F);
                m.tail.xRot = Mth.lerp(w, m.tail.xRot, 1.55F);
            }
            case GUN_RECOIL -> {
                float kick = (1.0F - p) * w;
                m.head.xRot -= 0.22F * kick;
                m.leftFrontLeg.xRot += 0.25F * kick;
                m.rightFrontLeg.xRot += 0.25F * kick;
            }
            case GUN_RELOAD -> {
                float beat = Mth.sin(p * (float) Math.PI * 3.0F);
                m.head.zRot += 0.25F * w;
                m.head.xRot += 0.20F * w;
                m.leftFrontLeg.xRot = Mth.lerp(w, m.leftFrontLeg.xRot, -0.95F + beat * 0.35F);
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -0.55F - beat * 0.20F);
                m.tailRoot.yRot += Mth.sin(t * 0.5F) * 0.22F * w;
            }
            case PET_BOUNCE -> {
                float knead = Mth.sin(t * 1.2F);
                m.leftFrontLeg.xRot -= (0.45F + 0.35F * knead) * w;
                m.rightFrontLeg.xRot -= (0.45F - 0.35F * knead) * w;
                m.head.xRot -= 0.15F * w;
                m.tail.xRot += 0.35F * w;
                m.tailRoot.yRot += Mth.sin(t * 0.7F) * 0.25F * w;
            }
            case ASCEND_LEVITATE -> {
                m.head.xRot -= 0.35F * w;
                m.leftFrontLeg.xRot += 0.35F * w;
                m.rightFrontLeg.xRot += 0.35F * w;
                m.leftHindLeg.xRot += 0.28F * w;
                m.rightHindLeg.xRot += 0.28F * w;
                m.tailRoot.yRot += Mth.sin(t * 0.5F) * 0.40F * w;
                m.tail.xRot += Mth.sin(t * 0.35F) * 0.18F * w;
            }
            case EMOTE_SALUTE -> {
                m.head.xRot -= 0.20F * w;
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -1.65F);
                m.rightFrontLeg.zRot = Mth.lerp(w, m.rightFrontLeg.zRot, -0.22F);
                m.leftFrontLeg.xRot = Mth.lerp(w, m.leftFrontLeg.xRot, 0.05F);
                m.tail.xRot += 0.30F * w;
            }
            case EMOTE_FLIP -> {
                m.head.xRot -= 0.25F * w;
                m.leftFrontLeg.xRot = Mth.lerp(w, m.leftFrontLeg.xRot, -1.05F);
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -1.05F);
                m.leftHindLeg.xRot = Mth.lerp(w, m.leftHindLeg.xRot, 1.05F);
                m.rightHindLeg.xRot = Mth.lerp(w, m.rightHindLeg.xRot, 1.05F);
                m.tail.xRot = Mth.lerp(w, m.tail.xRot, 1.55F);
            }
            case EMOTE_ROLL -> {
                float wiggle = Mth.sin(t * 0.9F);
                m.head.xRot -= 0.18F * w;
                m.leftFrontLeg.xRot = Mth.lerp(w, m.leftFrontLeg.xRot, -0.65F + wiggle * 0.25F);
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -0.65F - wiggle * 0.25F);
                m.leftHindLeg.xRot = Mth.lerp(w, m.leftHindLeg.xRot, 0.55F - wiggle * 0.20F);
                m.rightHindLeg.xRot = Mth.lerp(w, m.rightHindLeg.xRot, 0.55F + wiggle * 0.20F);
                m.tailRoot.yRot += wiggle * 0.55F * w;
            }
            case EMOTE_CROUCH -> {
                m.head.xRot += 0.15F * w;
                m.leftFrontLeg.xRot -= 0.45F * w;
                m.rightFrontLeg.xRot -= 0.45F * w;
                m.leftHindLeg.xRot += 0.45F * w;
                m.rightHindLeg.xRot += 0.45F * w;
                m.tailRoot.yRot += Mth.sin(t * 0.6F) * 0.35F * w;
            }
            case DODGE -> {
                m.head.xRot += 0.35F * w;
                m.head.zRot += 0.30F * w;
                m.leftFrontLeg.xRot -= 0.7F * w;
                m.rightFrontLeg.xRot -= 0.7F * w;
                m.leftHindLeg.xRot += 0.7F * w;
                m.rightHindLeg.xRot += 0.7F * w;
            }
            case ABILITY_CAST -> {
                m.head.xRot -= 0.5F * w;
                m.rightFrontLeg.xRot = Mth.lerp(w, m.rightFrontLeg.xRot, -1.4F);
                m.tailRoot.yRot += Mth.sin(t * 0.8F) * 0.3F * w;
            }
            case GROOM -> {
                float lick = Mth.sin(age * 0.6F) * 0.15F;
                m.head.yRot = Mth.lerp(w, m.head.yRot, -1.0F);
                m.head.xRot = Mth.lerp(w, m.head.xRot, 0.65F + lick);
                m.rightFrontLeg.xRot -= 0.35F * w;
            }
        }
    }

    public static boolean applyToGunAndRenderMag(com.mojang.blaze3d.vertex.PoseStack poseStack,
                                                 com.kittytalents.client.renderer.KTBuffers buffer,
                                                 int packedLight, TalentedCat cat, float partialTicks) {
        ActiveClip ac = activeFor(cat);
        if (ac == null || (ac.clip != SkeletalClip.GUN_RECOIL && ac.clip != SkeletalClip.GUN_RELOAD)) {
            return false;
        }
        float t = Math.max(0.0F, (cat.level().getGameTime() - ac.startedAtTick) + partialTicks);
        float dur = Math.max(1.0F, ac.clip.durationTicks());
        float p = Mth.clamp(t / dur, 0.0F, 1.0F);
        float in = Mth.clamp(t / 2.0F, 0.0F, 1.0F);
        float out = Mth.clamp((dur - t) / 2.0F, 0.0F, 1.0F);
        float w = Math.min(in, out);
        w = w * w * (3.0F - 2.0F * w);

        if (ac.clip == SkeletalClip.GUN_RECOIL) {
            float kick = (1.0F - p) * w;
            poseStack.translate(0.0D, 0.0D, kick * 0.06D);
            poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(kick * 12.0F));
            return true;
        }
        // GUN_RELOAD: cant the gun aside with a rhythmic tilt pulse while reloading.
        float pulse = Mth.sin(p * (float) Math.PI * 3.0F) * 0.5F + 0.5F;
        poseStack.translate(0.0D, 0.02D * pulse * w, 0.0D);
        poseStack.rotate(com.mojang.math.Axis.ZP.rotationDegrees((26.0F + 10.0F * pulse) * w));
        poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees((-10.0F - 6.0F * pulse) * w));
        return true;
    }

    public static void clearAll() {
        ACTIVE.clear();
    }
}
