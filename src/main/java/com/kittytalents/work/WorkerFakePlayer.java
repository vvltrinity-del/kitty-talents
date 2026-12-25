package com.kittytalents.work;

import com.kittytalents.config.KittyTalentsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Block breaking and placing for worker cats.
 * <p>
 * Minecraft 26.3 port: Forge 66 has no FakePlayer, so workers no longer raise the player break/place events that claim
 * and protection mods listen to. The {@code allowWorkerBlockBreaking} config still turns all of it off, and workers
 * never break unbreakable blocks.
 */
public final class WorkerFakePlayer {
    private WorkerFakePlayer() {}

    /** A melon or pumpkin. */
    public static boolean isStemFruit(BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.PUMPKIN) || state.is(net.minecraft.world.level.block.Blocks.MELON);
    }

    /**
     * The "age" of a plant that is ripe at its highest age, or null. Stems, sugar cane, cactus, saplings and bamboo have an
     * age too, but it only counts towards their next growth: harvesting them there just destroys them.
     */
    @Nullable
    public static net.minecraft.world.level.block.state.properties.IntegerProperty cropAge(BlockState state) {
        Block b = state.getBlock();
        if (b instanceof net.minecraft.world.level.block.StemBlock || b instanceof net.minecraft.world.level.block.AttachedStemBlock
                || b instanceof net.minecraft.world.level.block.SaplingBlock || b instanceof net.minecraft.world.level.block.SugarCaneBlock
                || b instanceof net.minecraft.world.level.block.CactusBlock) return null;
        if (!(b instanceof net.minecraft.world.level.block.VegetationBlock) && !state.is(net.minecraft.tags.BlockTags.CROPS)) return null;
        for (net.minecraft.world.level.block.state.properties.Property<?> prop : state.getProperties()) {
            if (prop.getName().equals("age") && prop instanceof net.minecraft.world.level.block.state.properties.IntegerProperty age) return age;
        }
        return null;
    }

    public static boolean canBreakBlock(ServerLevel level, BlockPos pos, @Nullable UUID ownerUUID) {
        if (!KittyTalentsConfig.COMMON.allowWorkerBlockBreaking.get()) return false;
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    public static List<ItemStack> breakBlockAndCollectDrops(ServerLevel level, BlockPos pos, @Nullable UUID ownerUUID, ItemStack tool) {
        if (!canBreakBlock(level, pos, ownerUUID)) return Collections.emptyList();
        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, be, null, tool);
        level.destroyBlock(pos, false);
        return drops;
    }

    public static boolean placeBlock(ServerLevel level, BlockPos pos, BlockState newState, @Nullable UUID ownerUUID) {
        if (!KittyTalentsConfig.COMMON.allowWorkerBlockBreaking.get()) return false;
        return level.setBlock(pos, newState, Block.UPDATE_ALL);
    }
}
