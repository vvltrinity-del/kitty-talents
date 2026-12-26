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
        var server = com.kittytalents.platform.Platform.getCurrentServer();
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
     * World saved data kept as a plain CompoundTag (1.20.1's SavedData#save / load pair). Get it with {@link #worldData}.
     */
    public static <T extends net.minecraft.world.level.saveddata.SavedData> net.minecraft.world.level.saveddata.SavedDataType<T> savedData(
            String fileName, java.util.function.Supplier<T> fresh, java.util.function.Function<CompoundTag, T> load,
            java.util.function.BiFunction<T, CompoundTag, CompoundTag> save) {
        return new net.minecraft.world.level.saveddata.SavedDataType<>(net.minecraft.resources.Identifier.withDefaultNamespace(fileName), fresh,
                CompoundTag.CODEC.xmap(load, t -> marked(save.apply(t, new CompoundTag()))), null);
    }

    private static final java.util.Map<net.minecraft.server.MinecraftServer, java.util.Set<net.minecraft.resources.Identifier>> CHECKED = new java.util.WeakHashMap<>();

    /**
     * The overworld's saved data of this type. Up to 1.21 it was in {@code <world>/data/<name>.dat}; 26.x looks in
     * {@code dimensions/minecraft/overworld/data/minecraft} and moves only vanilla's own files, so an older world lost its
     * bases, Captain records and cat list. The old file is copied over the first time, and stays where it is.
     */
    public static <T extends net.minecraft.world.level.saveddata.SavedData> T worldData(
            net.minecraft.server.MinecraftServer server, net.minecraft.world.level.saveddata.SavedDataType<T> type) {
        if (CHECKED.computeIfAbsent(server, k -> new java.util.HashSet<>()).add(type.id())) {
            java.nio.file.Path world = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
            String file = type.id().getPath() + ".dat";
            copyOldData(world.resolve("data").resolve(file),
                    world.resolve("dimensions/minecraft/overworld/data").resolve(type.id().getNamespace()).resolve(file));
        }
        return server.overworld().getDataStorage().computeIfAbsent(type);
    }

    /** Also when the new file holds nothing: 6.1.3 wrote an empty one the first time it opened an older world. */
    static boolean copyOldData(java.nio.file.Path old, java.nio.file.Path now) {
        try {
            if (!java.nio.file.Files.isRegularFile(old) || java.nio.file.Files.exists(now) && !holdsNothing(now)) return false;
            java.nio.file.Files.createDirectories(now.getParent());
            java.nio.file.Files.copy(old, now, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            com.kittytalents.KittyTalents.LOGGER.info("[Kitty Talents] Took over {} from the older version of this world", old.getFileName());
            return true;
        } catch (java.io.IOException e) {
            com.kittytalents.KittyTalents.LOGGER.error("[Kitty Talents] Could not take over {} from the older version of this world", old, e);
            return false;
        }
    }

    /** True for a file 6.1.3 wrote without any entry. Later files carry {@link #MARK}: empty there means emptied by the player. */
    private static boolean holdsNothing(java.nio.file.Path file) throws java.io.IOException {
        CompoundTag data = net.minecraft.nbt.NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data");
        if (data.contains(MARK)) return false;
        for (String key : data.keySet()) {
            var value = data.get(key);
            if (value instanceof net.minecraft.nbt.CollectionTag list && !list.isEmpty() || value instanceof CompoundTag t && !t.isEmpty()) return false;
        }
        return true;
    }

    private static final String MARK = "KittyTalentsOldWorldChecked";

    private static CompoundTag marked(CompoundTag tag) {
        tag.putBoolean(MARK, true);
        return tag;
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
