package com.kittytalents.client.twine;

import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Twine animation: the player turns into light and streams into the cat, or bursts out of it and becomes themselves
 * again. Everyone nearby sees it ({@link TwineGhost}); the player's own camera also steps back to watch and then glides
 * into the cat's eyes, or back into theirs ({@link TwineLens}). Only looks: the session itself starts and ends at once.
 */
public final class TwineMorph {
    /** Ticks the player's own camera takes. */
    static final int CAMERA = 18;
    private static final int POP = 9;
    private static final double RANGE = 64.0D;
    private static final ParticleOptions VIOLET = dust(0xB388FF), PINK = dust(0xFF9AD5);

    private static final List<TwineGhost> GHOSTS = new ArrayList<>();
    /** Cat entity id -> ticks since a player went in or came out. */
    private static final Map<Integer, Integer> POPS = new HashMap<>();

    private static TwineLens lens;
    private static TalentedCat lensCat;
    private static boolean lensIn;
    private static int lensAge;
    private static Vec3 lensFrom;
    private static float lensFromHeight;

    private TwineMorph() {}

    // ------------------------------------------------------------------ start

    /** The server's list of Twined players changed: {@code before} and {@code now} are player -> cat. */
    public static void sessionsChanged(Map<UUID, UUID> before, Map<UUID, UUID> now) {
        now.forEach((player, cat) -> { if (!cat.equals(before.get(player))) begin(player, cat, true); });
        before.forEach((player, cat) -> { if (!now.containsKey(player)) begin(player, cat, false); });
    }

    private static void begin(UUID playerId, UUID catId, boolean in) {
        Minecraft mc = Minecraft.getInstance();
        GHOSTS.removeIf(g -> g.body.getUUID().equals(playerId) && vanish(g));
        if (!KittyTalentsClientConfig.isTwineAnimationOn() || mc.level == null || mc.player == null) return;
        if (mc.player.tickCount < 40) return; // just joined: those sessions are old news
        Player body = mc.level.getPlayerByUUID(playerId);
        TalentedCat cat = find(mc.level, catId);
        if (body == null || cat == null || !body.isAlive() || body.isSpectator()) return;
        if (cat.distanceToSqr(mc.player) > RANGE * RANGE || cat.distanceToSqr(body) > RANGE * RANGE) return;

        boolean own = body == mc.player;
        TwineGhost ghost = new TwineGhost(mc.level, body, cat, in, own && !in ? CAMERA : in ? TwineGhost.LIFT + TwineGhost.FLY_IN : TwineGhost.FLY_OUT);
        GHOSTS.add(ghost);
        mc.level.addPlayer(ghost.getId(), ghost);
        if (in) {
            ring(mc.level, body.position().add(0.0D, 0.1D, 0.0D), 0.7D);
        } else {
            POPS.put(cat.getId(), 0);
            burst(mc.level, ghost.heart(), own ? 8 : 14, false);
            sound(mc.level, cat, SoundEvents.CHICKEN_EGG, 0.8F, 0.8F);
        }
    }

    private static TalentedCat find(ClientLevel level, UUID id) {
        for (Entity e : level.entitiesForRendering()) if (e instanceof TalentedCat cat && cat.getUUID().equals(id)) return cat;
        return null;
    }

    private static boolean vanish(TwineGhost ghost) {
        ghost.discard();
        return true;
    }

