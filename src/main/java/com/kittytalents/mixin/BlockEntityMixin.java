package com.kittytalents.mixin;

import com.kittytalents.loader.ext.BlockEntityExt;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin implements BlockEntityExt {
}
