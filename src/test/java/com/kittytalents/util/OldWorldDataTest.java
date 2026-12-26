package com.kittytalents.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** An older world's bases, Captain records and cat list on 26.3 (code audit, 2026-12-25). */
class OldWorldDataTest {
    @TempDir
    Path world;

    private static void write(Path file, int cats, boolean marked) throws Exception {
        ListTag list = new ListTag();
        for (int i = 0; i < cats; i++) {
            CompoundTag cat = new CompoundTag();
            cat.putInt("N", i);
            list.add(cat);
        }
        CompoundTag data = new CompoundTag(), root = new CompoundTag();
        data.put("Cats", list);
        if (marked) data.putBoolean("KittyTalentsOldWorldChecked", true);
        root.put("data", data);
        Files.createDirectories(file.getParent());
        NbtIo.writeCompressed(root, file);
    }

    private static int cats(Path file) throws Exception {
        return NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data").getListOrEmpty("Cats").size();
    }

    @Test
    void anOlderWorldKeepsItsData() throws Exception {
        Path old = world.resolve("data/cats.dat"), now = world.resolve("dimensions/minecraft/overworld/data/minecraft/cats.dat");
        assertFalse(NbtCompat.copyOldData(old, now), "a new world has nothing to take over");
        write(old, 3, false);
        assertTrue(NbtCompat.copyOldData(old, now));
        assertEquals(3, cats(now));
        assertEquals(3, cats(old), "the old file stays");
    }

    @Test
    void onlyAnEmptyFileFromBeforeTheFixIsReplaced() throws Exception {
        Path old = world.resolve("data/cats.dat"), now = world.resolve("dimensions/minecraft/overworld/data/minecraft/cats.dat");
        write(old, 3, false);
        write(now, 0, false);
        assertTrue(NbtCompat.copyOldData(old, now));
        write(now, 1, false);
        assertFalse(NbtCompat.copyOldData(old, now), "in use since");
        write(now, 0, true);
        assertFalse(NbtCompat.copyOldData(old, now), "emptied by the player");
        assertEquals(0, cats(now));
    }
}
