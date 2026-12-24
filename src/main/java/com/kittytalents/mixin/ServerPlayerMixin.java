package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.player.PlayerEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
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
    private Entity kt$changeDimension(ServerLevel destination, Operation<Entity> original) {
        ServerLevel from = ((ServerPlayer) (Object) this).serverLevel();
        Entity arrived = original.call(destination);
        kt$changedFrom(from);
        return arrived;
    }

    /** Commands and mods move players between dimensions with this one. */
    @WrapMethod(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V")
    private void kt$teleportTo(ServerLevel destination, double x, double y, double z, float yaw, float pitch, Operation<Void> original) {
        ServerLevel from = ((ServerPlayer) (Object) this).serverLevel();
        original.call(destination, x, y, z, yaw, pitch);
        kt$changedFrom(from);
    }

    @Unique
    private void kt$changedFrom(ServerLevel from) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.serverLevel() != from) {
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(self, from.dimension(), self.serverLevel().dimension()));
        }
    }
}
