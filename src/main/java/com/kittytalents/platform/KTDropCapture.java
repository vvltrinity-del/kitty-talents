package com.kittytalents.platform;

import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Implemented by LivingEntity (mixin): the drop list while dropAllDeathLoot runs, else null. */
public interface KTDropCapture {
    @Nullable List<ItemEntity> kt$capturedDrops();
}
