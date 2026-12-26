package com.kittytalents.network;

import com.kittytalents.core.HandsFree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/** Client -> server: a {@link HandsFree} key, and what the player looks at. */
public class PacketHandsFree extends PacketBase {
    private final int kind, entityId, face;
    @Nullable
    private final BlockPos pos;

    public PacketHandsFree(HandsFree.Kind kind, int entityId, @Nullable BlockPos pos, Direction face) {
        this.kind = kind.ordinal();
        this.entityId = entityId;
        this.pos = pos;
        this.face = face.get3DDataValue();
    }

    public PacketHandsFree(FriendlyByteBuf buf) {
        this.kind = buf.readVarInt();
        this.entityId = buf.readInt();
        this.pos = buf.readBoolean() ? buf.readBlockPos() : null;
        this.face = buf.readVarInt();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        buf.writeInt(entityId);
        buf.writeBoolean(pos != null);
        if (pos != null) buf.writeBlockPos(pos);
        buf.writeVarInt(face);
    }

    @Override
    protected void handleServer(ServerPlayer sender) {
        if (kind < 0 || kind >= HandsFree.Kind.values().length || !RateLimit.allow(sender, "hands_free", 5)) return;
        HandsFree.apply(sender, HandsFree.Kind.values()[kind], entityId, pos, Direction.from3DDataValue(face));
    }
}
