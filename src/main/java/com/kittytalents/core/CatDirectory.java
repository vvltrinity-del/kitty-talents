package com.kittytalents.core;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class CatDirectory extends SavedData {
    public static final net.minecraft.world.level.saveddata.SavedDataType<CatDirectory> TYPE =
            com.kittytalents.util.NbtCompat.savedData("kittytalents_cats", CatDirectory::new, CatDirectory::load, CatDirectory::save);

    public static class Entry {
        public UUID catUUID;
        public UUID ownerUUID;
        public String name;
        public String dimension;
        public BlockPos pos;
        public BlockPos bedPos;
        public String bedDimension;
        public long lastSeenTick;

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
            com.kittytalents.util.NbtCompat.putUUID(tag, "CatUUID", catUUID);
            if (ownerUUID != null) com.kittytalents.util.NbtCompat.putUUID(tag, "OwnerUUID", ownerUUID);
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
            return tag;
        }

        public static Entry load(CompoundTag tag) {
            UUID catUUID = com.kittytalents.util.NbtCompat.getUUID(tag, "CatUUID");
            UUID ownerUUID = com.kittytalents.util.NbtCompat.hasUUID(tag, "OwnerUUID") ? com.kittytalents.util.NbtCompat.getUUID(tag, "OwnerUUID") : null;
            String name = tag.getStringOr("Name", "");
            String dim = tag.getStringOr("Dim", "");
            BlockPos pos = tag.contains("X") ? new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0)) : null;
            BlockPos bedPos = tag.contains("BedX") ? new BlockPos(tag.getIntOr("BedX", 0), tag.getIntOr("BedY", 0), tag.getIntOr("BedZ", 0)) : null;
            String bedDim = tag.getStringOr("BedDim", "");
            Entry e = new Entry(catUUID, ownerUUID, name, dim, pos, bedPos, bedDim);
            e.lastSeenTick = tag.getLongOr("LastSeen", 0L);
            return e;
        }
    }

    private final Map<UUID, Entry> entries = new HashMap<>();

    public static CatDirectory get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static CatDirectory load(CompoundTag tag) {
        CatDirectory dir = new CatDirectory();
        ListTag list = tag.getListOrEmpty("Cats");
        for (int i = 0; i < list.size(); i++) {
            Entry e = Entry.load(list.getCompoundOrEmpty(i));
            dir.entries.put(e.catUUID, e);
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

    public void updateCat(TalentedCat cat) {
        UUID owner = cat.getOwnerUUID();
        if (owner == null) return;
        String name = cat.getName().getString();
        String dim = cat.level().dimension().identifier().toString();
        BlockPos pos = cat.blockPosition();
        BlockPos bedPos = cat.getHomeBedPos();
        String bedDim = cat.getHomeBedDimension();
        Entry e = entries.computeIfAbsent(cat.getUUID(), id -> new Entry(id, owner, name, dim, pos, bedPos, bedDim));
        e.ownerUUID = owner;
        e.name = name;
        e.dimension = dim;
        e.pos = pos;
        e.bedPos = bedPos;
        e.bedDimension = bedDim;
        e.lastSeenTick = cat.level().getGameTime();
        setDirty();
    }

    /** Every known cat (5.0 safe removal reaches unloaded ones through this). */
    public List<Entry> all() {
        return List.copyOf(entries.values());
    }

    public List<Entry> getCatsForOwner(UUID ownerUUID) {
        List<Entry> result = new ArrayList<>();
        for (Entry e : entries.values()) {
            if (ownerUUID.equals(e.ownerUUID)) {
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