    // ------------------------------------------------------------------ every tick

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear(mc);
            return;
        }
        POPS.replaceAll((id, age) -> age + 1);
        POPS.values().removeIf(age -> age >= POP);
        GHOSTS.removeIf(g -> (g.level() != mc.level || g.isRemoved() || g.age >= g.life) && vanish(g));
        for (TwineGhost g : GHOSTS) {
            g.step();
            trail(mc.level, g);
            if (g.age != g.flight()) continue;
            if (g.in) {
                POPS.put(g.catId(), 0);
                burst(mc.level, g.heart(), 12, true);
                sound(mc.level, g, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
            } else {
                if (g.body != mc.player) puff(mc.level, g.body.position()); // the player's own camera is about to fly through it
                else ring(mc.level, g.body.position().add(0.0D, 0.1D, 0.0D), 0.6D);
                sound(mc.level, g, SoundEvents.CHICKEN_EGG, 0.6F, 1.3F);
            }
        }
        if (lens != null) tickCamera(mc);
    }

    static void clear(Minecraft mc) {
        GHOSTS.forEach(TwineMorph::vanish);
        GHOSTS.clear();
        POPS.clear();
        endCamera(mc);
    }

    // ------------------------------------------------------------------ the player's own camera

    /** Starts the glide, if this player's animation is playing. {@code from}: the eyes it leaves. */
    static void startCamera(Minecraft mc, TalentedCat cat, boolean in, Vec3 from, float fromHeight) {
        if (mc.player == null || GHOSTS.stream().noneMatch(g -> g.body == mc.player && g.in == in)) return;
        if (lens != null) { // changed their mind on the way: go on from here
            from = lens.getEyePosition(1.0F);
            fromHeight = lens.getEyeHeight();
        }
        lens = new TwineLens(mc.level);
        lensCat = cat;
        lensIn = in;
        lensAge = 0;
        lensFrom = from;
        lensFromHeight = fromHeight;
        lens.moveEyes(from, fromHeight);
        lens.setOldPosAndRot();
        mc.setCameraEntity(lens);
    }

    /** True while the camera is on its way: neither in the player nor in the cat. */
    public static boolean cameraActive() {
        return lens != null;
    }

    /** What the camera should look through while Twined with {@code cat}. */
    static Entity cameraFor(TalentedCat cat) {
        return lens != null ? lens : cat;
    }

    private static void tickCamera(Minecraft mc) {
        if (mc.getCameraEntity() != lens || lens.level() != mc.level || !mc.player.isAlive() || lensCat.isRemoved() && lensIn) {
            endCamera(mc);
            return;
        }
        if (++lensAge >= CAMERA) {
            endCamera(mc);
            return;
        }
        Entity goal = lensIn ? lensCat : mc.player;
        Vec3 eyes = goal.position().add(0.0D, goal.getEyeHeight(), 0.0D);
        float t = lensAge / (float) CAMERA;
        // Step back behind the body (where it lies or where it lands), watch, then glide in.
        Vec3 back = stepBack(mc, lensIn ? lensFrom : eyes);
        float out = TwineGhost.smooth(t / 0.35F), into = TwineGhost.smooth((t - 0.5F) / 0.5F);
        Vec3 at = lensFrom.lerp(back, out).lerp(eyes, into);
        lens.moveEyes(at, Mth.lerp(TwineGhost.smooth((t - 0.4F) / 0.4F), lensFromHeight, goal.getEyeHeight()));
    }

    private static Vec3 stepBack(Minecraft mc, Vec3 eyes) {
        if (!mc.options.getCameraType().isFirstPerson()) return eyes; // already behind
        float yaw = ClientTwineState.isTwined() ? TwineCamera.yaw() : mc.player.getYRot();
        Vec3 to = eyes.subtract(Vec3.directionFromRotation(0.0F, yaw).scale(3.0D)).add(0.0D, 0.7D, 0.0D);
        HitResult hit = mc.level.clip(new ClipContext(eyes, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? to : eyes.lerp(hit.getLocation(), 0.8D);
    }

    private static void endCamera(Minecraft mc) {
        if (lens == null) return;
        boolean ours = mc.getCameraEntity() == lens;
        TalentedCat cat = ClientTwineState.activeCat(mc);
        lens = null;
        lensCat = null;
        if (ours && mc.player != null) mc.setCameraEntity(cat != null ? cat : mc.player);
    }

    // ------------------------------------------------------------------ drawing

    /** The sleeping body's hand and item have no place in the cat's view. */
    public static boolean hidesHand() {
        return cameraActive() || ClientTwineState.isTwined();
    }

    /** True while a copy of this player is flying: the body itself is not drawn. */
    public static boolean hides(UUID player) {
        for (TwineGhost g : GHOSTS) if (g.body.getUUID().equals(player)) return true;
        return false;
    }

    /** True when the camera is inside this entity's head, whose inside nobody wants to see. */
    public static boolean cameraInside(Entity e, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.getCameraType().isFirstPerson()) return false;
        if (lens == null) return e instanceof TwineGhost g && g.body == mc.player && mc.getCameraEntity() == mc.player;
        double reach = e instanceof TalentedCat ? Math.max(0.45D, e.getBbWidth() * 0.7D) : 0.9D;
        Vec3 eyes = e.getPosition(partialTick).add(0.0D, e.getEyeHeight(), 0.0D);
        return lens.getEyePosition(partialTick).distanceToSqr(eyes) < reach * reach;
    }

    /** The cat's little "pop" when a player goes in or comes out: x/z and y, or null. */
    @javax.annotation.Nullable
    public static float[] pop(Entity cat, float partialTick) {
        Integer age = POPS.isEmpty() ? null : POPS.get(cat.getId());
        if (age == null) return null;
        float t = Mth.clamp((age + partialTick) / POP, 0.0F, 1.0F);
        float wave = (float) Math.sin(t * Math.PI * 2.5D) * (1.0F - t);
        return new float[]{1.0F + 0.30F * wave, 1.0F + 0.18F * wave - 0.22F * (float) Math.sin(t * Math.PI) * (1.0F - t)};
    }

    // ------------------------------------------------------------------ sparkles

    private static ParticleOptions dust(int rgb) {
        return new DustParticleOptions(new org.joml.Vector3f((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F), 1.0F);
    }

    private static void trail(ClientLevel level, TwineGhost g) {
        // At the end the player's own camera flies right through: no sparkles in its eyes.
        boolean own = g.body == Minecraft.getInstance().player;
        if (g.age > g.flight() - (own ? 4 : 0)) return;
        float size = g.size(0.0F)[1];
        var r = level.random;
        for (int i = 0; i < 5; i++) {
            double w = 0.15D + 0.35D * size;
            level.addParticle(i % 2 == 0 ? VIOLET : PINK, g.getX() + (r.nextDouble() - 0.5D) * 2 * w, g.getY() + r.nextDouble() * 1.8D * size + 0.05D,
                    g.getZ() + (r.nextDouble() - 0.5D) * 2 * w, 0.0D, 0.0D, 0.0D);
        }
        double a = g.age * 0.9D, w = 0.25D + 0.45D * size;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, g.getX() + Math.cos(a) * w, g.getY() + 0.9D * size, g.getZ() + Math.sin(a) * w, 0.0D, 0.02D, 0.0D);
    }

    private static void ring(ClientLevel level, Vec3 at, double radius) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0D;
            level.addParticle(i % 2 == 0 ? VIOLET : PINK, at.x + Math.cos(a) * radius, at.y, at.z + Math.sin(a) * radius, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void burst(ClientLevel level, Vec3 at, int count, boolean hearts) {
        var r = level.random;
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2.0D / count, up = 0.03D + r.nextDouble() * 0.08D;
            // Sparks, not end rods: those hang in front of the camera for seconds.
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, Math.cos(a) * 1.2D, up * 8.0D, Math.sin(a) * 1.2D);
            if (!hearts) level.addParticle(ParticleTypes.POOF, at.x, at.y, at.z, Math.cos(a) * 0.09D, up, Math.sin(a) * 0.09D);
        }
        if (hearts) for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.HEART, at.x + (r.nextDouble() - 0.5D) * 0.7D, at.y + 0.4D, at.z + (r.nextDouble() - 0.5D) * 0.7D, 0.0D, 0.05D, 0.0D);
        }
    }

    private static void puff(ClientLevel level, Vec3 feet) {
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI / 7.0D;
            level.addParticle(ParticleTypes.POOF, feet.x + Math.cos(a) * 0.3D, feet.y + 0.1D, feet.z + Math.sin(a) * 0.3D, Math.cos(a) * 0.08D, 0.02D, Math.sin(a) * 0.08D);
        }
        ring(level, feet.add(0.0D, 0.1D, 0.0D), 0.6D);
    }

    private static void sound(ClientLevel level, Entity at, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }
}
