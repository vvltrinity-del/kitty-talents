package com.kittytalents.util;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Bridges the mod's CompoundTag-based save code to Minecraft 26.x storage. Entities and block entities save through
 * ValueOutput/ValueInput now; {@link #write} and {@link #read} move a whole CompoundTag in and out of them with the
 * same flat keys as before, so the saved layout is unchanged. UUIDs and block positions keep their 1.20.1 formats.
 */
public final class NbtCompat {
    private NbtCompat() {}

    private static final MapCodec<CompoundTag> WHOLE = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    public static void write(ValueOutput out, CompoundTag tag) {
        if (!tag.isEmpty()) out.store(WHOLE, tag);
    }

    public static CompoundTag read(ValueInput in) {
        return in.read(WHOLE).orElseGet(CompoundTag::new);
    }

    /**
     * Registry access for saving item stacks (ItemStackHandler#serializeNBT needs it since 1.20.5). Falls back to the
     * running server's when a block entity has no level yet.
     */
    public static net.minecraft.core.HolderLookup.Provider registries(net.minecraft.world.level.@Nullable Level level) {
        if (level != null) return level.registryAccess();
        return registries();
    }

    /** Set by the client at setup: the connected level's registries (a client has no server in multiplayer). */
    public static java.util.function.Supplier<net.minecraft.core.HolderLookup.@Nullable Provider> clientRegistries = () -> null;

    /** The running server's registries, else the client level's. */
    public static net.minecraft.core.HolderLookup.Provider registries() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        var client = clientRegistries.get();
        return client != null ? client : net.minecraft.core.RegistryAccess.EMPTY;
    }

    public static CompoundTag saveItem(net.minecraft.world.item.ItemStack stack) { return saveItem(stack, registries()); }

    public static net.minecraft.world.item.ItemStack loadItem(CompoundTag tag) { return loadItem(tag, registries()); }

    /** An entity's save data without its id (1.20.1's Entity#saveWithoutId(new CompoundTag())). */
    public static CompoundTag saveEntity(net.minecraft.world.entity.Entity entity) {
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(out);
        return out.buildResult();
    }

    /** Loads save data into an existing entity (1.20.1's Entity#load(CompoundTag)). */
    public static void loadEntity(net.minecraft.world.entity.Entity entity, CompoundTag tag) {
        entity.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }

    /** Item stack to NBT (1.20.1's ItemStack#save); empty stacks give an empty tag. */
    public static CompoundTag saveItem(net.minecraft.world.item.ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        if (stack.isEmpty()) return new CompoundTag();
        return (CompoundTag) net.minecraft.world.item.ItemStack.CODEC.encodeStart(
                registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack).getOrThrow();
    }

    /** NBT to item stack (1.20.1's ItemStack.of); bad or empty tags give ItemStack.EMPTY. */
    public static net.minecraft.world.item.ItemStack loadItem(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (tag == null || tag.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        return net.minecraft.world.item.ItemStack.CODEC.parse(
                registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag).result()
                .orElse(net.minecraft.world.item.ItemStack.EMPTY);
    }

    /**
     * World saved data kept as a plain CompoundTag (1.20.1's SavedData#save / load pair). The file keeps its old name
     * under data/ (e.g. kittytalents_bases.dat).
     */
    public static <T extends net.minecraft.world.level.saveddata.SavedData> net.minecraft.world.level.saveddata.SavedDataType<T> savedData(
            String fileName, java.util.function.Supplier<T> fresh, java.util.function.Function<CompoundTag, T> load,
            java.util.function.BiFunction<T, CompoundTag, CompoundTag> save) {
        return new net.minecraft.world.level.saveddata.SavedDataType<>(net.minecraft.resources.Identifier.withDefaultNamespace(fileName), fresh,
                CompoundTag.CODEC.xmap(load, t -> save.apply(t, new CompoundTag())), null);
    }

    public static boolean hasUUID(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC).isPresent();
    }

    public static @Nullable UUID getUUID(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC).orElse(null);
    }

    public static void putUUID(CompoundTag tag, String key, UUID id) {
        tag.store(key, UUIDUtil.CODEC, id);
    }

    /** Same {X, Y, Z} compound that 1.20.1's NbtUtils.writeBlockPos wrote. */
    public static CompoundTag writeBlockPos(BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putInt("X", pos.getX());
        t.putInt("Y", pos.getY());
        t.putInt("Z", pos.getZ());
        return t;
    }

    public static BlockPos readBlockPos(CompoundTag t) {
        return new BlockPos(t.getIntOr("X", 0), t.getIntOr("Y", 0), t.getIntOr("Z", 0));
    }
}
