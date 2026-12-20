package com.kittytalents.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import com.kittytalents.platform.KTDropCapture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** While a living entity drops its death loot, the item entities go to its drop list instead of the world. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @WrapOperation(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean kt$captureDrop(ServerLevel level, Entity entity, Operation<Boolean> original) {
        if (this instanceof KTDropCapture capture && entity instanceof ItemEntity item) {
            var list = capture.kt$capturedDrops();
            if (list != null) {
                list.add(item);
                return true;
            }
        }
        return original.call(level, entity);
    }
}
