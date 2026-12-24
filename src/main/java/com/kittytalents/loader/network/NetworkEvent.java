package com.kittytalents.loader.network;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class NetworkEvent {
    private NetworkEvent() {}

    /** Which way a packet went and who sent it. Handlers already run on the receiving side's main thread. */
    public record Context(NetworkDirection direction, @Nullable ServerPlayer sender) {
        public NetworkDirection getDirection() { return direction; }
        /** The sending player; null on the client. */
        @Nullable public ServerPlayer getSender() { return sender; }
        public void enqueueWork(Runnable work) { work.run(); }
        public void setPacketHandled(boolean handled) {}
    }
}
