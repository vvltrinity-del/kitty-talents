package com.kittytalents.client.network;

import com.kittytalents.network.PacketHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client half of the mod's network channel. */
public final class ClientNetworking {
    private ClientNetworking() {}

    public static void init() {
        // Fabric runs play receivers on the client thread.
        ClientPlayNetworking.registerGlobalReceiver(PacketHandler.TO_CLIENT, (payload, ctx) -> payload.packet().handleClientPacket());
    }

    public static void send(PacketHandler.Payload payload) {
        if (ClientPlayNetworking.canSend(PacketHandler.TO_SERVER)) ClientPlayNetworking.send(payload);
    }
}
