package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.compat.geckolib.GeckoLibReloadDriver;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.kittytalents.loader.bus.api.SubscribeEvent;
import com.kittytalents.loader.fml.ModList;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Safe client facade for ALL GeckoLib 4 skeletal cat animations (zero hard dependency on GeckoLib!).
 * Drives reload, claw lunge, pounce leap, gun recoil, pet kneading, ascension hover, all 4 synced emotes,
 * plus built-in dodge / ability cast / groom moves using the cat's actual limbs, head, body, and tail
 * instead of whole-body PoseStack squashing.
 */
public final class GeckoLibReloadBridge {
    public enum SkeletalClip {
        GUN_RELOAD("animation.cat_reload.tactical", 30, 80),
        CLAW_LUNGE("animation.cat.claw_lunge", 11, 50),
        POUNCE_LEAP("animation.cat.pounce_leap", 15, 60),
        GUN_RECOIL("animation.cat.gun_recoil", 7, 45),
        PET_BOUNCE("animation.cat.pet_bounce", 19, 40),
        ASCEND_LEVITATE("animation.cat.ascend_levitate", 52, 95),
        EMOTE_SALUTE("animation.cat.emote_salute", 34, 90),
        EMOTE_FLIP("animation.cat.emote_flip", 25, 90),
        EMOTE_ROLL("animation.cat.emote_roll", 30, 90),
        EMOTE_CROUCH("animation.cat.emote_crouch", 36, 90),
        DODGE("animation.cat.dodge", 9, 55),
        ABILITY_CAST("animation.cat.ability_cast", 15, 65),
        GROOM("animation.cat.groom", 64, 20);

        public final String clipName;
        public final int durationTicks;
        public final int priority;

        SkeletalClip(String clipName, int durationTicks, int priority) {
            this.clipName = clipName;
            this.durationTicks = durationTicks;
            this.priority = priority;
        }

        public static SkeletalClip fromEventType(CinematicEventType type) {
            if (type == null) return null;
            return switch (type) {
                case ANIM_GUN_RELOAD -> GUN_RELOAD;
                case ANIM_CLAW_LUNGE -> CLAW_LUNGE;
                case ANIM_POUNCE_LEAP -> POUNCE_LEAP;
                case ANIM_GUN_RECOIL -> GUN_RECOIL;
                case ANIM_PET_BOUNCE -> PET_BOUNCE;
                case ANIM_ASCEND_LEVITATE -> ASCEND_LEVITATE;
                case ANIM_EMOTE_SALUTE -> EMOTE_SALUTE;
                case ANIM_EMOTE_FLIP -> EMOTE_FLIP;
                case ANIM_EMOTE_ROLL -> EMOTE_ROLL;
                case ANIM_EMOTE_CROUCH -> EMOTE_CROUCH;
                default -> null;
            };
        }

        public static SkeletalClip fromEntityAnim(byte animType) {
            return switch (animType) {
                case TalentedCat.ANIM_POUNCE -> POUNCE_LEAP;
                case TalentedCat.ANIM_DODGE -> DODGE;
                case TalentedCat.ANIM_CAST -> ABILITY_CAST;
                case TalentedCat.ANIM_GROOM -> GROOM;
                default -> null;
            };
        }
    }

    public static final int RELOAD_DURATION_TICKS = SkeletalClip.GUN_RELOAD.durationTicks;

    private static final Map<Integer, AnimSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> LAST_ENTITY_ANIM_START = new ConcurrentHashMap<>();
    private static final Map<Integer, Boolean> WAS_ON_GROUND = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> LAND_ABSORB_TICKS = new ConcurrentHashMap<>();
    private static long renderFrameCounter = 0L;
    private static Boolean geckoLoaded;

    private GeckoLibReloadBridge() {}

    public static boolean isGeckoLibLoaded() {
        if (geckoLoaded == null) {
            geckoLoaded = ModList.get().isLoaded("geckolib");
        }
        return geckoLoaded;
    }

    public static void triggerReload(int entityId, boolean forcePreview) {
        triggerClip(entityId, SkeletalClip.GUN_RELOAD, forcePreview);
    }

    public static void triggerEvent(int entityId, CinematicEventType type, boolean forcePreview) {
        SkeletalClip clip = SkeletalClip.fromEventType(type);
        if (clip == null) return;
        // Emotes & previews bypass the toggle; every other clip (reload included) obeys Cat Animations, default OFF.
        // With it OFF the gun layer falls back to the pre-6.0 recoil kick and reload roll.
        boolean allowed = forcePreview || KittyTalentsClientConfig.areCatAnimationsOn();
        if (!allowed) return;
        triggerClip(entityId, clip, forcePreview);
    }

