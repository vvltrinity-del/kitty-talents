package com.kittytalents.network;

import com.kittytalents.KittyTalents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Function;

/**
 * The mod's one network channel. Every packet extends {@link PacketBase}; the registration order below is the wire id,
 * so append new packets at the end. Bump {@link #PROTOCOL_VERSION} whenever a packet's format changes.
 */
public class PacketHandler {
    /** 2: Phase 7 (PacketBase port; PacketTwineAction always sends type + data). */
    private static final String PROTOCOL_VERSION = "6"; // 3: 4.0; 4: skins/tuning; 5: 6.0 merged cinematics + cat emotes; 6: 6.1.3
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(KittyTalents.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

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
        add(type, decoder, NetworkDirection.PLAY_TO_SERVER);
    }

    private static <T extends PacketBase> void toClient(Class<T> type, Function<FriendlyByteBuf, T> decoder) {
        add(type, decoder, NetworkDirection.PLAY_TO_CLIENT);
    }

    private static <T extends PacketBase> void add(Class<T> type, Function<FriendlyByteBuf, T> decoder, NetworkDirection dir) {
        INSTANCE.messageBuilder(type, packetId++, dir)
                .decoder(decoder)
                .encoder(PacketBase::toBytes)
                .consumerMainThread(PacketBase::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.sendTo(message, player.connection.connection, NetworkDirection.PLAY_TO_CLIENT);
    }

    public static void sendTo(ServerPlayer player, PacketBase message) {
        sendToPlayer(message, player);
    }

    public static <MSG> void sendNear(Entity anchor, double radius, MSG message) {
        if (anchor == null || anchor.level().isClientSide) return;
        INSTANCE.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        anchor.getX(), anchor.getY(), anchor.getZ(), radius, anchor.level().dimension())),
                message
        );
    }
}
