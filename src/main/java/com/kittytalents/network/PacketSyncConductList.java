package com.kittytalents.network;

import com.kittytalents.client.network.ClientPacketHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PacketSyncConductList extends PacketBase {
    public static class ConductCatDto {
        public final UUID catUUID;
        public final String name;
        public final String dimension;
        public final BlockPos pos;
        public final BlockPos bedPos;
        public final String bedDimension;
        /** 6.1: the cat's saved dimension doesn't exist on this server. */
        public boolean dimensionMissing;
        /** 6.1: the requester owns the cat and it has a saved copy, so it can be rebuilt. */
        public boolean canRebuild;
        /** 6.1: age of that saved copy in seconds (-1 if none). */
        public long snapshotAgeSeconds = -1;
        /** 6.1: non-empty while the cat is stored in a Cat Carrier or Habitat. */
        public String heldIn = "";
        /** 6.1: the cat is loaded right now (in any dimension). */
        public boolean loaded;

        public ConductCatDto(UUID catUUID, String name, String dimension, BlockPos pos, BlockPos bedPos, String bedDimension) {
            this.catUUID = catUUID;
            this.name = name != null ? name : "Cat";
            this.dimension = dimension != null ? dimension : "";
            this.pos = pos;
            this.bedPos = bedPos;
            this.bedDimension = bedDimension != null ? bedDimension : "";
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeUUID(catUUID);
            buf.writeUtf(name, 64);
            buf.writeUtf(dimension, 256);
            buf.writeBoolean(pos != null);
            if (pos != null) buf.writeBlockPos(pos);
            buf.writeBoolean(bedPos != null);
            if (bedPos != null) buf.writeBlockPos(bedPos);
            buf.writeUtf(bedDimension, 256);
            buf.writeBoolean(dimensionMissing);
            buf.writeBoolean(canRebuild);
            buf.writeVarLong(snapshotAgeSeconds + 1);
            buf.writeUtf(heldIn, 64);
            buf.writeBoolean(loaded);
        }

        public static ConductCatDto read(FriendlyByteBuf buf) {
            UUID id = buf.readUUID();
            String name = buf.readUtf(64);
            String dim = buf.readUtf(256);
            BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
            BlockPos bedPos = buf.readBoolean() ? buf.readBlockPos() : null;
            String bedDim = buf.readUtf(256);
            ConductCatDto dto = new ConductCatDto(id, name, dim, pos, bedPos, bedDim);
            dto.dimensionMissing = buf.readBoolean();
            dto.canRebuild = buf.readBoolean();
            dto.snapshotAgeSeconds = buf.readVarLong() - 1;
            dto.heldIn = buf.readUtf(64);
            dto.loaded = buf.readBoolean();
            return dto;
        }
    }

    private final List<ConductCatDto> cats;
    private final boolean defaultToBed;

    public PacketSyncConductList(List<ConductCatDto> cats, boolean defaultToBed) {
        this.cats = cats;
        this.defaultToBed = defaultToBed;
    }

    public PacketSyncConductList(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        this.cats = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            cats.add(ConductCatDto.read(buf));
        }
        this.defaultToBed = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(cats.size());
        for (ConductCatDto c : cats) {
            c.write(buf);
        }
        buf.writeBoolean(defaultToBed);
    }

    @Override
    protected void handleClient() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleOpenProducerStickScreen(cats, defaultToBed));
    }
}