    public static void triggerClip(int entityId, SkeletalClip clip, boolean forcePreview) {
        if (entityId < 0 || clip == null) return;
        AnimSession existing = SESSIONS.get(entityId);
        if (!forcePreview && existing != null) {
            // Avoid interrupting a higher-priority move (e.g. don't cancel reload/ascension/emote with a minor hit)
            if (existing.clip.priority > clip.priority && existing.age < existing.duration - 2) {
                return;
            }
            // Avoid mid-reload stutter if repeated reload ticks arrive before cycle nears end
            if (existing.clip == SkeletalClip.GUN_RELOAD && clip == SkeletalClip.GUN_RELOAD
                    && existing.age < existing.duration - 4) {
                return;
            }
        }
        SESSIONS.put(entityId, new AnimSession(clip, 0, clip.durationTicks, forcePreview));
        if (isGeckoLibLoaded()) {
            GeckoLibReloadDriver.startClip(entityId, clip.clipName);
        }
    }

    public static boolean hasActiveGunPose(TalentedCat cat) {
        if (cat == null) return false;
        AnimSession s = SESSIONS.get(cat.getId());
        if (s != null && (s.clip == SkeletalClip.GUN_RELOAD || s.clip == SkeletalClip.GUN_RECOIL)) {
            return true;
        }
        return cat.hasEquippedGun() && TacZCompat.isReloading(cat);
    }

    public static boolean isReloadAnimating(TalentedCat cat) {
        return hasActiveGunPose(cat);
    }

    /** True if GeckoLib is actively handling this cat's built-in one-shot (so CatAnimator skips its legacy override). */
    public static boolean isHandlingOneShot(TalentedCat cat) {
        if (cat == null || !isGeckoLibLoaded()) return false;
        AnimSession s = SESSIONS.get(cat.getId());
        return s != null;
    }

    @SubscribeEvent
    public static void onClientTick(com.kittytalents.loader.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        Iterator<Map.Entry<Integer, AnimSession>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, AnimSession> entry = it.next();
            int id = entry.getKey();
            AnimSession session = entry.getValue();

            if (mc.level != null) {
                Entity entity = mc.level.getEntity(id);
                if (entity instanceof TalentedCat cat && cat.isAlive()) {
                    if (session.clip == SkeletalClip.GUN_RELOAD) {
                        emitReloadBeatFx(mc, cat, session.age, session.forcePreview);
                    }
                } else {
                    it.remove();
                    if (isGeckoLibLoaded()) GeckoLibReloadDriver.clearEntity(id);
                    continue;
                }
            }

            session.age++;
            if (session.age >= session.duration) {
                it.remove();
                if (isGeckoLibLoaded()) GeckoLibReloadDriver.clearEntity(id);
            }
        }

        Iterator<Map.Entry<Integer, Integer>> landIt = LAND_ABSORB_TICKS.entrySet().iterator();
        while (landIt.hasNext()) {
            Map.Entry<Integer, Integer> e = landIt.next();
            int next = e.getValue() - 1;
            if (next <= 0) landIt.remove();
            else e.setValue(next);
        }

