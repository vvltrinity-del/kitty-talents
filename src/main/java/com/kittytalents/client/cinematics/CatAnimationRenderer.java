package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.loader.neoforge.client.event.RenderLivingEvent;
import com.kittytalents.loader.bus.api.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Routes all cat animation pulses into {@link GeckoLibReloadBridge} (so every move animates the cat's
 * actual limbs, head, body, tail, gun, and 3D magazine via GeckoLib 4 instead of squashing the whole entity)
 * and applies ONLY the GeckoLib `root` bone during intentional flips, rolls, pounce hops, and levitation hovers.
 */
public final class CatAnimationRenderer {
    private static final ThreadLocal<Deque<Boolean>> POSE_PUSHED = ThreadLocal.withInitial(ArrayDeque::new);

    private CatAnimationRenderer() {}

    public static void triggerPulse(int entityId, CinematicEventType type, float power) {
        triggerPulse(entityId, type, power, false);
    }

    public static void triggerPulse(int entityId, CinematicEventType type, float power, boolean forcePreview) {
        GeckoLibReloadBridge.triggerEvent(entityId, type, forcePreview);
    }

    @SubscribeEvent
    public static void onRenderPre(RenderLivingEvent.Pre event) {
        if (!(event.getEntity() instanceof TalentedCat cat)) return;
        boolean pushed = GeckoLibReloadBridge.evaluateAndApplyRoot(
                event.getPoseStack(), cat, event.getPartialTick());
        POSE_PUSHED.get().push(pushed);
    }

    @SubscribeEvent
    public static void onRenderPost(RenderLivingEvent.Post event) {
        if (!(event.getEntity() instanceof TalentedCat)) return;
        Deque<Boolean> stack = POSE_PUSHED.get();
        if (!stack.isEmpty() && Boolean.TRUE.equals(stack.pop())) {
            event.getPoseStack().popPose();
        }
    }
}
