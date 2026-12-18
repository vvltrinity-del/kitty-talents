package com.kittytalents.mixin;

import com.kittytalents.platform.FabricHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Marks entities added fresh (spawned) so the join event can tell them from ones loaded with a chunk. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @WrapMethod(method = "addEntity")
    private boolean kt$addFresh(Entity entity, Operation<Boolean> original) {
        return FabricHooks.addingFresh(() -> original.call(entity));
    }

    @WrapMethod(method = "addPlayer")
    private void kt$addPlayer(ServerPlayer player, Operation<Void> original) {
        FabricHooks.addingFresh(() -> { original.call(player); return true; });
    }
}
