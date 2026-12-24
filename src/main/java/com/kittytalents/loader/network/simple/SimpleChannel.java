package com.kittytalents.loader.network.simple;

import com.kittytalents.loader.network.NetworkDirection;
import com.kittytalents.loader.network.NetworkEvent;
import com.kittytalents.loader.network.PacketDistributor;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Forge's packet channel over one Fabric channel: a packet's number, then its data. */
public final class SimpleChannel {
    private record Message<T>(Class<T> type, int id, NetworkDirection direction, Function<FriendlyByteBuf, T> decoder,
                              BiConsumer<T, FriendlyByteBuf> encoder, BiConsumer<T, Supplier<NetworkEvent.Context>> handler) {
        void handle(Object message, NetworkEvent.Context ctx) { handler.accept(type.cast(message), () -> ctx); }
    }

    /** Set by the client entry point. */
    public static Consumer<FriendlyByteBuf> toServer = b -> { throw new IllegalStateException("Not a client"); };

    private final ResourceLocation name;
    private final List<Message<?>> byId = new ArrayList<>();
    private final Map<Class<?>, Message<?>> byType = new HashMap<>();

    public SimpleChannel(ResourceLocation name) {
        this.name = name;
        ServerPlayNetworking.registerGlobalReceiver(name, (server, player, listener, buf, response) -> {
            Runnable packet = read(buf, new NetworkEvent.Context(NetworkDirection.PLAY_TO_SERVER, player));
            server.execute(packet);
        });
    }

    public ResourceLocation name() { return name; }

    /** Reads a packet on the network thread; the result handles it and belongs on the main thread. */
    public Runnable read(FriendlyByteBuf buf, NetworkEvent.Context ctx) {
        int id = buf.readVarInt();
        Message<?> m = id < 0 || id >= byId.size() ? null : byId.get(id);
        // A modified client could send a client-bound packet to the server.
        if (m == null || m.direction != ctx.direction()) throw new IllegalArgumentException("Unexpected packet " + id + " on " + name);
        Object message = m.decoder.apply(buf);
        return () -> m.handle(message, ctx);
    }

    @SuppressWarnings("unchecked")
    private <T> FriendlyByteBuf write(T message, NetworkDirection direction) {
        Message<T> m = (Message<T>) byType.get(message.getClass());
        if (m == null || m.direction != direction) throw new IllegalArgumentException(message.getClass() + " can't be sent " + direction);
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(m.id);
        m.encoder.accept(message, buf);
        return buf;
    }

    public void sendToServer(Object message) { toServer.accept(write(message, NetworkDirection.PLAY_TO_SERVER)); }

    public void sendTo(Object message, ServerPlayer player) { send(new PacketDistributor.PacketTarget(List.of(player)), message); }

    /** Players whose client can't read the packet (no mod, another version, fake players) are skipped. */
    public void send(PacketDistributor.PacketTarget target, Object message) {
        for (ServerPlayer player : target.players()) {
            if (canSend(player)) ServerPlayNetworking.send(player, name, write(message, NetworkDirection.PLAY_TO_CLIENT));
        }
    }

    public boolean canSend(ServerPlayer player) { return player.connection != null && ServerPlayNetworking.canSend(player, name); }

    public <T> Builder<T> messageBuilder(Class<T> type, int id, NetworkDirection direction) { return new Builder<>(type, id, direction); }

    public final class Builder<T> {
        private final Class<T> type;
        private final int id;
        private final NetworkDirection direction;
        private Function<FriendlyByteBuf, T> decoder;
        private BiConsumer<T, FriendlyByteBuf> encoder;
        private BiConsumer<T, Supplier<NetworkEvent.Context>> handler;

        private Builder(Class<T> type, int id, NetworkDirection direction) {
            this.type = type;
            this.id = id;
            this.direction = direction;
        }

        public Builder<T> decoder(Function<FriendlyByteBuf, T> decoder) { this.decoder = decoder; return this; }
        public Builder<T> encoder(BiConsumer<T, FriendlyByteBuf> encoder) { this.encoder = encoder; return this; }
        public Builder<T> consumerMainThread(BiConsumer<T, Supplier<NetworkEvent.Context>> handler) { this.handler = handler; return this; }

        public void add() {
            if (id != byId.size()) throw new IllegalStateException("Packets are numbered in order: " + type + " is " + id + ", expected " + byId.size());
            Message<T> m = new Message<>(type, id, direction, decoder, encoder, handler);
            byId.add(m);
            byType.put(type, m);
        }
    }
}
