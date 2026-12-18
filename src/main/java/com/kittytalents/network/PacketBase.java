package com.kittytalents.network;

import com.kittytalents.KittyTalents;
import com.kittytalents.core.perm.CatAction;
import com.kittytalents.core.perm.CatPermissions;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;

import javax.annotation.Nullable;

/**
 * Base for every Kitty Talents packet: decode (constructor) → validate → authorize ({@link CatPermissions}) → apply → sync.
 * <p>
 * Client-to-server packets implement {@link #handleServer}; it runs on the server thread and only for a real sender.
 * Client-bound packets implement {@link #handleClient}. Packets that arrive on the wrong side are dropped.
 * <p>
 * Server handlers should be written as a public static {@code apply(sender, ...)} that returns whether the request
 * was applied, so GameTests can feed it malicious values directly.
 */
public abstract class PacketBase {

    public abstract void toBytes(FriendlyByteBuf buf);

    /** Server side, main thread. {@code sender} is never null. */
    protected void handleServer(ServerPlayer sender) {
        KittyTalents.LOGGER.debug("[KT net] {} is client-bound; dropped a copy sent by {}", getClass().getSimpleName(), sender.getGameProfile().name());
    }

    /** Client side, main thread. Implementations call into client-only classes through DistExecutor. */
    protected void handleClient() {
    }

    /** Item stacks need registry access on the wire since 1.20.5; play packets always get a RegistryFriendlyByteBuf. */
    public static void writeItem(FriendlyByteBuf buf, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, stack);
    }

    public static ItemStack readItem(FriendlyByteBuf buf) {
        return ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }

    /** 1.20.1's FriendlyByteBuf#writeCollection (removed in 26.x): size, then each element. */
    public static <T> void writeList(FriendlyByteBuf buf, java.util.Collection<T> list, java.util.function.BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        for (T t : list) writer.accept(buf, t);
    }

    /** 1.20.1's FriendlyByteBuf#readList. */
    public static <T> java.util.List<T> readList(FriendlyByteBuf buf, java.util.function.Function<FriendlyByteBuf, T> reader) {
        int n = buf.readVarInt();
        java.util.List<T> list = new java.util.ArrayList<>(Math.min(n, 4096));
        for (int i = 0; i < n; i++) list.add(reader.apply(buf));
        return list;
    }

    /** 1.20.1's FriendlyByteBuf#writeMap. */
    public static <K, V> void writeMap(FriendlyByteBuf buf, java.util.Map<K, V> map, java.util.function.BiConsumer<FriendlyByteBuf, K> keyWriter,
                                       java.util.function.BiConsumer<FriendlyByteBuf, V> valueWriter) {
        buf.writeVarInt(map.size());
        map.forEach((k, v) -> { keyWriter.accept(buf, k); valueWriter.accept(buf, v); });
    }

    /** 1.20.1's FriendlyByteBuf#readMap (a HashMap). */
    public static <K, V> java.util.Map<K, V> readMap(FriendlyByteBuf buf, java.util.function.Function<FriendlyByteBuf, K> keyReader,
                                                   java.util.function.Function<FriendlyByteBuf, V> valueReader) {
        int n = buf.readVarInt();
        java.util.Map<K, V> map = new java.util.HashMap<>();
        for (int i = 0; i < n; i++) map.put(keyReader.apply(buf), valueReader.apply(buf));
        return map;
    }

    public final void handle(CustomPayloadEvent.Context ctx) {
        boolean toServer = ctx.isServerSide();
        ctx.enqueueWork(() -> {
            if (toServer) {
                ServerPlayer sender = ctx.getSender();
                if (sender != null) handleServer(sender);
            } else {
                handleClient();
            }
        });
        ctx.setPacketHandled(true);
    }

    // ------------------------------------------------------------------ shared validation helpers

    /**
     * Resolves and authorizes the cat named by a packet. Returns the cat when allowed, otherwise null after telling
     * the sender why (only for refusals a normal player can hit; tampered ids are dropped silently).
     */
    @Nullable
    public static TalentedCat authorize(ServerPlayer sender, int entityId, CatAction action) {
        CatPermissions.Access access = CatPermissions.check(sender, entityId, action);
        if (access.allowed()) return access.cat();
        explain(sender, access, action);
        return null;
    }

    static void explain(ServerPlayer sender, CatPermissions.Access access, CatAction action) {
        if (access.denial() == null) return;
        switch (access.denial()) {
            case NOT_ALLOWED -> {
                if (access.cat() != null && CatPermissions.roleOf(access.cat(), sender) == CatPermissions.Role.TRUSTED) {
                    sender.sendOverlayMessage(Component.translatable("message.kittytalents.perm.owner_only").withStyle(ChatFormatting.RED));
                }
            }
            case TOO_FAR -> sender.sendOverlayMessage(Component.translatable("message.kittytalents.perm.too_far").withStyle(ChatFormatting.RED));
            default -> { }
        }
        KittyTalents.LOGGER.debug("[KT net] refused {} from {}: {}", action, sender.getGameProfile().name(), access.denial());
    }

    /** Server strings: trimmed, no formatting codes or control characters, at most {@code maxLen} characters. */
    public static String cleanText(@Nullable String raw, int maxLen) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), maxLen));
        for (int i = 0; i < raw.length() && sb.length() < maxLen; i++) {
            char c = raw.charAt(i);
            if (c == '§') { i++; continue; } // drop the formatting code and its letter ("§cBob" -> "Bob")
            if (Character.isISOControl(c)) continue;
            sb.append(c);
        }
        return sb.toString().trim();
    }
}
