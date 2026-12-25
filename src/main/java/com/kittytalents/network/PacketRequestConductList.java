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
        PacketHandler.sendToPlayer(new PacketSyncConductList(buildList(player), defaultToBed), player);
    }

    /** Builds the Producer Stick list for a player across all dimensions (6.1). */
    public static List<PacketSyncConductList.ConductCatDto> buildList(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        CatDirectory dir = CatDirectory.get(player.level());
        UUID ownerUUID = player.getUUID();

        // Refresh loaded cats near the player (as on 1.20.1). Far and other-dimension cats refresh their own entries
        // whenever they are saved; serialising every loaded cat on each list request was needlessly expensive.
        for (TalentedCat cat : player.level().getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(128.0D))) {
            if (cat.isOwnedBy(player) || cat.isTrusted(ownerUUID)) {
                dir.updateCat(cat);
            }
        }

        long now = server.overworld().getGameTime();
        List<CatDirectory.Entry> entries = dir.getCatsForOwner(ownerUUID);
        List<PacketSyncConductList.ConductCatDto> dtos = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();

        for (CatDirectory.Entry e : entries) {
            seen.add(e.catUUID);
            TalentedCat live = PacketConductCat.findLoaded(server, e.catUUID);
            PacketSyncConductList.ConductCatDto dto = new PacketSyncConductList.ConductCatDto(
                    e.catUUID,
                    e.name,
                    live != null ? live.level().dimension().identifier().toString() : e.dimension,
                    live != null ? live.blockPosition() : e.pos,
                    live != null ? live.getHomeBedPos() : e.bedPos,
                    live != null ? live.getHomeBedDimension() : e.bedDimension
            );
            dto.loaded = live != null;
            dto.dimensionMissing = PacketConductCat.levelOf(server, dto.dimension) == null;
            dto.heldIn = e.heldIn;
            dto.canRebuild = e.snapshot != null && !dto.loaded; // a loaded cat is conducted, never rebuilt (1.20.1)
            dto.snapshotAgeSeconds = e.snapshot != null ? Math.max(0L, (now - e.snapshotTick) / 20L) : -1L;
            dtos.add(dto);
        }

        // Also include trusted cats loaded in any dimension
        for (ServerLevel l : server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity en : l.getAllEntities()) {
                if (en instanceof TalentedCat cat && !seen.contains(cat.getUUID()) && (cat.isOwnedBy(player) || cat.isTrusted(ownerUUID))) {
                    seen.add(cat.getUUID());
                    PacketSyncConductList.ConductCatDto dto = new PacketSyncConductList.ConductCatDto(
                            cat.getUUID(),
                            cat.getName().getString(),
                            cat.level().dimension().identifier().toString(),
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
