package com.kittytalents.network;

import com.kittytalents.core.CatDirectory;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PacketRequestConductList extends PacketBase {
    private final boolean defaultToBed;

    public PacketRequestConductList(boolean defaultToBed) {
        this.defaultToBed = defaultToBed;
    }

    public PacketRequestConductList(FriendlyByteBuf buf) {
        this.defaultToBed = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(defaultToBed);
    }

    @Override
    protected void handleServer(ServerPlayer player) {
        if (!RateLimit.allow(player, "conduct_list", 10)) return; // the list walks every loaded cat
        PacketHandler.sendToPlayer(new PacketSyncConductList(listFor(player), defaultToBed), player);
    }

    /** Every cat the player may conduct: their own from every dimension, plus loaded cats they are trusted with. */
    public static List<PacketSyncConductList.ConductCatDto> listFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MinecraftServer server = player.server;
        CatDirectory dir = CatDirectory.get(level);
        UUID ownerUUID = player.getUUID();

        // Ensure any loaded cats near the player are registered
        for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(128.0D))) {
            if (cat.isOwnedBy(player) || cat.isTrusted(ownerUUID)) {
                dir.updateCat(cat);
            }
        }

        List<PacketSyncConductList.ConductCatDto> dtos = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        long now = server.overworld().getGameTime();

        for (CatDirectory.Entry e : dir.getCatsForOwner(ownerUUID)) {
            seen.add(e.catUUID);
            PacketSyncConductList.ConductCatDto dto = new PacketSyncConductList.ConductCatDto(
                    e.catUUID, e.name, e.dimension, e.pos, e.bedPos, e.bedDimension);
            dto.loaded = PacketConductCat.findLoaded(server, e.catUUID) != null;
            dto.dimensionMissing = PacketConductCat.levelOf(server, e.dimension) == null;
            dto.heldIn = e.heldIn;
            if (e.snapshot != null) {
                dto.canRebuild = !dto.loaded;
                dto.snapshotAgeSeconds = Math.max(0L, now - e.snapshotTick) / 20L;
            }
            dtos.add(dto);
        }

        // Loaded cats the player is trusted with, in any dimension
        for (ServerLevel l : server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity en : l.getAllEntities()) {
                if (en instanceof TalentedCat cat && !seen.contains(cat.getUUID()) && (cat.isOwnedBy(player) || cat.isTrusted(ownerUUID))) {
                    seen.add(cat.getUUID());
                    PacketSyncConductList.ConductCatDto dto = new PacketSyncConductList.ConductCatDto(
                            cat.getUUID(),
                            cat.getName().getString(),
                            cat.level().dimension().location().toString(),
                            cat.blockPosition(),
                            cat.getHomeBedPos(),
                            cat.getHomeBedDimension()
                    );
                    dto.loaded = true;
                    dtos.add(dto);
                }
            }
        }
        return dtos;
    }
}
