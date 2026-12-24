package com.kittytalents.loader.network;

import com.kittytalents.loader.server.ServerLifecycleHooks;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** Picks the players a packet goes to. */
public final class PacketDistributor<T> {
    public record TargetPoint(double x, double y, double z, double r2, ResourceKey<Level> dim) {
        public TargetPoint {
            r2 = r2 * r2;
        }
    }

    public record PacketTarget(Collection<ServerPlayer> players) {}

    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>(List::of);
    public static final PacketDistributor<Entity> TRACKING_ENTITY_AND_SELF = new PacketDistributor<>(entity -> {
        if (entity.level().isClientSide) return List.of();
        Set<ServerPlayer> players = new LinkedHashSet<>(PlayerLookup.tracking(entity));
        if (entity instanceof ServerPlayer self) players.add(self);
        return players;
    });
    public static final PacketDistributor<TargetPoint> NEAR = new PacketDistributor<>(p -> {
        var server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.getLevel(p.dim());
        return level == null ? List.of() : level.players().stream().filter(s -> s.distanceToSqr(p.x(), p.y(), p.z()) < p.r2()).toList();
    });

    private final Function<T, Collection<ServerPlayer>> players;

    private PacketDistributor(Function<T, Collection<ServerPlayer>> players) { this.players = players; }

    public PacketTarget with(Supplier<? extends T> input) { return new PacketTarget(players.apply(input.get())); }
}
