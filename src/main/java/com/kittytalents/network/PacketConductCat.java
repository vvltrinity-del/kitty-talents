package com.kittytalents.network;

import com.kittytalents.core.CatDirectory;
import com.kittytalents.core.perm.CatAction;
import com.kittytalents.core.perm.CatPermissions;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.util.CatTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Producer Stick requests (6.1): call a cat to its owner or send it to its bed from any dimension, or rebuild a cat
 * from its last saved copy when its dimension is gone or it can't be found where it was saved.
 */
public class PacketConductCat extends PacketBase {
    public enum Action {
        TO_SELF,
        TO_BED,
        /** Owner only: recreate the cat from its Cat Directory snapshot (see {@link #rebuild}). */
        REBUILD
    }

    /** What a request did; the player is told in chat, tests read it directly. */
    public enum Result {
        OK,
        /** The cat's area is loading; the request finishes within {@link #SEARCH_TICKS} ticks. */
        PENDING,
        REBUILT,
        NOT_FOUND,
        UNAUTHORIZED,
        BUSY,
        NO_SAFE_SPOT,
        NO_BED,
        BED_MISSING,
        BED_DIM_MISSING,
        /** The cat's saved dimension doesn't exist on this server; it can be rebuilt. */
        DIM_MISSING,
        /** The cat is stored in a Cat Carrier or Habitat. */
        HELD,
        NO_SNAPSHOT,
        TELEPORT_FAILED
    }

    /** How long a far-away cat's area gets to load its entities. */
    public static final int SEARCH_TICKS = 40;
    private static final String P = "[Producer Stick] ";

    private final UUID catUUID;
    private final Action action;

    public PacketConductCat(UUID catUUID, Action action) {
        this.catUUID = catUUID;
        this.action = action;
    }

    public PacketConductCat(FriendlyByteBuf buf) {
        this.catUUID = buf.readUUID();
        this.action = buf.readEnum(Action.class);
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUUID(catUUID);
        buf.writeEnum(action);
    }

    @Override
    protected void handleServer(ServerPlayer player) {
        request(player, catUUID, action);
    }

    /** Server entry point for a conduct or rebuild request. */
    public static Result request(ServerPlayer player, UUID catUUID, Action action) {
        MinecraftServer server = player.server;
        CatDirectory dir = CatDirectory.get(player.serverLevel());
        CatDirectory.Entry entry = dir.getEntry(catUUID);
        TalentedCat loaded = findLoaded(server, catUUID);

        if (action == Action.REBUILD) return requestRebuild(player, catUUID, entry, loaded);
        if (loaded != null) return conduct(player, loaded, action);

        // Not loaded anywhere. Only the owner may wake up an unloaded cat's area (a co-owner can't be verified until
        // it loads), and the check happens BEFORE any chunk is loaded.
        if (entry == null || entry.retired) {
            return fail(player, Result.NOT_FOUND, "Cat not found! (Code: ERR_CAT_NOT_FOUND)");
        }
        if (!player.getUUID().equals(entry.ownerUUID)) {
            return fail(player, Result.UNAUTHORIZED, "Only " + entry.name + "'s owner can call them while they are far away! (Code: ERR_UNAUTHORIZED)");
        }
        if (!entry.heldIn.isEmpty()) {
            return fail(player, Result.HELD, entry.name + " is stored in a " + entry.heldIn + ". Release them from it first. (Code: ERR_HELD)");
        }
        ServerLevel catLevel = levelOf(server, entry.dimension);
        if (catLevel == null) {
            return fail(player, Result.DIM_MISSING, entry.name + "'s dimension (" + entry.dimension
                    + ") doesn't exist on this server. Use Rebuild to bring them back from their last save. (Code: ERR_DIM_MISSING)");
        }
        if (entry.pos == null) {
            return fail(player, Result.NOT_FOUND, "Cat not found! (Code: ERR_CAT_NOT_FOUND)");
        }
        searchFor(player, catLevel, entry, action);
        player.sendSystemMessage(Component.literal("§7" + P + "Calling " + entry.name + " from afar..."));
        return Result.PENDING;
    }

