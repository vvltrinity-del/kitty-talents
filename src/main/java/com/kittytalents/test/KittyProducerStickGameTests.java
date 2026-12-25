package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.core.CatDirectory;
import com.kittytalents.core.component.CatEquipment;
import com.kittytalents.core.perm.TrustRole;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketConductCat;
import com.kittytalents.network.PacketConductCat.Action;
import com.kittytalents.network.PacketConductCat.Result;
import com.kittytalents.network.PacketRequestConductList;
import com.kittytalents.network.PacketSyncConductList;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.talent.Talents;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.kittytalents.test.KittyTalentGameTests.joinFakeOwner;
import static com.kittytalents.test.KittyTalentGameTests.leave;

/**
 * 6.1 Producer Stick: conducting cats across dimensions (to the owner and to a bed), rebuilding a cat from its Cat
 * Directory snapshot with no data loss (DMK's {@code kittytalents_dmz} included), the rebuild tombstone, and the
 * permission refusals.
 */
public class KittyProducerStickGameTests {

    /** Top-level keys that legitimately differ after a rebuild: where the cat stands, and its generation. */
    private static final Set<String> MOVED_KEYS = Set.of("Pos", "Motion", "Rotation", "FallDistance", "fall_distance", "Fire", "OnGround",
            "PortalCooldown", "ModeAnchor", CatDirectory.KEY_GENERATION);

