package com.kittytalents.entity;

import com.kittytalents.KittyTalents;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketSyncTwine;
import com.kittytalents.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side Twine state: which player is twined with which cat, and the player's dormant body.
 * <p>
 * Every way a session can end goes through {@link #endForPlayer} or {@link #endForCat}, and both always restore the
 * player's body (visibility, invulnerability, gravity, physics). The original body flags are also written into the
 * player's persistent data, so a crash or a missed logout can't leave a player invisible and invulnerable for good:
 * {@link #restoreOnLogin} puts them back the next time the player joins.
 * <p>
 * Edge cases and where they are handled:
 * <ul>
 *   <li>player logs out, dies or changes dimension: ForgeEvents → {@link #endForPlayer}</li>
 *   <li>cat dies: TalentedCat#die → {@link #endForCat}</li>
 *   <li>cat is removed (killed, discarded, chunk unload, dimension change, habitat): TalentedCat#remove → {@link #endForCat}</li>
 *   <li>cat or player goes missing / incapacitated / different level: TalentedCat#tick and ForgeEvents#onPlayerTick</li>
 *   <li>server stops: {@link #clearAll} (after every player has logged out)</li>
 * </ul>
 * Twine moves (dodge, synergy, traversal) are in {@link TwineMoves}.
 * <p>
 * God dang, this took for fucking ever. The plan was "look through the cat". What we got: a camera that swung by itself, a
 * body that suffocated, drowned and got kicked for flying, a cat that bounced up its own fall until the server gave up, and
 * water you couldn't see. Minecraft believes with all its heart that a player is one body in one place, and every line in
 * here is an argument with it. Before you simplify anything: it was simple once. It didn't work.
 */
public final class TwineManager {
    /** Player-data key holding the body flags to restore; present only while a session is (or was) active. */
    public static final String BODY_TAG = "kittytalents_twine_body";

    private static final Map<UUID, UUID> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> REVERSE_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> DORMANT_POSITIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, DormantBodyState> DORMANT_BODY_STATES = new ConcurrentHashMap<>();

    private TwineManager() {}

    // ------------------------------------------------------------------ queries

    public static boolean isPlayerTwined(UUID player) {
        return SESSIONS.containsKey(player);
    }

    @Nullable
    public static UUID getCatOf(UUID player) {
        return SESSIONS.get(player);
    }

    @Nullable
    public static UUID getPlayerOf(UUID cat) {
        return REVERSE_SESSIONS.get(cat);
    }

    @Nullable
    public static Vec3 getDormantPosition(UUID player) {
        return DORMANT_POSITIONS.get(player);
    }

    /** True while the player's body flags are overridden by Twine. For GameTests. */
    public static boolean isBodyHidden(UUID player) {
        return DORMANT_BODY_STATES.containsKey(player);
    }

    public static void register(UUID player, UUID cat) {
        SESSIONS.put(player, cat);
        REVERSE_SESSIONS.put(cat, player);
    }

    // ------------------------------------------------------------------ start

    /**
     * Starts a session. The caller has already checked permissions and the cat's state (PacketTwineAction).
     * Any previous session of the player, or of the cat, ends first.
     */
    public static boolean start(ServerPlayer player, TalentedCat cat) {
        if (isPlayerTwined(player.getUUID())) endForPlayer(player, null);
        if (cat.isTwined()) endForCat(cat, null);
        player.stopRiding(); // the body follows the cat, and a boat would turn it, and the view with it

        cat.setTwinedPlayer(player); // also registers the session
        register(player.getUUID(), cat.getUUID());
        DORMANT_POSITIONS.put(player.getUUID(), player.position());
        hideDormantBody(player);
        cat.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(1.0F);

        PacketHandler.sendToPlayer(new PacketSyncTwine(cat.getId(), true), player);
        com.kittytalents.network.PacketSyncAbilityCooldowns.send(player, cat);
        com.kittytalents.util.Sided.notifySound(player, ModSounds.TWINE_ENTER.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        com.kittytalents.core.KittyGuide.award(player, com.kittytalents.core.KittyGuide.TWINE);
        player.sendOverlayMessage(Component.literal("✦ Twined with " + cat.getName().getString() + "! Controlling companion. ✦").withStyle(ChatFormatting.GREEN));
        return true;
    }

    // ------------------------------------------------------------------ dormant body

    /**
     * A connected ServerPlayer cannot safely be removed from a live level: doing so tears down normal player tracking.
     * Hide and suspend the body instead, keeping the real player session while the cat is the visible form.
     */
    public static void hideDormantBody(ServerPlayer player) {
        DormantBodyState state = DORMANT_BODY_STATES.computeIfAbsent(player.getUUID(), id -> new DormantBodyState(
                player.isInvisible(), player.isInvulnerable(), player.isNoGravity(), player.noPhysics));
        com.kittytalents.platform.Attachments.persistentData(player).put(BODY_TAG, state.toTag());
        player.setInvisible(true);
        player.setPermanentlyInvulnerable(true);
        player.setNoGravity(true);
        player.noPhysics = true;
        player.setDeltaMovement(Vec3.ZERO);
        broadcastBodies(player.level().getServer());
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 0.9D, player.getZ(), 24, 0.25D, 0.45D, 0.25D, 0.08D);
        }
    }

    /**
     * How far the cat may get from the body, in blocks. The game builds its chunk list around the player, not around the
     * camera: with a render distance of 2 and the body 30 blocks away, the cat saw nothing but sky.
     */
    public static double bodyRange(int viewDistance) {
        return Math.max(8, Math.min(32, (viewDistance - 2) * 16));
    }

    public static boolean bodyLeftBehind(ServerPlayer player, TalentedCat cat) {
        double range = bodyRange(Math.min(player.level().getServer().getPlayerList().getViewDistance(), player.requestedViewDistance()));
        double dx = player.getX() - cat.getX(), dz = player.getZ() - cat.getZ();
        return dx * dx + dz * dz > range * range || player.distanceToSqr(cat) > 32.0D * 32.0D;
    }

    /**
     * Moves the sleeping body to the cat without turning it.
     * Relative rotation of zero = "leave the client's angles alone": the Twine camera reads them as mouse movement.
     */
    public static void bringBody(ServerPlayer player, TalentedCat cat) {
        moveBody(player, bodySpotNear(player, cat));
    }

    private static void moveBody(ServerPlayer player, Vec3 at) {
        player.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(at, Vec3.ZERO, 0.0F, 0.0F),
                net.minecraft.world.entity.Relative.ROTATION);
    }

    /**
     * Untwining on purpose: the player steps out next to the cat, if there is room. Otherwise they wake up where the body
     * rests, which is never far (see {@link #bodyLeftBehind}).
     */
    public static void stepOut(ServerPlayer player) {
        UUID id = SESSIONS.get(player.getUUID());
        TalentedCat cat = id == null ? null : findCat(player, id);
        if (cat == null || cat.level() != player.level() || cat.isIncapacitated() || !cat.isAlive()) return;
        Vec3 at = stepOutSpot(player, cat);
        if (at != null) moveBody(player, at);
    }

    /** Beside the cat (behind it first), in the open air a player fits in, in reach of it, on ground or in water; or null. */
    @Nullable
    public static Vec3 stepOutSpot(ServerPlayer player, TalentedCat cat) {
        var level = cat.level();
        for (float turn : new float[]{180.0F, 90.0F, -90.0F, 0.0F, 135.0F, -135.0F}) {
            Vec3 side = cat.position().add(Vec3.directionFromRotation(0.0F, cat.getYRot() + turn).scale(1.2D));
            for (double up : new double[]{0.0D, 1.0D, -1.0D}) {
                Vec3 at = side.add(0.0D, up, 0.0D);
                var box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at);
                var feet = net.minecraft.core.BlockPos.containing(at);
                if (!level.noCollision(player, box)) continue;
                if (level.noCollision(player, box.move(0.0D, -0.6D, 0.0D)) && !level.getFluidState(feet).is(net.minecraft.tags.FluidTags.WATER)) continue;
                if (com.kittytalents.entity.ai.CatCliffSafetyHelper.isHazardous(level, feet)
                        || com.kittytalents.entity.ai.CatCliffSafetyHelper.isHazardous(level, feet.below())) continue;
                // Not through a wall the cat only looks past.
                var clear = level.clip(new net.minecraft.world.level.ClipContext(cat.getEyePosition(), at.add(0.0D, 0.9D, 0.0D),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, cat));
                if (clear.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return at;
            }
        }
        return null;
    }

    /** Behind the cat where a player fits, or else the cat's own place: never inside a wall. */
    public static Vec3 bodySpotNear(ServerPlayer player, TalentedCat cat) {
        Vec3 look = Vec3.directionFromRotation(0.0F, cat.getYRot());
        for (double back : new double[]{2.0D, 1.5D, 1.0D, 0.5D}) {
            Vec3 at = cat.position().subtract(look.scale(back));
            if (cat.level().noCollision(player, player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at))) return at;
        }
        return cat.position();
    }

    /** Tells every client which bodies are dormant, so they are not drawn at all (invisibility still shows gear). */
    public static void broadcastBodies(@javax.annotation.Nullable net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        Map<UUID, UUID> sessions = new java.util.HashMap<>();
        for (UUID body : DORMANT_BODY_STATES.keySet()) sessions.put(body, SESSIONS.getOrDefault(body, new UUID(0L, 0L)));
        var packet = new com.kittytalents.network.PacketSyncTwineBodies(sessions);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            
            com.kittytalents.network.PacketHandler.sendToPlayer(packet, p);
        }
    }

    private static void restoreDormantBody(ServerPlayer player) {
        DormantBodyState state = DORMANT_BODY_STATES.remove(player.getUUID());
        if (state == null && com.kittytalents.platform.Attachments.persistentData(player).contains(BODY_TAG)) {
            state = DormantBodyState.fromTag(com.kittytalents.platform.Attachments.persistentData(player).getCompoundOrEmpty(BODY_TAG));
        }
        com.kittytalents.platform.Attachments.persistentData(player).remove(BODY_TAG);
        broadcastBodies(player.level().getServer());
        if (state == null) return;
        state.applyTo(player);
        player.fallDistance = 0.0F;
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 0.9D, player.getZ(), 24, 0.25D, 0.45D, 0.25D, 0.08D);
        }
    }

    /**
     * Login safety net: if the player's saved data still carries Twine body flags (server crash or a missed logout
     * while twined), restore them. noPhysics isn't saved by vanilla, so it is simply reset.
     */
    public static void restoreOnLogin(ServerPlayer player) {
        if (isPlayerTwined(player.getUUID())) return;
        if (com.kittytalents.platform.Attachments.persistentData(player).contains(BODY_TAG)) {
            KittyTalents.LOGGER.info("[Twine] restoring {}'s body flags left over from an unfinished Twine session", player.getGameProfile().name());
            DORMANT_BODY_STATES.remove(player.getUUID());
            DormantBodyState.fromTag(com.kittytalents.platform.Attachments.persistentData(player).getCompoundOrEmpty(BODY_TAG)).applyTo(player);
            com.kittytalents.platform.Attachments.persistentData(player).remove(BODY_TAG);
        }
    }

    // ------------------------------------------------------------------ end

    /** Ends the player's session (if any), restores the body and tells the client. Safe to call when not twined. */
    public static void endForPlayer(ServerPlayer player, @Nullable String reason) {
        boolean hadSession = SESSIONS.containsKey(player.getUUID()) || DORMANT_BODY_STATES.containsKey(player.getUUID());
        UUID catUuid = SESSIONS.remove(player.getUUID());
        DORMANT_POSITIONS.remove(player.getUUID());
        restoreDormantBody(player);
        int catId = -1;
        if (catUuid != null) {
            REVERSE_SESSIONS.remove(catUuid, player.getUUID());
            TalentedCat cat = findCat(player, catUuid);
            if (cat != null) {
                catId = cat.getId();
                if (cat.isTwinedWith(player)) {
                    cat.clearTwineState();
                    cat.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(0.6F);
                }
            }
        }
        if (hadSession) finish(player, catId, reason);
    }

    /** Ends the session of a cat (death, removal, incapacitation, unload). Safe to call when not twined. */
    public static void endForCat(TalentedCat cat, @Nullable String reason) {
        if (cat.level().isClientSide()) return;
        UUID playerUuid = cat.getTwinedPlayerUUID();
        UUID mapped = REVERSE_SESSIONS.remove(cat.getUUID());
        if (playerUuid == null) playerUuid = mapped;
        cat.clearTwineState();
        cat.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(0.6F);
        if (playerUuid == null) return;

        // Only end the player's session if it is still this cat's (they may have moved on to another cat).
        if (!SESSIONS.remove(playerUuid, cat.getUUID())) return;
        DORMANT_POSITIONS.remove(playerUuid);

        ServerPlayer player = cat.level().getServer() != null ? cat.level().getServer().getPlayerList().getPlayer(playerUuid) : null;
        if (player == null && cat.level().getPlayerByUUID(playerUuid) instanceof ServerPlayer inLevel) player = inLevel;
        if (player != null) {
            restoreDormantBody(player);
            finish(player, cat.getId(), reason);
        } else {
            DORMANT_BODY_STATES.remove(playerUuid); // offline: the login safety net restores the saved flags
        }
    }

    /** Server stopping: forget all sessions (players have already been logged out and restored by then). */
    public static void clearAll() {
        SESSIONS.clear();
        REVERSE_SESSIONS.clear();
        DORMANT_POSITIONS.clear();
        DORMANT_BODY_STATES.clear();
        TwineMoves.clearAll();
    }

    @Nullable
    private static TalentedCat findCat(ServerPlayer player, UUID catUuid) {
        if (player.level() instanceof ServerLevel own && own.getEntity(catUuid) instanceof TalentedCat cat) return cat;
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            Entity e = level.getEntity(catUuid);
            if (e instanceof TalentedCat cat) return cat;
        }
        return null;
    }

    private static void finish(ServerPlayer player, int catId, @Nullable String reason) {
        PacketHandler.sendToPlayer(new PacketSyncTwine(catId, false), player);
        com.kittytalents.util.Sided.notifySound(player, ModSounds.TWINE_EXIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (reason != null && !reason.isEmpty()) {
            player.sendOverlayMessage(Component.literal(reason).withStyle(ChatFormatting.YELLOW));
        }
    }

    private record DormantBodyState(boolean invisible, boolean invulnerable, boolean noGravity, boolean noPhysics) {
        CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putBoolean("Invisible", invisible);
            t.putBoolean("Invulnerable", invulnerable);
            t.putBoolean("NoGravity", noGravity);
            return t;
        }

        static DormantBodyState fromTag(CompoundTag t) {
            return new DormantBodyState(t.getBooleanOr("Invisible", false), t.getBooleanOr("Invulnerable", false), t.getBooleanOr("NoGravity", false), false);
        }

        void applyTo(ServerPlayer player) {
            player.setInvisible(invisible);
            player.setPermanentlyInvulnerable(invulnerable);
            player.setNoGravity(noGravity);
            player.noPhysics = noPhysics;
        }
    }
}
