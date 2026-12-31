package com.kittytalents.network;

import com.kittytalents.KittyTalents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The mod's packets. Every packet extends {@link PacketBase} and is registered here with its direction; its id comes
 * from the class name. Bump {@link #PROTOCOL_VERSION} whenever a packet's format changes.
 */
@EventBusSubscriber(modid = KittyTalents.MODID, bus = EventBusSubscriber.Bus.MOD)
public class PacketHandler {
    private static final String PROTOCOL_VERSION = "5"; // 3: 4.0; 4: skins/tuning; 5: 6.0 merged cinematics + cat emotes
    private static final Map<Class<?>, CustomPacketPayload.Type<?>> TYPES = new ConcurrentHashMap<>();
    private static PayloadRegistrar registrar;

    public static boolean isRegistered() { return !TYPES.isEmpty(); }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        registrar = event.registrar(PROTOCOL_VERSION);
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
        toClient(PacketTwinePosition.class, PacketTwinePosition::new);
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
        registrar = null;
    }

    /** The payload type of a packet class: kittytalents:packet_train_talent for PacketTrainTalent. */
    @SuppressWarnings("unchecked")
    static <T extends PacketBase> CustomPacketPayload.Type<T> typeOf(Class<T> packet) {
        return (CustomPacketPayload.Type<T>) TYPES.computeIfAbsent(packet, c -> new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, c.getSimpleName().replaceAll("(?<=.)([A-Z])", "_$1").toLowerCase(Locale.ROOT))));
    }

    private static <T extends PacketBase> void toServer(Class<T> type, Function<RegistryFriendlyByteBuf, T> decoder) {
        registrar.playToServer(typeOf(type), codec(decoder), PacketBase::handle);
    }

    private static <T extends PacketBase> void toClient(Class<T> type, Function<RegistryFriendlyByteBuf, T> decoder) {
        registrar.playToClient(typeOf(type), codec(decoder), PacketBase::handle);
    }

    private static <T extends PacketBase> StreamCodec<RegistryFriendlyByteBuf, T> codec(Function<RegistryFriendlyByteBuf, T> decoder) {
        return StreamCodec.of((buf, packet) -> packet.toBytes(buf), decoder::apply);
    }

    public static void sendToServer(PacketBase message) {
        PacketDistributor.sendToServer(message);
    }

    public static void sendToPlayer(PacketBase message, ServerPlayer player) {
        sendTo(player, message);
    }

    /** GameTest players and fake players have no negotiated connection, so they are skipped. */
    public static void sendTo(ServerPlayer player, PacketBase message) {
        if (player.connection != null && player.connection.hasChannel(message.type())) PacketDistributor.sendToPlayer(player, message);
    }

    public static void sendToTracking(Entity entity, PacketBase message) {
        if (!entity.level().isClientSide) PacketDistributor.sendToPlayersTrackingEntity(entity, message);
    }

    public static void sendToAll(PacketBase message) {
        PacketDistributor.sendToAllPlayers(message);
    }

    public static void sendNear(Entity anchor, double radius, PacketBase message) {
        if (anchor == null || !(anchor.level() instanceof ServerLevel level)) return;
        PacketDistributor.sendToPlayersNear(level, null, anchor.getX(), anchor.getY(), anchor.getZ(), radius, message);
    }
}