    private static TalentedCat ownedCat(GameTestHelper h, Player owner, BlockPos rel) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), rel);
        c.tame(owner);
        c.setOrderedToSit(false);
        c.setCatMode(CatMode.STAY);
        return c;
    }

    private static ServerLevel nether(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        if (nether == null) throw new IllegalStateException("GameTest server needs a Nether");
        return nether;
    }

    // 26.x tickets are keyed by type and chunk: DRAGON loads and ticks the area, never expires and is not saved.
    private static final TicketType PAD_TICKET = TicketType.DRAGON;
    private static long nextPadKey = 1L;

    private record NetherPad(BlockPos centre, ChunkPos chunk, long key) {}

    /** A 7x7 obsidian floor centred inside its chunk with a region ticket so entity sections stay loaded. */
    private static NetherPad netherPad(GameTestHelper h, int y) {
        ServerLevel nether = nether(h);
        BlockPos base = h.absolutePos(new BlockPos(4, 0, 4));
        ChunkPos chunk = ChunkPos.containing(base);
        BlockPos centre = new BlockPos(chunk.getMiddleBlockX(), y, chunk.getMiddleBlockZ());
        long key = nextPadKey++;
        nether.getChunkSource().addTicketWithRadius(PAD_TICKET, chunk, 2);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                nether.setBlockAndUpdate(centre.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState());
                for (int dy = 0; dy <= 2; dy++) nether.setBlockAndUpdate(centre.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            }
        }
        return new NetherPad(centre, chunk, key);
    }

    private static void releasePad(GameTestHelper h, NetherPad pad) {
        nether(h).getChunkSource().removeTicketWithRadius(PAD_TICKET, pad.chunk(), 2);
    }

    private static TalentedCat netherCat(GameTestHelper h, Player owner, BlockPos at) {
        TalentedCat c = ModEntities.TALENTED_CAT.get().create(nether(h), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        c.snapTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0, 0);
        c.tame(owner);
        c.setOrderedToSit(false);
        c.setCatMode(CatMode.STAY);
        h.assertTrue(nether(h).addFreshEntity(c), "the Nether cat should be added");
        return c;
    }

    private static ServerPlayer joinNether(GameTestHelper h, BlockPos at) {
        ServerLevel nether = nether(h);
        ServerPlayer fp = TestPlayers.create(nether, new GameProfile(UUID.randomUUID(), "kt_nether_" + System.nanoTime() % 100000));
        fp.snapTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        nether.addNewPlayer(fp);
        return fp;
    }

    private static void leaveNether(GameTestHelper h, ServerPlayer fp) {
        nether(h).removePlayerImmediately(fp, Entity.RemovalReason.DISCARDED);
    }

    private static CatDirectory dir(GameTestHelper h) {
        return CatDirectory.get(h.getLevel());
    }

    private static void discardAll(GameTestHelper h, UUID cat) {
        TalentedCat live;
        while ((live = PacketConductCat.findLoaded(h.getLevel().getServer(), cat)) != null) live.discard();
    }

    private static ListTag normalizeAttributes(ListTag list) {
        List<CompoundTag> entries = new ArrayList<>();
        for (Tag tag : list) {
            if (tag instanceof CompoundTag ct) {
                CompoundTag copy = ct.copy();
                if (copy.contains("modifiers")) {
                    List<CompoundTag> mods = new ArrayList<>();
                    for (Tag mt : copy.getListOrEmpty("modifiers")) {
                        if (mt instanceof CompoundTag mct) mods.add(mct.copy());
                    }
                    mods.sort(Comparator.comparing(CompoundTag::toString));
                    ListTag sortedMods = new ListTag();
                    sortedMods.addAll(mods);
                    copy.put("modifiers", sortedMods);
                }
                entries.add(copy);
            }
        }
        entries.sort(Comparator.comparing((CompoundTag ct) -> ct.getStringOr("id", "")).thenComparing(CompoundTag::toString));
        ListTag out = new ListTag();
        out.addAll(entries);
        return out;
    }

    /** The cat's NBT keys whose values differ, ignoring {@link #MOVED_KEYS} and sorting {@code attributes}. */
    private static List<String> diff(CompoundTag a, CompoundTag b) {
        List<String> out = new ArrayList<>();
        Set<String> keys = new java.util.TreeSet<>(a.keySet());
        keys.addAll(b.keySet());
        for (String k : keys) {
            if (MOVED_KEYS.contains(k)) continue;
            Tag ta = a.get(k);
            Tag tb = b.get(k);
            if ("attributes".equals(k) && ta instanceof ListTag la && tb instanceof ListTag lb) {
                if (!java.util.Objects.equals(normalizeAttributes(la), normalizeAttributes(lb))) out.add(k);
            } else if (!java.util.Objects.equals(ta, tb)) {
                out.add(k);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ cross-dimension conducting

    /** To Self: a cat in the Nether comes to its owner in the Overworld. */
    @KTGameTest(template = "empty", timeoutTicks = 80)
    public static void testConductToSelfFromNether(GameTestHelper h) {
        NetherPad pad = netherPad(h, 90);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
                    try {
                        TalentedCat c = netherCat(h, fp, pad.centre());
                        UUID id = c.getUUID();
                        Result r = PacketConductCat.request(fp, id, Action.TO_SELF);
                        h.assertTrue(r == Result.OK, "To Self from the Nether should succeed, got " + r);
                        TalentedCat moved = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
                        h.assertTrue(moved != null && moved.level() == h.getLevel() && moved.distanceTo(fp) < 6.0F,
                                "the cat should now be beside its owner in the Overworld: " + (moved == null ? "null" : moved.level().dimension().identifier() + " " + moved.blockPosition()));
                        h.assertTrue(c.isRemoved() && nether(h).getEntity(id) == null, "the Nether copy should be gone");
                        CatDirectory.Entry e = dir(h).getEntry(id);
                        h.assertTrue(e != null && e.dimension.equals("minecraft:overworld"), "the directory should follow the cat: " + (e == null ? "null" : e.dimension));
                        moved.discard();
                        dir(h).forget(id);
                    } finally {
                        leave(h, fp);
                        releasePad(h, pad);
                    }
                })
                .thenSucceed();
    }

    /** To Self: an owner in the Nether calls a cat from the Overworld. */
    @KTGameTest(template = "empty", timeoutTicks = 80)
    public static void testConductToSelfIntoNether(GameTestHelper h) {
        NetherPad pad = netherPad(h, 96);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    var fp = joinNether(h, pad.centre());
                    try {
                        TalentedCat c = ownedCat(h, fp, new BlockPos(2, 2, 2));
                        UUID id = c.getUUID();
                        Result r = PacketConductCat.request(fp, id, Action.TO_SELF);
                        h.assertTrue(r == Result.OK, "To Self into the Nether should succeed, got " + r);
                        TalentedCat moved = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
                        h.assertTrue(moved != null && moved.level().dimension() == Level.NETHER && moved.blockPosition().closerThan(pad.centre(), 6.0D),
                                "the cat should be on the Nether pad: " + (moved == null ? "null" : moved.level().dimension().identifier() + " " + moved.blockPosition()));
                        h.assertTrue(c.isRemoved(), "the Overworld copy should be gone");
                        moved.discard();
                        dir(h).forget(id);
                    } finally {
                        leaveNether(h, fp);
                        releasePad(h, pad);
                    }
                })
                .thenSucceed();
    }

    /** To Bed crosses dimensions both ways: Nether cat to an Overworld bed, Overworld cat to a Nether bed. */
    @KTGameTest(template = "empty", timeoutTicks = 80)
    public static void testConductToBedAcrossDimensions(GameTestHelper h) {
        NetherPad pad = netherPad(h, 102);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    var fp = joinFakeOwner(h, new BlockPos(1, 2, 1));
                    try {
                        // Nether cat, Overworld bed
                        BlockPos bed = h.absolutePos(new BlockPos(5, 2, 5));
                        h.getLevel().setBlockAndUpdate(bed, Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
                        TalentedCat c = netherCat(h, fp, pad.centre());
                        UUID id = c.getUUID();
                        c.setHomeBedPos(bed);
                        c.setHomeBedDimension("minecraft:overworld");
                        Result r = PacketConductCat.request(fp, id, Action.TO_BED);
                        h.assertTrue(r == Result.OK, "To Bed from the Nether should succeed, got " + r);
                        TalentedCat home = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
                        h.assertTrue(home != null && home.level() == h.getLevel() && home.blockPosition().closerThan(bed, 2.0D) && home.isOrderedToSit(),
                                "the cat should sit on its Overworld bed: " + (home == null ? "null" : home.level().dimension().identifier() + " " + home.blockPosition()));

                        // Same cat, now with a Nether bed
                        BlockPos netherBed = pad.centre().offset(2, 0, 2);
                        nether(h).setBlockAndUpdate(netherBed, Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
                        home.setHomeBedPos(netherBed);
                        home.setHomeBedDimension("minecraft:the_nether");
                        r = PacketConductCat.request(fp, id, Action.TO_BED);
                        h.assertTrue(r == Result.OK, "To Bed into the Nether should succeed, got " + r);
                        TalentedCat there = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
                        h.assertTrue(there != null && there.level().dimension() == Level.NETHER && there.blockPosition().closerThan(netherBed, 2.0D),
                                "the cat should be on its Nether bed: " + (there == null ? "null" : there.level().dimension().identifier() + " " + there.blockPosition()));

                        // A bed whose dimension doesn't exist is refused, and the cat stays put.
                        there.setHomeBedDimension("kittytalents:no_such_dimension");
                        h.assertTrue(PacketConductCat.request(fp, id, Action.TO_BED) == Result.BED_DIM_MISSING, "a bed in a missing dimension is refused");
                        h.assertTrue(!there.isRemoved(), "the refused cat stays where it is");
                        there.discard();
                        dir(h).forget(id);
                    } finally {
                        leave(h, fp);
                        releasePad(h, pad);
                    }
                })
                .thenSucceed();
    }

    /** A cat that isn't loaded is searched for in its saved dimension (not the owner's) and conducted once it loads. */
    @KTGameTest(template = "empty", timeoutTicks = 100)
    public static void testFarCatIsFoundInItsOwnDimension(GameTestHelper h) {
        NetherPad pad = netherPad(h, 108);
        ServerPlayer[] fpRef = new ServerPlayer[1];
        UUID[] idRef = new UUID[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    ServerPlayer fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
                    fpRef[0] = fp;
                    try {
                        TalentedCat c = netherCat(h, fp, pad.centre());
                        UUID id = c.getUUID();
                        idRef[0] = id;
                        dir(h).updateCat(c);
                        CompoundTag onDisk = dir(h).getEntry(id).snapshot.copy();
                        c.discard(); // as if its chunk unloaded
                        Result r = PacketConductCat.request(fp, id, Action.TO_SELF);
                        h.assertTrue(r == Result.PENDING && PacketConductCat.Pending.isWaiting(id), "an unloaded cat should be searched for, got " + r);
                        // The Nether area "finishes loading" and the cat comes back.
                        TalentedCat reloaded = ModEntities.TALENTED_CAT.get().create(nether(h), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                        com.kittytalents.util.NbtCompat.loadEntity(reloaded, onDisk);
                        h.assertTrue(nether(h).addFreshEntity(reloaded), "the reloaded cat should join (same generation)");
                    } catch (Throwable t) {
                        if (idRef[0] != null) dir(h).forget(idRef[0]);
                        leave(h, fp);
                        releasePad(h, pad);
                        throw t;
                    }
                })
                .thenWaitUntil(() -> {
                    TalentedCat live = PacketConductCat.findLoaded(h.getLevel().getServer(), idRef[0]);
                    h.assertTrue(live != null && live.level() == h.getLevel() && live.distanceTo(fpRef[0]) < 6.0F,
                            "the far cat should arrive beside its owner: " + (live == null ? "null" : live.level().dimension().identifier()));
                    live.discard();
                    dir(h).forget(idRef[0]);
                    leave(h, fpRef[0]);
                    releasePad(h, pad);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------ rebuild

    /**
     * A cat whose dimension is gone is rebuilt beside its owner with the same UUID and every bit of its NBT (gear,
     * pack, talents, level, ForgeData with DMK's kittytalents_dmz), apart from position and the raised generation.
     */
    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testRebuildFromMissingDimensionLosesNothing(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat back = null;
        List<net.minecraft.world.entity.item.ItemEntity> leads = List.of();
        UUID id = null;
        try {
            TalentedCat c = ownedCat(h, fp, new BlockPos(1, 2, 1));
            id = c.getUUID();
            c.setCustomName(net.minecraft.network.chat.Component.literal("Mochi"));
            c.setCatLevel(37);
            c.setTalentLevel(Talents.FELINE_AGILITY, 3);
            c.equipment().set(CatEquipment.Slot.WEAPON, new ItemStack(Items.DIAMOND_SWORD));
            c.equipment().set(CatEquipment.Slot.HELMET, new ItemStack(Items.IRON_HELMET));
            c.equipment().pack().setItem(4, new ItemStack(Items.GOLDEN_APPLE, 7));
            CompoundTag dmz = new CompoundTag();
            dmz.putString("Race", "saiyan");
            dmz.putInt("PowerLevel", 9001);
            dmz.putIntArray("Forms", new int[]{1, 2, 3});
            com.kittytalents.platform.Attachments.persistentData(c).put("kittytalents_dmz", dmz);
            c.setLeashedTo(fp, true);

            CompoundTag before = com.kittytalents.util.NbtCompat.saveEntity(c); // also refreshes the snapshot
            CatDirectory.Entry e = dir(h).getEntry(id);
            h.assertTrue(e != null && e.snapshot != null && diff(before, e.snapshot).isEmpty(), "the snapshot should equal the saved cat");
            c.removeLeash(); // no lead item: the rebuild hands the lead back
            c.discard();
            e.dimension = "kittytalents:removed_mod_dimension";

            Set<Integer> leadsBefore = h.getLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class,
                    fp.getBoundingBox().inflate(6.0D),
                    ie -> ie.getItem().is(Items.LEAD))
                    .stream().map(Entity::getId).collect(java.util.stream.Collectors.toSet());
            Result r = PacketConductCat.request(fp, id, Action.TO_SELF);
            h.assertTrue(r == Result.DIM_MISSING, "To Self into a missing dimension should offer Rebuild, got " + r);
            r = PacketConductCat.request(fp, id, Action.REBUILD);
            h.assertTrue(r == Result.REBUILT, "Rebuild from a missing dimension should succeed at once, got " + r);

            back = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
            h.assertTrue(back != null && back.getUUID().equals(id) && back.level() == h.getLevel() && back.distanceTo(fp) < 6.0F,
                    "the rebuilt cat should be beside its owner with the same UUID");
            h.assertTrue(back.getGeneration() == 1 && dir(h).getEntry(id).generation == 1, "the rebuild raises the generation to 1");
            CompoundTag after = com.kittytalents.util.NbtCompat.saveEntity(back);
            before.remove("leash"); // 26.x key (1.20.1: "Leash")
            List<String> d = diff(before, after);
            h.assertTrue(d.isEmpty(), "the rebuilt cat's NBT should match its last save, differing keys: " + d
                    + (d.contains("attributes") ? "\nBEFORE " + before.get("attributes") + "\nAFTER  " + after.get("attributes") : ""));
            h.assertTrue(com.kittytalents.platform.Attachments.persistentData(back).getCompoundOrEmpty("kittytalents_dmz").equals(dmz), "DMK data should come back unchanged");
            h.assertTrue(back.equipment().get(CatEquipment.Slot.WEAPON).is(Items.DIAMOND_SWORD)
                    && back.equipment().pack().getItem(4).getCount() == 7, "gear and pack should come back");
            leads = h.getLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class,
                    back.getBoundingBox().inflate(3.0D),
                    ie -> ie.getItem().is(Items.LEAD) && !leadsBefore.contains(ie.getId()));
            h.assertTrue(leads.size() == 1, "the lead tied in the lost dimension is handed back as an item, found " + leads.size());
            h.assertTrue(dir(h).getEntry(id).dimension.equals("minecraft:overworld"), "the directory now points at the rebuilt cat");
            h.succeed();
        } finally {
            leads.forEach(Entity::discard);
            if (back != null) back.discard();
            if (id != null) dir(h).forget(id);
            leave(h, fp);
        }
    }

    /** In a dimension that exists, Rebuild first looks where the cat was saved and only rebuilds once that fails. */
    @KTGameTest(template = "empty", timeoutTicks = 100)
    public static void testRebuildSearchesBeforeRebuilding(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = ownedCat(h, fp, new BlockPos(1, 2, 1));
        UUID id = c.getUUID();
        dir(h).updateCat(c);
        c.discard(); // gone, though its dimension is fine
        Result r = PacketConductCat.request(fp, id, Action.REBUILD);
        h.assertTrue(r == Result.PENDING, "Rebuild in a live dimension should search first, got " + r);
        h.assertTrue(PacketConductCat.findLoaded(h.getLevel().getServer(), id) == null, "nothing is rebuilt while searching");
        h.succeedWhen(() -> {
            TalentedCat back = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
            h.assertTrue(back != null && back.getGeneration() == 1, "after the search fails the cat is rebuilt");
            back.discard();
            dir(h).forget(id);
            leave(h, fp);
        });
    }

    /** Rebuild on a cat that is loaded somewhere just calls it: nothing is duplicated and the generation stays. */
    @KTGameTest(template = "empty", timeoutTicks = 80)
    public static void testRebuildOfLoadedCatJustCallsIt(GameTestHelper h) {
        NetherPad pad = netherPad(h, 114);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
                    try {
                        TalentedCat c = netherCat(h, fp, pad.centre());
                        UUID id = c.getUUID();
                        dir(h).updateCat(c);
                        Result r = PacketConductCat.request(fp, id, Action.REBUILD);
                        h.assertTrue(r == Result.OK, "a loaded cat is conducted, not rebuilt, got " + r);
                        TalentedCat live = PacketConductCat.findLoaded(h.getLevel().getServer(), id);
                        h.assertTrue(live != null && live.level() == h.getLevel() && live.getGeneration() == 0
                                && dir(h).getEntry(id).generation == 0, "same cat, generation unchanged");
                        live.discard();
                        dir(h).forget(id);
                    } finally {
                        leave(h, fp);
                        releasePad(h, pad);
                    }
                })
                .thenSucceed();
    }

    /**
     * Tombstone: after a rebuild, the old copy (older generation) is refused wherever it loads, even after the rebuilt
     * cat has died; a Cat Carrier holding the old copy releases nothing.
     */
    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testTombstoneDiscardsStaleCopies(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            TalentedCat c = ownedCat(h, fp, new BlockPos(1, 2, 1));
            UUID id = c.getUUID();
            c.equipment().set(CatEquipment.Slot.WEAPON, new ItemStack(Items.NETHERITE_SWORD));
            dir(h).updateCat(c);
            CompoundTag stale = dir(h).getEntry(id).snapshot.copy();
            c.discard();
            dir(h).getEntry(id).dimension = "kittytalents:removed_mod_dimension";
            h.assertTrue(PacketConductCat.request(fp, id, Action.REBUILD) == Result.REBUILT, "rebuild should succeed");
            TalentedCat rebuilt = PacketConductCat.findLoaded(h.getLevel().getServer(), id);

            // The old copy turns up in another dimension (its chunk loads again).
            TalentedCat ghost = ModEntities.TALENTED_CAT.get().create(nether(h), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            com.kittytalents.util.NbtCompat.loadEntity(ghost, stale);
            h.assertTrue(ghost.getGeneration() == 0, "the old copy carries generation 0");
            h.assertFalse(nether(h).addFreshEntity(ghost), "a stale copy must be refused on join");
            h.assertTrue(nether(h).getEntity(id) == null, "no stale copy in the Nether");

            // And in a Cat Carrier: releasing it yields no cat, and no sword.
            ItemStack carrier = new ItemStack(com.kittytalents.registry.ModItems.CAT_CARRIER.get());
            com.kittytalents.util.ItemNbt.edit(carrier, t -> t.put("StoredCat", stale.copy()));
            com.kittytalents.util.ItemNbt.edit(carrier, t -> t.putString("CatName", "ghost"));
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, carrier);
            BlockPos floor = h.absolutePos(new BlockPos(5, 1, 5));
            carrier.useOn(new net.minecraft.world.item.context.UseOnContext(fp, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false)));
            List<TalentedCat> copies = new ArrayList<>(h.getLevel().getEntities(ModEntities.TALENTED_CAT.get(), e -> e.getUUID().equals(id) && !e.isRemoved()));
            h.assertTrue(copies.size() == 1 && copies.get(0) == rebuilt, "only the rebuilt cat exists, found " + copies.size());

            // The rebuilt cat dies: its entry shrinks to a tombstone and the old copy is still refused.
            rebuilt.remove(Entity.RemovalReason.KILLED);
            CatDirectory.Entry e = dir(h).getEntry(id);
            h.assertTrue(e != null && e.retired && e.snapshot == null && e.generation == 1, "a dead rebuilt cat leaves a bare tombstone");
            TalentedCat ghost2 = ModEntities.TALENTED_CAT.get().create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            com.kittytalents.util.NbtCompat.loadEntity(ghost2, stale);
            h.assertFalse(h.getLevel().addFreshEntity(ghost2), "the old copy stays refused after the rebuilt cat died");
            h.assertTrue(PacketConductCat.request(fp, id, Action.REBUILD) == Result.NOT_FOUND, "a dead cat can't be rebuilt");
            h.succeed();
        } finally {
            leave(h, fp);
        }
    }

    // ------------------------------------------------------------------ directory upkeep

    /** The snapshot follows every save, a dead never-rebuilt cat leaves no entry, and an untamed cat is dropped. */
    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testSnapshotFollowsSavesAndEntriesAreDropped(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            TalentedCat c = ownedCat(h, fp, new BlockPos(1, 2, 1));
            UUID id = c.getUUID();
            c.setCatLevel(5);
            com.kittytalents.util.NbtCompat.saveEntity(c);
            h.assertTrue(dir(h).getEntry(id).snapshot.getIntOr("CatLevel", 0) == 5, "the snapshot is taken on save");
            c.setCatLevel(6);
            var chunkSave = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, c.registryAccess());
            c.save(chunkSave); // the chunk-save path ("id" + saveWithoutId)
            CompoundTag snap = dir(h).getEntry(id).snapshot;
            h.assertTrue(snap.getIntOr("CatLevel", 0) == 6 && !snap.contains("id"), "the snapshot follows the latest save, minus the entity id");
            h.assertTrue(dir(h).all().stream().filter(x -> x.catUUID.equals(id)).count() == 1, "one entry per cat");

            c.remove(Entity.RemovalReason.KILLED);
            h.assertTrue(dir(h).getEntry(id) == null, "a dead cat that was never rebuilt leaves no entry");

            TalentedCat d = ownedCat(h, fp, new BlockPos(2, 2, 1));
            dir(h).updateCat(d);
            d.setTame(false, true);
            d.setOwnerUUID(null);
            dir(h).updateCat(d);
            h.assertTrue(dir(h).getEntry(d.getUUID()) == null, "an untamed (released) cat is dropped");
            d.discard();

            // Directory entries survive a save/load round trip with their snapshot and generation.
            TalentedCat k = ownedCat(h, fp, new BlockPos(3, 2, 1));
            dir(h).updateCat(k);
            dir(h).getEntry(k.getUUID()).generation = 4;
            CatDirectory copy = CatDirectory.load(dir(h).save(new CompoundTag()));
            CatDirectory.Entry ce = copy.getEntry(k.getUUID());
            h.assertTrue(ce != null && ce.generation == 4 && ce.snapshot != null && ce.snapshot.equals(dir(h).getEntry(k.getUUID()).snapshot),
                    "snapshot and generation survive the directory file");
            dir(h).getEntry(k.getUUID()).generation = 0;
            k.discard();
            dir(h).forget(k.getUUID());
            h.succeed();
        } finally {
            leave(h, fp);
        }
    }

    /** The Producer Stick list offers Rebuild only to the owner of a cat with a snapshot that isn't loaded. */
    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testListOffersRebuildToOwnerOnly(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        var friend = joinFakeOwner(h, new BlockPos(4, 2, 3));
        try {
            TalentedCat c = ownedCat(h, fp, new BlockPos(1, 2, 1));
            UUID id = c.getUUID();
            c.addTrustedPlayer(friend.getUUID(), friend.getGameProfile().name());
            c.setTrustRole(friend.getUUID(), TrustRole.FULL);
            dir(h).updateCat(c);
            PacketSyncConductList.ConductCatDto mine = PacketRequestConductList.buildList(fp).stream().filter(x -> x.catUUID.equals(id)).findFirst().orElse(null);
            h.assertTrue(mine != null && mine.loaded && !mine.canRebuild, "a loaded cat is listed but not rebuildable");
            c.discard();
            dir(h).getEntry(id).dimension = "kittytalents:removed_mod_dimension";
            mine = PacketRequestConductList.buildList(fp).stream().filter(x -> x.catUUID.equals(id)).findFirst().orElse(null);
            h.assertTrue(mine != null && mine.canRebuild && mine.dimensionMissing && mine.snapshotAgeSeconds >= 0,
                    "a lost cat is offered for Rebuild, marked as in a missing dimension");
            h.assertTrue(PacketRequestConductList.buildList(friend).stream().noneMatch(x -> x.catUUID.equals(id)),
                    "a co-owner doesn't see the owner's unloaded cats");
            dir(h).forget(id);
            h.succeed();
        } finally {
            leave(h, fp);
            leave(h, friend);
        }
    }

    // ------------------------------------------------------------------ permissions

    /**
     * Refusals: a stranger can't call a far cat (and no chunk is loaded for them), only the owner can rebuild (not
     * even a Full co-owner), a stranger can't move a loaded cat, and a ridden cat is busy.
     */
    @KTGameTest(template = "empty", timeoutTicks = 80)
    public static void testPermissionRefusals(GameTestHelper h) {
        NetherPad pad = netherPad(h, 120);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether(h).isPositionEntityTicking(pad.centre()), "waiting for Nether pad entity section"))
                .thenExecute(() -> {
                    var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
                    var stranger = joinFakeOwner(h, new BlockPos(5, 2, 5));
                    var friend = joinFakeOwner(h, new BlockPos(5, 2, 1));
                    try {
                        TalentedCat c = netherCat(h, owner, pad.centre());
                        UUID id = c.getUUID();
                        c.addTrustedPlayer(friend.getUUID(), friend.getGameProfile().name());
                        c.setTrustRole(friend.getUUID(), TrustRole.FULL);
                        dir(h).updateCat(c);

                        // Loaded (in the Nether): a stranger is refused and the cat doesn't move.
                        h.assertTrue(PacketConductCat.request(stranger, id, Action.TO_SELF) == Result.UNAUTHORIZED, "a stranger can't call a loaded cat");
                        h.assertTrue(!c.isRemoved() && c.level().dimension() == Level.NETHER, "the cat stays in the Nether");
                        h.assertTrue(PacketConductCat.request(stranger, id, Action.REBUILD) == Result.UNAUTHORIZED, "a stranger can't rebuild");
                        h.assertTrue(PacketConductCat.request(friend, id, Action.REBUILD) == Result.UNAUTHORIZED, "a co-owner can't rebuild either");

                        // Busy: riding a boat.
                        Boat boat = net.minecraft.world.entity.EntityTypes.OAK_BOAT.create(nether(h), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                        boat.snapTo(c.getX(), c.getY(), c.getZ());
                        nether(h).addFreshEntity(boat);
                        h.assertTrue(c.startRiding(boat, true, true), "the cat should board the boat");
                        Result busy = PacketConductCat.request(owner, id, Action.TO_SELF);
                        h.assertTrue(busy == Result.BUSY, "a ridden or riding cat is busy, got " + busy + " passenger=" + c.isPassenger()
                                + " loaded=" + PacketConductCat.findLoaded(h.getLevel().getServer(), id) + " removed=" + c.getRemovalReason());
                        c.stopRiding();
                        boat.discard();

                        // Unloaded: only the owner may load its area.
                        dir(h).updateCat(c);
                        c.discard();
                        h.assertTrue(PacketConductCat.request(stranger, id, Action.TO_SELF) == Result.UNAUTHORIZED, "a stranger can't search for an unloaded cat");
                        h.assertTrue(PacketConductCat.request(friend, id, Action.TO_BED) == Result.UNAUTHORIZED, "a co-owner can't search for an unloaded cat");
                        h.assertFalse(PacketConductCat.Pending.isWaiting(id), "no search (and no chunk load) for a refused request");
                        h.assertTrue(PacketConductCat.request(owner, UUID.randomUUID(), Action.TO_SELF) == Result.NOT_FOUND, "an unknown cat is not found");
                        dir(h).forget(id);
                    } finally {
                        leave(h, owner);
                        leave(h, stranger);
                        leave(h, friend);
                        releasePad(h, pad);
                    }
                })
                .thenSucceed();
    }
}
