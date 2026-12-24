package com.kittytalents.loader.neoforge.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public final class PacketDistributor {
    private PacketDistributor() {}

    /** Set by the client entry point. */
    public static Consumer<CustomPacketPayload> toServer = p -> { throw new IllegalStateException("Not a client"); };

    public static void sendToServer(CustomPacketPayload payload) { toServer.accept(payload); }

    /** Players whose client can't read the packet (no mod, fake players) are skipped. */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (canSend(player, payload.type())) ServerPlayNetworking.send(player, payload);
    }

    public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && ServerPlayNetworking.canSend(player, type);
    }

    /** To the players who can see the entity, not to the entity itself when it is a player. */
    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload) {
        for (ServerPlayer p : PlayerLookup.tracking(entity)) if (p != entity) sendToPlayer(p, payload);
    }

    public static void sendToAllPlayers(CustomPacketPayload payload) {
        var server = com.kittytalents.loader.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) for (ServerPlayer p : PlayerLookup.all(server)) sendToPlayer(p, payload);
    }

    public static void sendToPlayersNear(ServerLevel level, @Nullable ServerPlayer excluded, double x, double y, double z, double radius,
                                         CustomPacketPayload payload) {
        for (ServerPlayer p : PlayerLookup.world(level)) {
            if (p != excluded && p.distanceToSqr(x, y, z) < radius * radius) sendToPlayer(p, payload);
        }
    }
}
