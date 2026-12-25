package com.kittytalents.network;

import com.kittytalents.core.perm.CatAction;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** Client -> server: open a cat's pack, or its ammo pouch. */
public class PacketOpenCatPack extends PacketBase {
    private final int entityId;
    private final boolean pouch;

    public PacketOpenCatPack(int entityId, boolean pouch) {
        this.entityId = entityId;
        this.pouch = pouch;
    }

    public PacketOpenCatPack(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.pouch = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeBoolean(pouch);
    }

    @Override
    protected void handleServer(ServerPlayer sender) {
        apply(sender, entityId, pouch);
    }

    public static boolean apply(ServerPlayer sender, int entityId, boolean pouch) {
        TalentedCat cat = authorize(sender, entityId, CatAction.OPEN_PACK);
        if (cat == null) return false;
        if (pouch) cat.openPouchScreen(sender);
        else cat.openPackScreen(sender);
        return true;
    }
}