        if (WAS_ON_GROUND.size() > 512) WAS_ON_GROUND.clear();
        if (LAST_ENTITY_ANIM_START.size() > 512) LAST_ENTITY_ANIM_START.clear();
    }

    /**
     * Called from {@link CatAnimationRenderer#onRenderPre}: evaluates the active GeckoLib clip once for this frame
     * and applies ONLY its `root` bone transform (for aerial flips, rolls, pounce hops, levitation hover) around
     * the cat's center of mass so armor, collar, gun, sword, wings, and accessories stay 100% locked together.
     * Returns true iff a pose was pushed onto {@code poseStack}.
     */
    public static boolean evaluateAndApplyRoot(PoseStack poseStack, TalentedCat cat, float partialTick) {
        if (cat == null || cat.isIncapacitated() || cat.isLying()) return false;

        AnimSession session = resolveSession(cat);
        if (session == null) return false;

        float elapsed = session.age + partialTick;
        float blend = computeEnvelope(elapsed, session.duration, session.clip);
        if (blend <= 0.001F) return false;

        renderFrameCounter++;
        if (isGeckoLibLoaded()) {
            if (GeckoLibReloadDriver.evaluateFrame(cat, session.clip.clipName, elapsed, blend, renderFrameCounter)) {
                return GeckoLibReloadDriver.applyRootToPoseStack(poseStack, cat, partialTick);
            }
        }
        return false;
    }

    /**
     * Called from {@link com.kittytalents.client.anim.CatAnimator#animate}: applies the evaluated GeckoLib
     * skeletal limb/head/body/tail poses onto {@link KTCatModel}, plus subtle skeletal-only passive polish
     * (chest breathing, airborne paw reach, soft landing flex) when Cat Animations are enabled.
     */
    public static void applyToCatModel(KTCatModel model, TalentedCat cat, float ageInTicks) {
        if (cat == null || cat.isIncapacitated() || cat.isLying()) return;

        // 1) Subtle skeletal-only passive polish when Cat Animations are ON (no whole-body box squashing!)
        if (KittyTalentsClientConfig.areCatAnimationsOn()) {
            applySkeletalPassiveMotion(model, cat, ageInTicks);
        }

        // 2) Active GeckoLib 4 skeletal animation clip (reload, combat, emotes, pounce, dodge, cast, groom)
        AnimSession session = resolveSession(cat);
        if (session == null) return;

        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float elapsed = session.age + partialTick;
        float blend = computeEnvelope(elapsed, session.duration, session.clip);
        if (blend <= 0.001F) return;

        if (isGeckoLibLoaded()) {
            // Ensure evaluated even in GUI previews where RenderLivingEvent.Pre doesn't fire
            if (GeckoLibReloadDriver.evaluateFrame(cat, session.clip.clipName, elapsed, blend, renderFrameCounter)) {
                if (GeckoLibReloadDriver.applyToCatModel(model, cat)) {
                    return;
                }
            }
        }

        // Clean skeletal limb fallback if GeckoLib is not installed
        applyNoGeckoFallback(model, session, elapsed, blend);
    }

    /**
     * Called from {@link com.kittytalents.client.renderer.TalentedCatGunLayer}: applies smooth GeckoLib `gun`
     * bone movement (reload cant/bolt-rack or recoil kick) and renders the 3D animated magazine during reload.
     * Returns true if it posed the gun; false means the caller should apply its own recoil / reload pose.
     */
    public static boolean applyToGunAndRenderMag(PoseStack poseStack, MultiBufferSource buffer,
                                                 int packedLight, TalentedCat cat, float partialTicks) {
        AnimSession session = SESSIONS.get(cat.getId());
        if (session == null) return false;
        if (session.clip != SkeletalClip.GUN_RELOAD && session.clip != SkeletalClip.GUN_RECOIL) return false;

        if (isGeckoLibLoaded()) {
            if (GeckoLibReloadDriver.applyToGunAndRenderMag(poseStack, buffer, packedLight, cat)) {
                return true;
            }
        }

        if (session.clip == SkeletalClip.GUN_RELOAD) {
            float p = Mth.clamp((session.age + partialTicks) / (float) session.duration, 0.0F, 1.0F);
            float env = computeEnvelope(session.age + partialTicks, session.duration, session.clip);
            float rollDeg = p < 0.72F ? 32.0F * env : -14.0F * env;
            poseStack.mulPose(Axis.ZP.rotationDegrees(rollDeg));
            return true;
        }
        // GUN_RECOIL without GeckoLib: no clip to sample, so let the gun layer play its recoil kick.
        return false;
    }

    private static AnimSession resolveSession(TalentedCat cat) {
        int id = cat.getId();
        AnimSession session = SESSIONS.get(id);

        // Everything below starts new clips on its own, so it only runs with Cat Animations ON (default OFF).
        if (!KittyTalentsClientConfig.areCatAnimationsOn()) return session;

        // Auto-start GeckoLib reload if TaCZ reload flag is observed before network packet arrives
        if (session == null && cat.hasEquippedGun() && TacZCompat.isReloading(cat)) {
            triggerClip(id, SkeletalClip.GUN_RELOAD, false);
            session = SESSIONS.get(id);
        }

        // Upgrade built-in entity one-shots (pounce, dodge, cast, groom) to full GeckoLib skeletal clips!
        if (isGeckoLibLoaded()) {
            byte entityAnim = cat.getAnimType();
            SkeletalClip entityClip = SkeletalClip.fromEntityAnim(entityAnim);
            if (entityClip != null) {
                int startTick = cat.getAnimStartTick();
                Integer seenStart = LAST_ENTITY_ANIM_START.get(id);
                if (seenStart == null || seenStart != startTick) {
                    if (cat.tickCount - startTick <= 4) {
                        LAST_ENTITY_ANIM_START.put(id, startTick);
                        triggerClip(id, entityClip, false);
                        session = SESSIONS.get(id);
                    }
                }
            }
        }
        return session;
    }

    /**
     * Subtle bone-only organic motion when Cat Animations are enabled (ZERO whole-body box distortion!):
     * gentle breathing chest rise, airborne paw reach & tail stream, and soft four-leg landing flex.
     */
    private static void applySkeletalPassiveMotion(KTCatModel m, TalentedCat cat, float ageInTicks) {
        int id = cat.getId();
        boolean onGround = cat.onGround();
        Boolean prevGround = WAS_ON_GROUND.put(id, onGround);
        if (prevGround != null && !prevGround && onGround && !cat.isInSittingPose()) {
            LAND_ABSORB_TICKS.put(id, 6);
        }

        // Gentle breathing chest/head bob
        float breath = Mth.sin(ageInTicks * 0.14F + (id & 15));
        m.body.y += breath * 0.14F;
        m.head.y += breath * 0.10F;

        if (!cat.isInSittingPose() && !onGround && !cat.isPassenger()) {
            // Natural feline mid-air reach: front paws reach slightly forward, hind legs trail back, tail levels
            Vec3 vel = cat.getDeltaMovement();
            float vy = (float) Mth.clamp(vel.y, -0.6D, 0.6D);
            m.leftFrontLeg.xRot = Mth.lerp(0.65F, m.leftFrontLeg.xRot, -0.85F - vy * 0.45F);
            m.rightFrontLeg.xRot = Mth.lerp(0.65F, m.rightFrontLeg.xRot, -0.85F - vy * 0.45F);
            m.leftHindLeg.xRot = Mth.lerp(0.65F, m.leftHindLeg.xRot, 0.72F + vy * 0.35F);
            m.rightHindLeg.xRot = Mth.lerp(0.65F, m.rightHindLeg.xRot, 0.72F + vy * 0.35F);
            m.tail.xRot = Mth.lerp(0.5F, m.tail.xRot, 1.35F);
            m.tailTip.xRot = Mth.lerp(0.5F, m.tailTip.xRot, 0.15F);
        }

        // Soft knee-dip shock absorption on landing
        Integer landTicks = LAND_ABSORB_TICKS.get(id);
        if (landTicks != null && landTicks > 0 && !cat.isInSittingPose()) {
            float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            float lf = Mth.clamp((landTicks - pt) / 6.0F, 0.0F, 1.0F);
            float dip = Mth.sin(lf * (float) Math.PI);
            m.body.y += dip * 0.85F;
            m.head.y += dip * 0.90F;
            m.leftFrontLeg.xRot -= dip * 0.25F;
            m.rightFrontLeg.xRot -= dip * 0.25F;
            m.leftHindLeg.xRot += dip * 0.28F;
            m.rightHindLeg.xRot += dip * 0.28F;
        }
    }

    private static void applyNoGeckoFallback(KTCatModel m, AnimSession s, float elapsed, float blend) {
        float p = Mth.clamp(elapsed / (float) s.duration, 0.0F, 1.0F);
        switch (s.clip) {
            case GUN_RELOAD -> {
                m.head.xRot += Mth.sin(p * (float) Math.PI) * 0.24F * blend;
                m.head.zRot += Mth.sin(p * (float) Math.PI * 1.4F) * 0.30F * blend;
                float rPaw = p < 0.72F ? -1.35F * Mth.sin((p / 0.72F) * (float) Math.PI) : -0.35F;
                float lPaw = p < 0.65F ? -0.75F : -1.30F * Mth.sin(((p - 0.65F) / 0.35F) * (float) Math.PI);
                m.rightFrontLeg.xRot = Mth.lerp(blend, m.rightFrontLeg.xRot, rPaw);
                m.leftFrontLeg.xRot = Mth.lerp(blend, m.leftFrontLeg.xRot, lPaw);
            }
            case CLAW_LUNGE -> {
                float slash = Mth.sin(p * (float) Math.PI);
                m.rightFrontLeg.xRot = Mth.lerp(blend, m.rightFrontLeg.xRot, -1.6F * slash);
                m.head.yRot += Mth.sin(p * (float) Math.PI * 2.0F) * 0.35F * blend;
            }
            case EMOTE_SALUTE -> {
                m.rightFrontLeg.xRot = Mth.lerp(blend, m.rightFrontLeg.xRot, -2.2F);
                m.rightFrontLeg.zRot = Mth.lerp(blend, m.rightFrontLeg.zRot, 0.45F);
                m.head.xRot -= 0.20F * blend;
            }
            case PET_BOUNCE -> {
                float knead = Mth.sin(p * (float) Math.PI * 3.0F);
                m.rightFrontLeg.xRot = Mth.lerp(blend, m.rightFrontLeg.xRot, Math.min(0.0F, -0.75F * knead));
                m.leftFrontLeg.xRot = Mth.lerp(blend, m.leftFrontLeg.xRot, Math.min(0.0F, 0.75F * knead));
                m.head.zRot += Mth.sin(p * (float) Math.PI * 2.0F) * 0.28F * blend;
            }
            default -> {
                float env = Mth.sin(p * (float) Math.PI);
                m.leftFrontLeg.xRot = Mth.lerp(blend, m.leftFrontLeg.xRot, -0.9F * env);
                m.rightFrontLeg.xRot = Mth.lerp(blend, m.rightFrontLeg.xRot, -0.9F * env);
            }
        }
    }

    private static float computeEnvelope(float elapsed, int duration, SkeletalClip clip) {
        // Snappy combat moves ramp in over 1.5 ticks; longer emotes/reloads blend cleanly over 3 ticks
        float fadeIn = (clip == SkeletalClip.GUN_RECOIL || clip == SkeletalClip.CLAW_LUNGE || clip == SkeletalClip.DODGE)
                ? 1.5F : 3.0F;
        float fadeOut = (clip == SkeletalClip.GUN_RECOIL || clip == SkeletalClip.DODGE) ? 2.0F : 3.5F;
        float in = Mth.clamp(elapsed / fadeIn, 0.0F, 1.0F);
        float out = Mth.clamp((duration - elapsed) / fadeOut, 0.0F, 1.0F);
        float w = Math.min(in, out);
        return w * w * (3.0F - 2.0F * w);
    }

    private static void emitReloadBeatFx(Minecraft mc, TalentedCat cat, int age, boolean forcePreview) {
        boolean soundOn = KittyTalentsClientConfig.areSoundCuesOn() || forcePreview;
        double yawRad = Math.toRadians(cat.yBodyRot);
        double forwardX = -Math.sin(yawRad) * 0.42D;
        double forwardZ = Math.cos(yawRad) * 0.42D;
        double baseY = cat.getY() + 0.42D;

        if (age == 6) {
            mc.level.addParticle(ParticleTypes.SMOKE, cat.getX() + forwardX, baseY - 0.05D, cat.getZ() + forwardZ, 0.0D, -0.02D, 0.0D);
            if (soundOn) playLocal(mc, cat, SoundEvents.IRON_TRAPDOOR_OPEN, 0.28F, 1.85F);
        } else if (age == 18) {
            mc.level.addParticle(ParticleTypes.CRIT, cat.getX() + forwardX, baseY + 0.04D, cat.getZ() + forwardZ, 0.0D, 0.06D, 0.0D);
            if (soundOn) playLocal(mc, cat, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.36F, 1.50F);
        } else if (age == 24) {
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, cat.getX() + forwardX, baseY + 0.12D, cat.getZ() + forwardZ, 0.0D, 0.05D, 0.0D);
            if (soundOn) playLocal(mc, cat, SoundEvents.LEVER_CLICK, 0.32F, 1.75F);
        }
    }

    /**
     * Plays a sound at the cat for this client only. {@code Entity.playSound} on the client passes a null player,
     * which ClientLevel ignores, so it would be silent.
     */
    private static void playLocal(Minecraft mc, TalentedCat cat, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (mc.level == null) return;
        mc.level.playLocalSound(cat.getX(), cat.getY(), cat.getZ(), sound, cat.getSoundSource(), volume, pitch, false);
    }

    private static final class AnimSession {
        final SkeletalClip clip;
        int age;
        final int duration;
        final boolean forcePreview;

        AnimSession(SkeletalClip clip, int age, int duration, boolean forcePreview) {
            this.clip = clip;
            this.age = age;
            this.duration = duration;
            this.forcePreview = forcePreview;
        }
    }
}
