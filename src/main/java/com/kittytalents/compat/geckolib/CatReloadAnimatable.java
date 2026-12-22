package com.kittytalents.compat.geckolib;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.RenderUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared GeckoLib 4 {@link GeoAnimatable} driving ALL per-cat skeletal animations
 * (reload, claw slashes, pounce leaps, gun recoil, pet kneading, ascension hover, emotes, dodge, cast, groom)
 * via {@link SingletonAnimatableInstanceCache} keyed by each cat's entity ID.
 */
public final class CatReloadAnimatable implements GeoAnimatable {
    public static final String CONTROLLER_NAME = "cat_skeletal_controller";

    private static final Map<String, RawAnimation> CLIP_CACHE = new ConcurrentHashMap<>();
    private static RawAnimation currentClip;

    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    public static RawAnimation clip(String animationName) {
        return CLIP_CACHE.computeIfAbsent(animationName, name -> RawAnimation.begin().thenPlay(name));
    }

    public static void setEvaluatingClip(String animationName) {
        currentClip = animationName != null ? clip(animationName) : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, CONTROLLER_NAME, 0, state -> {
            RawAnimation desired = currentClip;
            return desired != null ? state.setAndContinue(desired) : PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return RenderUtil.getCurrentTick();
    }
}
