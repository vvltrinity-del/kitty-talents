package com.kittytalents.loader.neoforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public record BlockSnapshot(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos, BlockState state) {
    public static BlockSnapshot create(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos) {
        return new BlockSnapshot(dimension, level, pos.immutable(), level.getBlockState(pos));
    }
}
