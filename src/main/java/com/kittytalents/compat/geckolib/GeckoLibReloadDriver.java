package com.kittytalents.compat.geckolib;

import software.bernie.geckolib.loading.math.MathValue;
import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full GeckoLib 4 skeletal animation driver for {@link TalentedCat} (loaded ONLY when `geckolib` is present).
 * Evaluates EVERY clip in `assets/kittytalents/animations/cat_reload_rig.animation.json` statelessly
 * directly from GeckoLib's {@link GeckoLibCache#getBakedAnimations()} using GeckoLib's native
 * {@link EasingType#lerpWithOverride(AnimationPoint, EasingType)} curves — guaranteeing instant,
 * exact switching between all 13 animations with zero stale controller state or cross-clip bleed!
 */
public final class GeckoLibReloadDriver {
    public static final String CLIP_RELOAD = "animation.cat_reload.tactical";

    private static final CatReloadAnimatable ANIMATABLE = new CatReloadAnimatable();
    private static final CatReloadGeoModel MODEL = new CatReloadGeoModel();
    private static final CatReloadMagRenderer MAG_RENDERER = new CatReloadMagRenderer(MODEL);
    private static final Map<Integer, EvaluatedFrame> FRAME_CACHE = new ConcurrentHashMap<>();

    private GeckoLibReloadDriver() {}

    public static void startClip(int entityId, String clipName) {
        // Clear any previous cached frame immediately so the very next render evaluates the new clip at t=0
        FRAME_CACHE.remove(entityId);
    }

    public static void clearEntity(int entityId) {
        FRAME_CACHE.remove(entityId);
    }

    /**
     * Statelessly samples the requested GeckoLib 4 {@link Animation} at exact {@code elapsedTicks}
     * using GeckoLib's own baked keyframe stacks and easing functions, caching the result for this frame.
     */
    public static boolean evaluateFrame(TalentedCat cat, String clipName, float elapsedTicks, float blendWeight, long frameId) {
        EvaluatedFrame existing = FRAME_CACHE.get(cat.getId());
        if (existing != null && existing.frameId == frameId && existing.clipName.equals(clipName)) {
            return true;
        }

        BakedAnimations bakedAnims = GeckoLibCache.getBakedAnimations().get(CatReloadGeoModel.ANIMATION);
        if (bakedAnims == null) return false;
        Animation anim = bakedAnims.getAnimation(clipName);
        if (anim == null) return false;

        double tick = Math.max(0.0D, Math.min(elapsedTicks, anim.length()));

        BonePose root = BonePose.ZERO;
        BonePose head = BonePose.ZERO;
        BonePose body = BonePose.ZERO;
        BonePose leftFront = BonePose.ZERO;
        BonePose rightFront = BonePose.ZERO;
        BonePose leftHind = BonePose.ZERO;
        BonePose rightHind = BonePose.ZERO;
        BonePose tailRoot = BonePose.ZERO;
        BonePose tail = BonePose.ZERO;
        BonePose tailTip = BonePose.ZERO;
        BonePose gun = BonePose.ZERO;
        BonePose magazine = BonePose.ZERO;

        for (BoneAnimation boneAnim : anim.boneAnimations()) {
            BonePose sampled = sampleBone(boneAnim, tick);
            switch (boneAnim.boneName()) {
                case "root" -> root = sampled;
                case "head" -> head = sampled;
                case "body" -> body = sampled;
                case "left_front_leg" -> leftFront = sampled;
                case "right_front_leg" -> rightFront = sampled;
                case "left_hind_leg" -> leftHind = sampled;
                case "right_hind_leg" -> rightHind = sampled;
                case "tail_root" -> tailRoot = sampled;
                case "tail" -> tail = sampled;
                case "tail_tip" -> tailTip = sampled;
                case "gun" -> gun = sampled;
                case "magazine" -> magazine = sampled;
                default -> {}
            }
        }

        FRAME_CACHE.put(cat.getId(), new EvaluatedFrame(
                frameId, clipName, blendWeight,
                root, head, body,
                leftFront, rightFront,
                leftHind, rightHind,
                tailRoot, tail, tailTip,
                gun, magazine
        ));

        if (FRAME_CACHE.size() > 256) {
            FRAME_CACHE.clear();
        }
        return true;
    }

    private static BonePose sampleBone(BoneAnimation boneAnim, double tick) {
        KeyframeStack<Keyframe<MathValue>> pos = boneAnim.positionKeyFrames();
        KeyframeStack<Keyframe<MathValue>> rot = boneAnim.rotationKeyFrames();
        KeyframeStack<Keyframe<MathValue>> scl = boneAnim.scaleKeyFrames();
        return new BonePose(
                sampleTrack(pos.xKeyframes(), tick, 0.0F),
                sampleTrack(pos.yKeyframes(), tick, 0.0F),
                sampleTrack(pos.zKeyframes(), tick, 0.0F),
                sampleTrack(rot.xKeyframes(), tick, 0.0F),
                sampleTrack(rot.yKeyframes(), tick, 0.0F),
                sampleTrack(rot.zKeyframes(), tick, 0.0F),
                sampleTrack(scl.xKeyframes(), tick, 1.0F),
                sampleTrack(scl.yKeyframes(), tick, 1.0F),
                sampleTrack(scl.zKeyframes(), tick, 1.0F)
        );
    }

    private static float sampleTrack(List<Keyframe<MathValue>> frames, double tick, float defaultVal) {
        if (frames == null || frames.isEmpty()) return defaultVal;
        double total = 0.0D;
        for (Keyframe<MathValue> kf : frames) {
            double len = kf.length();
            if (len <= 1.0E-6D) {
                if (tick <= total) {
                    return (float) kf.endValue().get();
                }
                continue;
            }
            if (tick <= total + len) {
                double localTick = Math.max(0.0D, tick - total);
                AnimationPoint pt = new AnimationPoint(kf, localTick, len,
                        kf.startValue().get(), kf.endValue().get());
                return (float) EasingType.lerpWithOverride(pt, null);
            }
            total += len;
        }
        return (float) frames.get(frames.size() - 1).endValue().get();
    }

    /**
     * Applies ONLY the `root` bone transform (used for aerial flips, rolls, pounce hops, and levitation hover)
     * in {@code RenderLivingEvent.Pre} so armor, collar, gun, sword, wings, and accessories move in locked sync.
     * Grounded animations leave `root` at zero, so this returns false and pushes nothing!
     */
    public static boolean applyRootToPoseStack(PoseStack pose, TalentedCat cat, float partialTick) {
        EvaluatedFrame frame = FRAME_CACHE.get(cat.getId());
        if (frame == null) return false;

        BonePose root = frame.root;
        float w = frame.weight;
        float px = root.posX * w;
        float py = root.posY * w;
        float pz = root.posZ * w;
        // NOTE: For full 360-degree flips/rolls (`emote_flip`, `emote_roll`), keep exact rotation without envelope shrinkage
        // so the flip/roll completes a crisp 360° smoothly from 0 -> 360!
        boolean isFlipOrRoll = "animation.cat.emote_flip".equals(frame.clipName)
                || "animation.cat.emote_roll".equals(frame.clipName);
        float rw = isFlipOrRoll ? 1.0F : w;
        float rx = -root.rotX * rw;
        float ry = -root.rotY * rw;
        float rz = root.rotZ * rw;

        boolean hasTrans = Math.abs(px) > 0.005F || Math.abs(py) > 0.005F || Math.abs(pz) > 0.005F;
        boolean hasRot = Math.abs(rx) > 0.001F || Math.abs(ry) > 0.001F || Math.abs(rz) > 0.001F;
        if (!hasTrans && !hasRot) return false;

        pose.pushPose();
        float bodyYawRad = (float) Math.toRadians(Mth.rotLerp(partialTick, cat.yBodyRotO, cat.yBodyRot));

        if (hasTrans) {
            float fwd = -pz / 16.0F;
            float side = px / 16.0F;
            float wx = -Mth.sin(bodyYawRad) * fwd + Mth.cos(bodyYawRad) * side;
            float wz = Mth.cos(bodyYawRad) * fwd + Mth.sin(bodyYawRad) * side;
            pose.translate(wx, py / 16.0F, wz);
        }

        if (hasRot) {
            float pivotY = 0.35F * cat.getCatScale() * cat.getAgeScale();
            pose.translate(0.0F, pivotY, 0.0F);
            pose.mulPose(Axis.YP.rotation(-bodyYawRad));
            if (Math.abs(ry) > 0.001F) pose.mulPose(Axis.YP.rotation(ry));
            if (Math.abs(rx) > 0.001F) pose.mulPose(Axis.XP.rotation(rx));
            if (Math.abs(rz) > 0.001F) pose.mulPose(Axis.ZP.rotation(rz));
            pose.mulPose(Axis.YP.rotation(bodyYawRad));
            pose.translate(0.0F, -pivotY, 0.0F);
        }
        return true;
    }

    /**
     * Applies every cached GeckoLib skeletal bone onto {@link KTCatModel}.
     * Respects sitting cats so sitting companions still animate head, paws, and tail cleanly without floor clipping!
     */
    public static boolean applyToCatModel(KTCatModel m, TalentedCat cat) {
        EvaluatedFrame f = FRAME_CACHE.get(cat.getId());
        if (f == null) return false;

        float w = f.weight;
        boolean sitting = cat.isInSittingPose();

        applyAdditive(f.head, m.head, w, !sitting);
        applyLegBone(f.leftFrontLeg, m.leftFrontLeg, w, !sitting);
        applyLegBone(f.rightFrontLeg, m.rightFrontLeg, w, !sitting);

        if (!sitting) {
            applyAdditive(f.body, m.body, w, true);
            applyLegBone(f.leftHindLeg, m.leftHindLeg, w, true);
            applyLegBone(f.rightHindLeg, m.rightHindLeg, w, true);
            applyAdditive(f.tailRoot, m.tailRoot, w, true);
        } else {
            applyAdditive(f.tailRoot, m.tailRoot, w, false);
        }

        applyAdditive(f.tail, m.tail, w, false);
        applyAdditive(f.tailTip, m.tailTip, w, false);
        if (m.tailB.visible) {
            applyAdditive(f.tail, m.tailB, w, false);
            applyAdditive(f.tailTip, m.tailBTip, w, false);
        }
        return true;
    }

    /**
     * Applies the cached GeckoLib `gun` bone transform inside {@code TalentedCatGunLayer}, and renders
     * the animated 3D tactical `magazine` bone during `animation.cat_reload.tactical`.
     */
    public static boolean applyToGunAndRenderMag(PoseStack poseStack, MultiBufferSource buffer,
                                                 int packedLight, TalentedCat cat) {
        EvaluatedFrame frame = FRAME_CACHE.get(cat.getId());
        if (frame == null) return false;

        float w = frame.weight;
        BonePose gun = frame.gun;

        boolean hasGunMove = Math.abs(gun.posX) > 0.001F || Math.abs(gun.posY) > 0.001F || Math.abs(gun.posZ) > 0.001F
                || Math.abs(gun.rotX) > 0.001F || Math.abs(gun.rotY) > 0.001F || Math.abs(gun.rotZ) > 0.001F;
        if (hasGunMove) {
            poseStack.translate((gun.posX / 16.0F) * w, (gun.posY / 16.0F) * w, (gun.posZ / 16.0F) * w);
            if (Math.abs(gun.rotZ * w) > 1.0E-4F) poseStack.mulPose(Axis.ZP.rotation(gun.rotZ * w));
            if (Math.abs(gun.rotY * w) > 1.0E-4F) poseStack.mulPose(Axis.YP.rotation(-gun.rotY * w));
            if (Math.abs(gun.rotX * w) > 1.0E-4F) poseStack.mulPose(Axis.XP.rotation(-gun.rotX * w));
        }

        if (CLIP_RELOAD.equals(frame.clipName)) {
            BonePose mag = frame.magazine;
            if (mag.scaleX > 0.02F || mag.scaleY > 0.02F || mag.scaleZ > 0.02F) {
                BakedGeoModel baked = MODEL.getBakedModel(MODEL.getModelResource(ANIMATABLE));
                if (baked != null) {
                    Optional<GeoBone> optMag = baked.getBone("magazine");
                    if (optMag.isPresent()) {
                        GeoBone magBone = optMag.get();
                        magBone.setPosX(mag.posX);
                        magBone.setPosY(mag.posY);
                        magBone.setPosZ(mag.posZ);
                        magBone.setRotX(mag.rotX);
                        magBone.setRotY(mag.rotY);
                        magBone.setRotZ(mag.rotZ);
                        magBone.setScaleX(mag.scaleX * w);
                        magBone.setScaleY(mag.scaleY * w);
                        magBone.setScaleZ(mag.scaleZ * w);
                        MAG_RENDERER.renderMagazineBone(poseStack, ANIMATABLE, magBone, buffer, packedLight);
                    }
                }
            }
        }
        return true;
    }

    private static void applyAdditive(BonePose b, ModelPart part, float w, boolean applyPosition) {
        part.xRot += -b.rotX * w;
        part.yRot += -b.rotY * w;
        part.zRot += b.rotZ * w;
        if (applyPosition) {
            part.x += b.posX * w;
            part.y -= b.posY * w;
            part.z += b.posZ * w;
        }
    }

    private static void applyLegBone(BonePose b, ModelPart part, float w, boolean applyPosition) {
        boolean hasRot = Math.abs(b.rotX) > 1.0E-4F || Math.abs(b.rotY) > 1.0E-4F || Math.abs(b.rotZ) > 1.0E-4F;
        if (hasRot) {
            part.xRot = part.xRot * (1.0F - w) + (-b.rotX * w);
            part.yRot = part.yRot * (1.0F - w) + (-b.rotY * w);
            part.zRot = part.zRot * (1.0F - w) + (b.rotZ * w);
        }
        if (applyPosition) {
            part.x += b.posX * w;
            part.y -= b.posY * w;
            part.z += b.posZ * w;
        }
    }

    private record BonePose(float posX, float posY, float posZ,
                            float rotX, float rotY, float rotZ,
                            float scaleX, float scaleY, float scaleZ) {
        static final BonePose ZERO = new BonePose(0, 0, 0, 0, 0, 0, 1, 1, 1);
    }

    private record EvaluatedFrame(
            long frameId,
            String clipName,
            float weight,
            BonePose root,
            BonePose head,
            BonePose body,
            BonePose leftFrontLeg,
            BonePose rightFrontLeg,
            BonePose leftHindLeg,
            BonePose rightHindLeg,
            BonePose tailRoot,
            BonePose tail,
            BonePose tailTip,
            BonePose gun,
            BonePose magazine
    ) {}
}
