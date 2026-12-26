package com.kittytalents.core;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.util.NbtCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Where every tamed Talented Cat is, and (6.1) a full copy of each cat as it was last saved, so the Producer Stick can
 * summon a cat from any dimension and rebuild one whose dimension is gone.
 *
 * <p>The snapshot is the cat's own {@code saveWithoutId} output, taken every time the cat is serialised (chunk save,
 * unload, dimension change, Cat Carrier, Habitat) and on {@link #updateCat}. One snapshot per cat; an entry is dropped
 * when its cat dies or is no longer tamed.
 *
 * <p>{@link Entry#generation} tombstones old copies: a rebuild bumps it and writes it into the new cat, and a cat that
 * loads with an older generation is a stale copy and is discarded on join.
 */
public class CatDirectory extends SavedData {
    public static final String DATA_NAME = "kittytalents_cats";
    /** The generation counter written into the cat's own NBT. */
    public static final String KEY_GENERATION = "KTGeneration";

    public static final net.minecraft.world.level.saveddata.SavedDataType<CatDirectory> TYPE =
            NbtCompat.savedData(DATA_NAME, CatDirectory::new, CatDirectory::load, CatDirectory::save);

    public static class Entry {
        public UUID catUUID;
        public UUID ownerUUID;
        public String name;
        public String dimension;
        public BlockPos pos;
        public BlockPos bedPos;
        public String bedDimension;
        public long lastSeenTick;
        /** The cat as it was last saved ({@code saveWithoutId}, minus "id" and "Passengers"); null before the first save. */
        @Nullable public CompoundTag snapshot;
        /** Game time (overworld) of the snapshot. */
        public long snapshotTick;
        /** Bumped by every rebuild; a loaded cat with a lower one is a stale copy. */
        public long generation;
        /** Non-empty while the cat lives inside an item or block ("Cat Carrier", "Habitat") rather than as an entity. */
        public String heldIn = "";
        /** A rebuilt cat that has since died: kept as uuid + generation only, so older copies stay tombstoned. */
        public boolean retired;

        public Entry(UUID catUUID, UUID ownerUUID, String name, String dimension, BlockPos pos, BlockPos bedPos, String bedDimension) {
            this.catUUID = catUUID;
            this.ownerUUID = ownerUUID;
            this.name = name != null && !name.isBlank() ? name : "Cat";
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
            this.pos = pos;
            this.bedPos = bedPos;
            this.bedDimension = bedDimension != null ? bedDimension : "";
            this.lastSeenTick = 0;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            NbtCompat.putUUID(tag, "CatUUID", catUUID);
            if (ownerUUID != null) NbtCompat.putUUID(tag, "OwnerUUID", ownerUUID);
            tag.putString("Name", name);
            tag.putString("Dim", dimension);
            if (pos != null) {
                tag.putInt("X", pos.getX());
                tag.putInt("Y", pos.getY());
                tag.putInt("Z", pos.getZ());
            }
            if (bedPos != null) {
                tag.putInt("BedX", bedPos.getX());
                tag.putInt("BedY", bedPos.getY());
                tag.putInt("BedZ", bedPos.getZ());
            }
            tag.putString("BedDim", bedDimension);
            tag.putLong("LastSeen", lastSeenTick);
            if (snapshot != null) {
                tag.put("Snapshot", snapshot.copy());
                tag.putLong("SnapshotTick", snapshotTick);
            }
            tag.putLong("Generation", generation);
            if (!heldIn.isEmpty()) tag.putString("HeldIn", heldIn);
            if (retired) tag.putBoolean("Retired", true);
            return tag;
        }

        public static Entry load(CompoundTag tag) {
            UUID catUUID = NbtCompat.getUUID(tag, "CatUUID");
            UUID ownerUUID = NbtCompat.hasUUID(tag, "OwnerUUID") ? NbtCompat.getUUID(tag, "OwnerUUID") : null;
            String name = tag.getStringOr("Name", "");
            String dim = tag.getStringOr("Dim", "");
            BlockPos pos = tag.contains("X") ? new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0)) : null;
            BlockPos bedPos = tag.contains("BedX") ? new BlockPos(tag.getIntOr("BedX", 0), tag.getIntOr("BedY", 0), tag.getIntOr("BedZ", 0)) : null;
            String bedDim = tag.getStringOr("BedDim", "");
            Entry e = new Entry(catUUID, ownerUUID, name, dim, pos, bedPos, bedDim);
            e.lastSeenTick = tag.getLongOr("LastSeen", 0L);
            if (tag.contains("Snapshot")) {
                CompoundTag snap = tag.getCompoundOrEmpty("Snapshot");
                if (!snap.isEmpty()) {
                    e.snapshot = snap.copy();
                    e.snapshotTick = tag.getLongOr("SnapshotTick", 0L);
                }
            }
            e.generation = tag.getLongOr("Generation", 0L);
            e.heldIn = tag.getStringOr("HeldIn", "");
            e.retired = tag.getBooleanOr("Retired", false);
            return e;
        }
    }

    private final Map<UUID, Entry> entries = new HashMap<>();

    public static CatDirectory get(ServerLevel level) {
        return NbtCompat.worldData(level.getServer(), TYPE);
    }

    /** 6.1.3 also listed kittens that were still on the way. They were never in the world, so their place is exactly 0, 0, 0. */
    private static boolean isUnborn(Entry e) {
        if (e.snapshot == null || e.generation > 0 || !e.heldIn.isEmpty()) return false;
        ListTag at = e.snapshot.getListOrEmpty("Pos");
        return at.size() == 3 && at.getDoubleOr(0, 1.0D) == 0.0D && at.getDoubleOr(1, 1.0D) == 0.0D && at.getDoubleOr(2, 1.0D) == 0.0D;
    }

    public static CatDirectory load(CompoundTag tag) {
        CatDirectory dir = new CatDirectory();
        ListTag list = tag.getListOrEmpty("Cats");
        for (int i = 0; i < list.size(); i++) {
            Entry e = Entry.load(list.getCompoundOrEmpty(i));
            if (isUnborn(e)) continue;
            if (e.catUUID != null) dir.entries.put(e.catUUID, e);
        }
        return dir;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry e : entries.values()) {
            list.add(e.save());
        }
        tag.put("Cats", list);
        return tag;
    }

    /** Refreshes the cat's entry and its full snapshot via {@link NbtCompat#saveEntity}. */
    public void updateCat(TalentedCat cat) {
        if (cat.getOwnerUUID() == null) {
            forget(cat.getUUID());
            return;
        }
        if (isStale(cat)) return;
        recordSave(cat, NbtCompat.saveEntity(cat));
    }

    /** Refreshes where the cat is without serialising it (cheap; used when a cat joins a level). */
    public void updateLocation(TalentedCat cat) {
        UUID owner = cat.getOwnerUUID();
        if (owner == null) {
            forget(cat.getUUID());
            return;
        }
        if (isStale(cat)) return;
        Entry e = entryFor(cat, owner);
        e.heldIn = "";
        e.lastSeenTick = overworldTime(cat);
        setDirty();
    }

    /**
     * Called with the cat's freshly written NBT every time it is serialised on the server. Keeps the snapshot equal to
     * what was just written (to disk, a Carrier or a Habitat).
     */
    public void recordSave(TalentedCat cat, CompoundTag saved) {
        UUID owner = cat.getOwnerUUID();
        if (owner == null) {
            forget(cat.getUUID());
            return;
        }
        if (isStale(cat)) return;
        Entry e = entryFor(cat, owner);
        CompoundTag snap = saved.copy();
        snap.remove("id");
        snap.remove("Passengers");
        e.snapshot = snap;
        e.snapshotTick = overworldTime(cat);
        e.lastSeenTick = e.snapshotTick;
        setDirty();
    }

    private static long overworldTime(Entity cat) {
        if (cat.level() instanceof ServerLevel sl) return sl.getServer().overworld().getGameTime();
        return cat.level().getGameTime();
    }

    private Entry entryFor(TalentedCat cat, UUID owner) {
        String name = cat.getName().getString();
        String dim = cat.level().dimension().identifier().toString();
        BlockPos pos = cat.blockPosition();
        BlockPos bedPos = cat.getHomeBedPos();
        String bedDim = cat.getHomeBedDimension();
        Entry e = entries.computeIfAbsent(cat.getUUID(), id -> new Entry(id, owner, name, dim, pos, bedPos, bedDim));
        e.ownerUUID = owner;
        e.retired = false;
        e.name = name != null && !name.isBlank() ? name : "Cat";
        e.dimension = dim;
        e.pos = pos;
        e.bedPos = bedPos;
        e.bedDimension = bedDim != null ? bedDim : "";
        return e;
    }

    /** Marks the cat as stored in an item or block (its snapshot was just taken by that store). */
    public void markHeld(UUID catUUID, String holder) {
        Entry e = entries.get(catUUID);
        if (e == null) return;
        e.heldIn = holder == null ? "" : holder;
        setDirty();
    }

    /** True if this cat is an older copy of a cat that has since been rebuilt. */
    public boolean isStale(TalentedCat cat) {
        Entry e = entries.get(cat.getUUID());
        return e != null && cat.getGeneration() < e.generation;
    }

    /**
     * Drops a cat's entry and snapshot (it died, or is no longer tamed). A cat that was ever rebuilt keeps a bare
     * tombstone (uuid and generation, no snapshot or owner) so a copy saved before the rebuild can never come back.
     */
    public void forget(UUID catUUID) {
        Entry e = entries.get(catUUID);
        if (e == null) return;
        if (e.generation > 0) {
            if (e.retired) return;
            e.retired = true;
            e.snapshot = null;
            e.ownerUUID = null;
            e.pos = null;
            e.bedPos = null;
            e.heldIn = "";
        } else {
            entries.remove(catUUID);
        }
        setDirty();
    }

    /** Raises the generation for a rebuild and returns it; every copy saved before now becomes stale. */
    public long nextGeneration(UUID catUUID) {
        Entry e = entries.get(catUUID);
        if (e == null) throw new IllegalStateException("No directory entry for " + catUUID);
        e.generation++;
        setDirty();
        return e.generation;
    }

    /** Every known cat (5.0 safe removal reaches unloaded ones through this). */
    public List<Entry> all() {
        return List.copyOf(entries.values());
    }

    public List<Entry> getCatsForOwner(UUID ownerUUID) {
        List<Entry> result = new ArrayList<>();
        for (Entry e : entries.values()) {
            if (!e.retired && ownerUUID.equals(e.ownerUUID)) {
                result.add(e);
            }
        }
        return result;
    }

    @Nullable
    public Entry getEntry(UUID catUUID) {
        return entries.get(catUUID);
    }
}
