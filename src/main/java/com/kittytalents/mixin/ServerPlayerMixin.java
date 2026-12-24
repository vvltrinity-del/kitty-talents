package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    /** ServerPlayer#die doesn't call LivingEntity's: the death event again. */
    @WrapMethod(method = "die")
    private void kt$die(DamageSource source, Operation<Void> original) {
        if (!LivingHooks.death((ServerPlayer) (Object) this, source)) original.call(source);
    }

    /** The inventory a dying player drops counts as death loot. */
    @WrapOperation(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean kt$captureDrop(Level level, Entity drop, Operation<Boolean> original) {
        return LivingHooks.capture((ServerPlayer) (Object) this, drop) || original.call(level, drop);
    }

    @WrapMethod(method = "changeDimension")
    private Entity kt$changeDimension(DimensionTransition transition, Operation<Entity> original) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ServerLevel from = self.serverLevel();
        Entity arrived = original.call(transition);
        if (arrived != null && self.serverLevel() != from) {
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(self, from.dimension(), self.serverLevel().dimension()));
        }
        return arrived;
    }
}
