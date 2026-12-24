package com.kittytalents.loader.neoforge.network.registration;

import com.kittytalents.loader.neoforge.network.handling.IPayloadContext;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Registers packets with Fabric. Handlers run on the receiving side's main thread. */
public final class PayloadRegistrar {
    public record ClientBound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, BiConsumer<T, IPayloadContext> handler) {}

    /** Client-bound packets, for the client entry point to add its receivers. */
    public static final List<ClientBound<?>> CLIENT_BOUND = new ArrayList<>();

    public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                             BiConsumer<T, IPayloadContext> handler) {
        PayloadTypeRegistry.playC2S().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) ->
                handler.accept(payload, new IPayloadContext(PacketFlow.SERVERBOUND, ctx.player())));
    }

    public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                             BiConsumer<T, IPayloadContext> handler) {
        PayloadTypeRegistry.playS2C().register(type, codec);
        CLIENT_BOUND.add(new ClientBound<>(type, handler));
    }
}
