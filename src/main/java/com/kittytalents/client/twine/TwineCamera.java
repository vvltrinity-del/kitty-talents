package com.kittytalents.client.twine;

import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.client.event.ViewportEvent;
import com.kittytalents.loader.eventbus.api.EventPriority;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import com.kittytalents.loader.fml.common.Mod;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * The Twine camera: the view moves into the cat, and mouse look turns the cat instead of the player.
 * <p>
 * Mouse input still lands on the local player's rotation, so every frame the player's rotation is read as a delta,
 * added to the continuous (unwrapped) {@link #yaw} and clamped {@link #pitch}, and reset to (0, 0). Keeping the cat's
 * yRot and yRotO in step stops Camera.setup() spinning across -180/+180 or rubber-banding.
 * <p>
 * Yes, it is as stupid as it sounds: we let the mouse turn the wrong body, steal the angle and shove the body back, every
 * damn frame. Minecraft only ever turns the local player, and a second player to turn doesn't exist.
 */
@Mod.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class TwineCamera {
    private static float yaw = 0.0F;
    private static float pitch = 0.0F;
    private static boolean anglesInitialized = false;
    /** Where the sleeping body was at the last reset. */
    private static net.minecraft.world.phys.Vec3 bodyAt;
    private static boolean firstPersonCompatRegistered = false;

    private TwineCamera() {}

    static float yaw() {
        return yaw;
    }

    static float pitch() {
        return pitch;
    }

    static void reset() {
        anglesInitialized = false;
    }

    /** Points the camera at the cat (once per session takes the cat's angles as the start). */
    static void bind(Minecraft mc, TalentedCat cat) {
        if (!anglesInitialized) {
            yaw = cat.getYRot();
            pitch = Mth.clamp(cat.getXRot(), -89.0F, 89.0F);
            syncCatRotation(cat, yaw, pitch);
            anglesInitialized = true;
        }
        var view = TwineMorph.cameraFor(cat);
        if (mc.getCameraEntity() != view) mc.setCameraEntity(view);
    }

    /** With the animation, the view goes on in the direction the player was looking, instead of jumping to the cat's. */
    static void keepLooking(Minecraft mc, TalentedCat cat) {
        yaw = ClientTwineState.dormantYaw;
        pitch = Mth.clamp(ClientTwineState.dormantPitch, -89.0F, 89.0F);
        syncCatRotation(cat, yaw, pitch);
        anglesInitialized = true;
    }

    /** And the player comes out looking where the cat looked. */
    static void leaveLooking() {
        if (!anglesInitialized || !KittyTalentsClientConfig.isTwineAnimationOn()) return;
        ClientTwineState.dormantYaw = Mth.wrapDegrees(yaw);
        ClientTwineState.dormantPitch = pitch;
        ClientTwineState.dormantHeadYaw = ClientTwineState.dormantYaw;
        ClientTwineState.dormantBodyYaw = ClientTwineState.dormantYaw;
    }

    static void syncCatRotation(TalentedCat cat, float y, float p) {
        cat.setYRot(y);
        cat.yRotO = y;
        cat.setXRot(p);
        cat.xRotO = p;
        cat.setYHeadRot(y);
        cat.yHeadRotO = y;
        cat.setYBodyRot(y);
        cat.yBodyRotO = y;
    }

    /** The player's rotation is the mouse-delta accumulator: keep it at (0, 0) and the body facing where it was. */
    static void resetPlayerMouseBaseline(Minecraft mc) {
        if (mc.player == null) return;
        mc.player.setYRot(0.0F);
        mc.player.yRotO = 0.0F;
        mc.player.setXRot(0.0F);
        mc.player.xRotO = 0.0F;
        mc.player.yHeadRot = ClientTwineState.dormantHeadYaw;
        mc.player.yHeadRotO = ClientTwineState.dormantHeadYaw;
        mc.player.yBodyRot = ClientTwineState.dormantBodyYaw;
        mc.player.yBodyRotO = ClientTwineState.dormantBodyYaw;
        bodyAt = mc.player.position();
    }

    /**
     * True when the angle on the player can be the mouse's. Whoever moves the sleeping body turns it as well: a teleport
     * brings its own angle, and a boat turns its passenger every frame (the view span like a top).
     */
    private static boolean mouseTurned(Minecraft mc) {
        return !mc.player.isPassenger() && mc.player.position().equals(bodyAt);
    }

    /** Session over: camera back to the player, facing the way they faced before twining. */
    static void restorePlayerView(Minecraft mc) {
        anglesInitialized = false;
        if (mc.player == null) return;
        mc.setCameraEntity(mc.player);
        mc.player.setYRot(ClientTwineState.dormantYaw);
        mc.player.yRotO = ClientTwineState.dormantYaw;
        mc.player.setXRot(ClientTwineState.dormantPitch);
        mc.player.xRotO = ClientTwineState.dormantPitch;
        mc.player.yHeadRot = ClientTwineState.dormantHeadYaw;
        mc.player.yHeadRotO = ClientTwineState.dormantHeadYaw;
        mc.player.yBodyRot = ClientTwineState.dormantBodyYaw;
        mc.player.yBodyRotO = ClientTwineState.dormantBodyYaw;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientTwineState.isTwined() || mc.player == null) return;
        TalentedCat cat = ClientTwineState.activeCat(mc);
        if (cat == null) return;

        bind(mc, cat);
        float yawDelta = mc.player.getYRot();
        float pitchDelta = mc.player.getXRot();
        // Ignore anything that isn't a plausible mouse delta (e.g. a server packet setting an absolute angle).
        if (mouseTurned(mc) && Float.isFinite(yawDelta) && Float.isFinite(pitchDelta)
                && Math.abs(yawDelta) < 120.0F && Math.abs(pitchDelta) < 120.0F
                && (Math.abs(yawDelta) > 1.0E-5F || Math.abs(pitchDelta) > 1.0E-5F)) {
            yaw += yawDelta;
            pitch = Mth.clamp(pitch + pitchDelta, -89.0F, 89.0F);
        }
        syncCatRotation(cat, yaw, pitch);
        resetPlayerMouseBaseline(mc);

        // Asked after the camera is placed: seen from the front (F5 twice) it has already turned around to look back.
        boolean front = mc.options.getCameraType().isMirrored();
        event.setYaw(front ? yaw + 180.0F : yaw);
        event.setPitch(front ? -pitch : pitch);
        event.setRoll(0.0F);
    }

    /**
     * If FirstPersonModel (tr7zw.firstperson) is installed, register an ActivationHandler that turns off its body
     * offset and forced player render while twined.
     */
    static void registerFirstPersonModelGuard() {
        if (firstPersonCompatRegistered) return;
        firstPersonCompatRegistered = true;
        try {
            Class<?> apiClass = Class.forName("dev.tr7zw.firstperson.api.FirstPersonAPI");
            Class<?> handlerInterface = Class.forName("dev.tr7zw.firstperson.api.ActivationHandler");
            Object proxy = Proxy.newProxyInstance(handlerInterface.getClassLoader(), new Class<?>[]{handlerInterface},
                    (Object obj, Method method, Object[] args) -> "preventFirstperson".equals(method.getName()) && ClientTwineState.isTwined());
            Method registerMethod = apiClass.getMethod("registerPlayerHandler", Object.class);
            registerMethod.invoke(null, proxy);
        } catch (Throwable ignored) {
            // firstperson-forge not installed
        }
    }
}