    private static Result requestRebuild(ServerPlayer player, UUID catUUID, @Nullable CatDirectory.Entry entry, @Nullable TalentedCat loaded) {
        if (entry == null || entry.retired) {
            return fail(player, Result.NOT_FOUND, "Cat not found! (Code: ERR_CAT_NOT_FOUND)");
        }
        if (!player.getUUID().equals(entry.ownerUUID)) {
            return fail(player, Result.UNAUTHORIZED, "Only " + entry.name + "'s owner can rebuild them! (Code: ERR_UNAUTHORIZED)");
        }
        if (entry.snapshot == null) {
            return fail(player, Result.NO_SNAPSHOT, "There is no saved copy of " + entry.name + " to rebuild from yet. (Code: ERR_NO_SNAPSHOT)");
        }
        if (loaded != null) {
            player.sendSystemMessage(Component.literal("§7" + P + entry.name + " is safe and loaded: calling them instead of rebuilding."));
            return conduct(player, loaded, Action.TO_SELF);
        }
        ServerLevel catLevel = levelOf(player.server, entry.dimension);
        // The dimension is gone, or the cat lives inside an item or block: there is nothing to search.
        if (catLevel == null || entry.pos == null || !entry.heldIn.isEmpty()) return rebuild(player, entry);
        // Make sure the cat really isn't where it was saved before making a new one.
        searchFor(player, catLevel, entry, Action.REBUILD);
        player.sendSystemMessage(Component.literal("§7" + P + "Searching for " + entry.name + " before rebuilding..."));
        return Result.PENDING;
    }

