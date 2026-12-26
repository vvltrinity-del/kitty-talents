package com.kittytalents.network;

import com.kittytalents.KittyTalents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The mod's network channel: one payload type per direction ({@code kittytalents:main_c2s} and
 * {@code kittytalents:main_s2c}) that carries a packet id and the packet's bytes. The registration order below is the
 * wire id, so append new packets at the end. Bump {@link #PROTOCOL_VERSION} whenever a packet's format changes.
 */
public class PacketHandler {
    private static final int PROTOCOL_VERSION = 7; // 5: Minecraft 26.3; 6: 6.0 cinematics/emotes + 6.1 conduct list; 7: 6.1.3

    public static final CustomPacketPayload.Type<Payload> TO_SERVER =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "main_c2s"));
    public static final CustomPacketPayload.Type<Payload> TO_CLIENT =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "main_s2c"));

    private static final List<Function<FriendlyByteBuf, ? extends PacketBase>> DECODERS = new ArrayList<>();
    private static final Map<Class<?>, Integer> IDS = new HashMap<>();

    /** A packet on the wire: its id, then its bytes. */
    public record Payload(Type<Payload> channel, PacketBase packet) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return channel;
        }
    }

    private static StreamCodec<RegistryFriendlyByteBuf, Payload> codec(CustomPacketPayload.Type<Payload> type) {
        return StreamCodec.of((buf, payload) -> {
            Integer id = IDS.get(payload.packet().getClass());
            if (id == null) throw new IllegalArgumentException("Unregistered packet " + payload.packet().getClass().getName());
            buf.writeVarInt(id);
            payload.packet().toBytes(buf);
        }, buf -> {
            int id = buf.readVarInt();
            if (id < 0 || id >= DECODERS.size()) throw new IllegalArgumentException("Unknown Kitty Talents packet id " + id);
            return new Payload(type, DECODERS.get(id).apply(buf));
        });
    }


    private static void register() {
        if (!DECODERS.isEmpty()) return;
        toServer(PacketTrainTalent.class, PacketTrainTalent::new);
        toServer(PacketChangeCatMode.class, PacketChangeCatMode::new);
        toServer(PacketOpenCatPack.class, PacketOpenCatPack::new);
        toServer(PacketRenameCat.class, PacketRenameCat::new);
        toServer(PacketChangeCatSkin.class, PacketChangeCatSkin::new);
        toServer(PacketRespecTalents.class, PacketRespecTalents::new);
        toServer(PacketEquipCatItem.class, PacketEquipCatItem::new);
        toServer(PacketManageTrust.class, PacketManageTrust::new);
        toClient(PacketSyncTrustedPlayers.class, PacketSyncTrustedPlayers::new);
        toServer(PacketSetCatLoadout.class, PacketSetCatLoadout::new);
        toClient(PacketSyncCatLoadout.class, PacketSyncCatLoadout::new);
        toClient(PacketSyncCatEquipment.class, PacketSyncCatEquipment::new);
        toServer(PacketWhistleCommand.class, PacketWhistleCommand::new);
        toServer(PacketChangeCatGender.class, PacketChangeCatGender::new);
        toServer(PacketChangeCollarColor.class, PacketChangeCollarColor::new);
        toServer(PacketTwineAction.class, PacketTwineAction::new);
        toClient(PacketSyncTwine.class, PacketSyncTwine::new);
        toServer(PacketTwineInput.class, PacketTwineInput::new);
        toClient(PacketSyncTalents.class, PacketSyncTalents::new);
        toServer(PacketTeamCommand.class, PacketTeamCommand::new);
        toServer(PacketSetCatJob.class, PacketSetCatJob::new);
        toServer(PacketHandsFree.class, PacketHandsFree::new);
        toServer(PacketRequestConductList.class, PacketRequestConductList::new);
        toClient(PacketSyncConductList.class, PacketSyncConductList::new);
        toServer(PacketConductCat.class, PacketConductCat::new);
        toClient(PacketSyncCatStats.class, PacketSyncCatStats::new);
        toClient(PacketSyncSkins.class, PacketSyncSkins::new);
        toClient(PacketSyncTuning.class, PacketSyncTuning::new);
        toClient(PacketSyncTwineBodies.class, PacketSyncTwineBodies::new);
        toServer(PacketCaptain.class, PacketCaptain::new);
        toClient(PacketSyncBaseAreas.class, PacketSyncBaseAreas::new);
        toServer(PacketBaseAreaAction.class, PacketBaseAreaAction::new);
        toServer(PacketPromoteRole.class, PacketPromoteRole::new);
        toClient(PacketCinematicEvent.class, PacketCinematicEvent::new);
        toServer(PacketCatEmote.class, PacketCatEmote::new);
        toClient(PacketSyncAbilityCooldowns.class, PacketSyncAbilityCooldowns::new);
        toClient(PacketTwinePosition.class, PacketTwinePosition::new);
    }

    private static <T extends PacketBase> void toServer(Class<T> type, Function<FriendlyByteBuf, T> decoder) {
        add(type, decoder);
    }

    private static <T extends PacketBase> void toClient(Class<T> type, Function<FriendlyByteBuf, T> decoder) {
        add(type, decoder);
    }

    private static <T extends PacketBase> void add(Class<T> type, Function<FriendlyByteBuf, T> decoder) {
        IDS.put(type, DECODERS.size());
        DECODERS.add(decoder);
    }

    /** Payload types and the server's handler; the client's is in KittyTalentsClient. Both run on the main thread. */
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        register();
        var registrar = event.registrar(Integer.toString(PROTOCOL_VERSION));
        registrar.playToServer(TO_SERVER, codec(TO_SERVER), (payload, ctx) -> payload.packet().handleServerPacket((ServerPlayer) ctx.player()));
        registrar.playToClient(TO_CLIENT, codec(TO_CLIENT));
    }

    public static <MSG extends PacketBase> void sendToServer(MSG message) {
        com.kittytalents.util.Sided.client(() ->
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Payload(TO_SERVER, message)));
    }

    /** GameTest and fake players have no negotiated connection, so they are skipped. */
    public static <MSG extends PacketBase> void sendToPlayer(MSG message, ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(TO_CLIENT)) {
            PacketDistributor.sendToPlayer(player, new Payload(TO_CLIENT, message));
        }
    }

    /** To every player tracking {@code entity}, and to the entity itself if it is a player. */
    public static <MSG extends PacketBase> void sendToTrackingAndSelf(MSG message, net.minecraft.world.entity.Entity entity) {
        sendToTracking(message, entity);
        if (!entity.level().isClientSide() && entity instanceof ServerPlayer self) sendToPlayer(message, self);
    }

    public static <MSG extends PacketBase> void sendToTracking(MSG message, net.minecraft.world.entity.Entity entity) {
        if (!(entity.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        for (ServerPlayer p : level.getChunkSource().chunkMap.getPlayersWatching(entity)) sendToPlayer(message, p);
    }

    public static <MSG extends PacketBase> void sendToAll(MSG message) {
        var server = com.kittytalents.platform.Platform.getCurrentServer();
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendToPlayer(message, p);
    }

    public static void sendTo(ServerPlayer player, PacketBase message) {
        sendToPlayer(message, player);
    }

    /** To every player in the same dimension within {@code radius} blocks of {@code center}. */
    public static <MSG extends PacketBase> void sendNear(net.minecraft.world.entity.Entity center, double radius, MSG message) {
        if (center == null || !(center.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        double rSq = radius * radius;
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(center) <= rSq) {
                sendToPlayer(message, p);
            }
        }
    }

    /** Wire id of a packet class (for tests and the audit). */
    public static int idOf(Class<?> type) {
        return IDS.getOrDefault(type, -1);
    }

    public static int packetCount() {
        return DECODERS.size();
    }
}
