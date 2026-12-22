package com.kittytalents.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;

/** Block positions in saves, in the {X, Y, Z} form 1.20.1 wrote (vanilla changed its own to an int array). */
public final class NbtPos {
    private NbtPos() {}

    public static CompoundTag write(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        return tag;
    }

    public static BlockPos read(CompoundTag tag) {
        return new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
    }

    @Nullable
    public static BlockPos read(CompoundTag tag, String key) {
        return tag.contains(key, Tag.TAG_COMPOUND) ? read(tag.getCompound(key)) : null;
    }
}