    private static void searchFor(ServerPlayer player, ServerLevel catLevel, CatDirectory.Entry entry, Action action) {
        // Entities load a few ticks after their chunk: load the area and retry for up to 2 seconds.
        catLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(entry.pos), 2, entry.pos);
        Pending.add(player, entry.catUUID, action, player.server.getTickCount() + SEARCH_TICKS);
    }

    /** Teleports a loaded cat, from any dimension, after the permission and safety checks. */
    public static Result conduct(ServerPlayer player, TalentedCat cat, Action action) {
        if (!CatPermissions.can(player, cat, CatAction.COMMAND)) {
            return fail(player, Result.UNAUTHORIZED, "You do not own or have trust with this cat! (Code: ERR_UNAUTHORIZED)");
        }
        cat.putDown(null);
        if (cat.isTwined() || cat.isPassenger() || cat.isVehicle()) {
            return fail(player, Result.BUSY, cat.getName().getString() + " is being twined or ridden! (Code: ERR_BUSY)");
        }
        MinecraftServer server = player.server;

        if (action == Action.TO_BED) {
            BlockPos bedPos = cat.getHomeBedPos();
            if (bedPos == null) {
                return fail(player, Result.NO_BED, cat.getName().getString() + " has no assigned bed! (Code: ERR_NO_BED)");
            }
            ResourceKey<Level> bedKey = CatTeleport.homeDimension(cat);
            ServerLevel bedLevel = server.getLevel(bedKey);
            if (bedLevel == null) {
                return fail(player, Result.BED_DIM_MISSING, cat.getName().getString() + "'s bed is in a dimension that doesn't exist on this server ("
                        + bedKey.location() + ")! (Code: ERR_BED_DIM_MISSING)");
            }
            // Load the bed's area (in its own dimension) before looking at it.
            bedLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(bedPos), 2, bedPos);
            BlockState state = bedLevel.getBlockState(bedPos);
            if (!(state.getBlock() instanceof com.kittytalents.block.CatBedBlock) && !state.is(BlockTags.BEDS)) {
                return fail(player, Result.BED_MISSING, "Bed at " + bedPos.getX() + ", " + bedPos.getY() + ", " + bedPos.getZ()
                        + " is missing or obstructed! (Code: ERR_BED_MISSING)");
            }
            Vec3 to = new Vec3(bedPos.getX() + 0.5D, bedPos.getY() + 0.5D, bedPos.getZ() + 0.5D);
            if (!(CatTeleport.moveTo(cat, bedLevel, to) instanceof TalentedCat moved)) {
                return fail(player, Result.TELEPORT_FAILED, "The teleport failed! (Code: ERR_TELEPORT)");
            }
            settle(moved, true);
            effects(bedLevel, bedPos, 1.0F);
            player.sendSystemMessage(Component.literal("§d" + P + "Conducted §f" + moved.getName().getString() + "§d back to their bed! (Code: OK)"));
            CatDirectory.get(bedLevel).updateCat(moved);
            return Result.OK;
        }

        // TO_SELF
        ServerLevel here = player.serverLevel();
        BlockPos safePos = findSafeSpotAround(here, player.blockPosition());
        if (safePos == null) {
            return fail(player, Result.NO_SAFE_SPOT, "No safe landing spot found in 9x3x9 area! (Code: ERR_NO_SAFE_SPOT)");
        }
        Vec3 to = new Vec3(safePos.getX() + 0.5D, safePos.getY(), safePos.getZ() + 0.5D);
        if (!(CatTeleport.moveTo(cat, here, to) instanceof TalentedCat moved)) {
            return fail(player, Result.TELEPORT_FAILED, "The teleport failed! (Code: ERR_TELEPORT)");
        }
        settle(moved, moved.isOrderedToSit()); // a cat told to sit stays seated at your side
        effects(here, safePos, 1.2F);
        player.sendSystemMessage(Component.literal("§d" + P + "Conducted §f" + moved.getName().getString() + "§d to your side! (Code: OK)"));
        CatDirectory.get(here).updateCat(moved);
        return Result.OK;
    }

    /**
     * Recreates the cat from its Cat Directory snapshot next to its owner, with the same UUID and everything it had at
     * its last save (talents, gear, inventories, add-on data such as DMK's {@code kittytalents_dmz}). The generation is
     * raised, so any older copy that ever loads again is discarded (see {@link com.kittytalents.core.CatRecovery}).
     * Callers have checked ownership; this re-checks that no copy is loaded.
     */
    public static Result rebuild(ServerPlayer player, CatDirectory.Entry entry) {
        MinecraftServer server = player.server;
        TalentedCat loaded = findLoaded(server, entry.catUUID);
        if (loaded != null) return conduct(player, loaded, Action.TO_SELF);
        if (entry.snapshot == null) {
            return fail(player, Result.NO_SNAPSHOT, "There is no saved copy of " + entry.name + " to rebuild from yet. (Code: ERR_NO_SNAPSHOT)");
        }
        ServerLevel here = player.serverLevel();
        BlockPos safePos = findSafeSpotAround(here, player.blockPosition());
        if (safePos == null) {
            return fail(player, Result.NO_SAFE_SPOT, "No safe landing spot found in 9x3x9 area! (Code: ERR_NO_SAFE_SPOT)");
        }
        TalentedCat cat = ModEntities.TALENTED_CAT.get().create(here);
        if (cat == null) return fail(player, Result.TELEPORT_FAILED, "Could not create the cat! (Code: ERR_REBUILD)");

        CompoundTag data = entry.snapshot.copy();
        // A lead tied to a fence in the old world can't follow: give the lead back instead of re-tying it to nothing.
        boolean hadLeash = data.contains("Leash");
        data.remove("Leash");
        cat.load(data);
        CatDirectory dir = CatDirectory.get(here);
        long generation = entry.generation + 1;
        cat.setGeneration(generation);
        cat.moveTo(safePos.getX() + 0.5D, safePos.getY(), safePos.getZ() + 0.5D, cat.getYRot(), 0.0F);
        cat.setDeltaMovement(Vec3.ZERO);
        cat.clearFire();
        settle(cat, cat.isOrderedToSit());

        // Raise the generation first so the join check sees the new cat as current; undo it if the add fails.
        long previous = entry.generation;
        entry.generation = generation;
        dir.setDirty();
        if (!here.addFreshEntity(cat)) {
            entry.generation = previous;
            return fail(player, Result.TELEPORT_FAILED, "Could not place " + entry.name + " in the world! (Code: ERR_REBUILD)");
        }
        if (hadLeash) cat.spawnAtLocation(new ItemStack(Items.LEAD));
        dir.updateCat(cat);

        effects(here, safePos, 0.8F);
        long ago = Math.max(0L, server.overworld().getGameTime() - entry.snapshotTick);
        player.sendSystemMessage(Component.literal("§d" + P + "Rebuilt §f" + cat.getName().getString() + "§d from their last save ("
                + describeAgo(ago) + "). Anything that happened to them after that save can't be recovered. (Code: OK)"));
        return Result.REBUILT;
    }

    private static String describeAgo(long ticks) {
        long seconds = ticks / 20L;
        if (seconds < 60) return seconds + "s ago";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + " min ago";
        return (minutes / 60) + " h " + (minutes % 60) + " min ago";
    }

    private static void settle(TalentedCat cat, boolean sit) {
        cat.setOrderedToSit(sit);
        cat.setTarget(null);
        cat.getNavigation().stop();
        cat.resetFallDistance();
        cat.holdThisPlace();
    }

    private static void effects(ServerLevel level, BlockPos at, float pitch) {
        level.sendParticles(ParticleTypes.PORTAL, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, 40, 0.4D, 0.4D, 0.4D, 0.2D);
        level.playSound(null, at, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, pitch);
    }

    private static Result fail(ServerPlayer player, Result result, String message) {
        player.sendSystemMessage(Component.literal("§c" + P + "Conduct rejected: " + message));
        return result;
    }

    /** The live TalentedCat with this UUID in any loaded dimension, or null. */
    @Nullable
    public static TalentedCat findLoaded(MinecraftServer server, UUID catUUID) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(catUUID) instanceof TalentedCat cat && !cat.isRemoved()) return cat;
        }
        return null;
    }

    /** The loaded level for a saved dimension id, or null if this server has no such dimension. */
    @Nullable
    public static ServerLevel levelOf(MinecraftServer server, String dimension) {
        ResourceLocation id = dimension == null ? null : ResourceLocation.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Harm in or under a landing spot: fluids of any kind, and blocks that hurt whoever stands in or on them. */
    private static boolean hurts(BlockState s) {
        return !s.getFluidState().isEmpty() || s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES) || s.is(Blocks.CACTUS)
                || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE);
    }

    /** The free spot with a floor nearest to {@code origin} (9x3x9), or null. */
    @Nullable
    public static BlockPos findSafeSpotAround(ServerLevel level, BlockPos origin) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        // 9x3x9 search: dx: -4..4, dy: -1..1, dz: -4..4
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState ground = level.getBlockState(p.below());
                    BlockState feet = level.getBlockState(p);
                    BlockState head = level.getBlockState(p.above());

                    if (ground.isSolid() && !hurts(ground) && !hurts(feet) && !hurts(head)) {
                        if ((feet.isAir() || feet.canBeReplaced()) && (head.isAir() || head.canBeReplaced())) {
                            double dist = origin.distSqr(p);
                            if (dist < bestDist) {
                                bestDist = dist;
                                best = p;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Requests waiting for a far-away cat's area (in any dimension) to finish loading. */
    @com.kittytalents.loader.fml.common.Mod.EventBusSubscriber(modid = com.kittytalents.KittyTalents.MODID)
    public static final class Pending {
        private record Req(UUID playerId, ServerPlayer player, UUID cat, Action action, long deadline) {}
        private static final java.util.List<Req> QUEUE = new java.util.ArrayList<>();

        static void add(ServerPlayer player, UUID cat, Action action, long deadline) {
            QUEUE.removeIf(r -> r.playerId().equals(player.getUUID()) && r.cat().equals(cat));
            QUEUE.add(new Req(player.getUUID(), player, cat, action, deadline));
        }

        /** True while a request for this cat is waiting (tests). */
        public static boolean isWaiting(UUID cat) {
            return QUEUE.stream().anyMatch(r -> r.cat().equals(cat));
        }

        @com.kittytalents.loader.eventbus.api.SubscribeEvent
        public static void onServerTick(com.kittytalents.loader.event.TickEvent.ServerTickEvent event) {
            if (event.phase != com.kittytalents.loader.event.TickEvent.Phase.END || QUEUE.isEmpty()) return;
            MinecraftServer server = event.getServer();
            // Conducting can queue nothing new for the same cat, but copy anyway so handlers may add requests.
            for (Req r : java.util.List.copyOf(QUEUE)) {
                // A respawned player is a new ServerPlayer: prefer the live one; fake players aren't in the list.
                ServerPlayer player = server.getPlayerList().getPlayer(r.playerId());
                if (player == null && !r.player().isRemoved()) player = r.player();
                if (player == null) { QUEUE.remove(r); continue; }
                TalentedCat cat = findLoaded(server, r.cat());
                if (cat != null) {
                    QUEUE.remove(r);
                    if (r.action() == Action.REBUILD) {
                        player.sendSystemMessage(Component.literal("§7" + P + cat.getName().getString() + " was found safe: calling them instead of rebuilding."));
                        conduct(player, cat, Action.TO_SELF);
                    } else {
                        conduct(player, cat, r.action());
                    }
                } else if (server.getTickCount() > r.deadline()) {
                    QUEUE.remove(r);
                    CatDirectory dir = CatDirectory.get(server.overworld());
                    CatDirectory.Entry entry = dir.getEntry(r.cat());
                    if (r.action() == Action.REBUILD && entry != null && !entry.retired && player.getUUID().equals(entry.ownerUUID)) {
                        rebuild(player, entry);
                    } else {
                        String name = entry != null ? entry.name : "The cat";
                        fail(player, Result.NOT_FOUND, name + " wasn't where they were last saved"
                                + (entry != null && entry.snapshot != null ? ". You can Rebuild them from the Producer Stick." : "!")
                                + " (Code: ERR_CAT_NOT_FOUND)");
                    }
                }
            }
        }
    }
}
