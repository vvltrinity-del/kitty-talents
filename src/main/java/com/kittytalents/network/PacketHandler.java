package com.kittytalents.network;

import com.kittytalents.KittyTalents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.function.Function;

/**
 * The mod's one network channel. Every packet extends {@link PacketBase}; the registration order below is the wire id,
 * so append new packets at the end. Bump {@link #PROTOCOL_VERSION} whenever a packet's format changes.
 */
public class PacketHandler {
    /** 2: Phase 7 (PacketBase port; PacketTwineAction always sends type + data). */
    private static final int PROTOCOL_VERSION = 7; // 6: 6.0+ cinematics & emotes; 7: 6.1.3
    public static final SimpleChannel INSTANCE = ChannelBuilder.named(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    private static int packetId = 0;

    public static void register() {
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
        add(type, decoder, NetworkDirection.PLAY_TO_SERVER);
    }

    private static <T extends PacketBase> void toClient(Class<T> type, Function<FriendlyByteBuf, T> decoder) {
        add(type, decoder, NetworkDirection.PLAY_TO_CLIENT);
    }

    private static <T extends PacketBase> void add(Class<T> type, Function<FriendlyByteBuf, T> decoder, NetworkDirection<RegistryFriendlyByteBuf> dir) {
        INSTANCE.messageBuilder(type, packetId++, dir)
                .decoder(buf -> decoder.apply(buf))
                .encoder((msg, buf) -> msg.toBytes(buf))
                .consumerMainThread(PacketBase::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.send(message, PacketDistributor.SERVER.noArg());
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(message, PacketDistributor.PLAYER.with(player));
    }

    public static void sendTo(ServerPlayer player, PacketBase message) {
        sendToPlayer(message, player);
    }

    public static <MSG> void sendNear(net.minecraft.world.entity.Entity center, double radius, MSG message) {
        if (center == null || !(center.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        double r2 = radius * radius;
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(center) <= r2) sendToPlayer(message, p);
        }
    }
}
