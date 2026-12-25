package com.kittytalents.network;

import com.kittytalents.client.network.ClientPacketHandlers;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import com.kittytalents.loader.fml.DistExecutor;
import com.kittytalents.loader.api.distmarker.Dist;

/** When each of a cat's abilities was last cast, for the Twine HUD. Without it the client only guessed. */
public class PacketSyncAbilityCooldowns extends PacketBase {
    private final int catId;
    private final CompoundTag casts;

    public PacketSyncAbilityCooldowns(int catId, CompoundTag casts) {
        this.catId = catId;
        this.casts = casts;
    }

    public PacketSyncAbilityCooldowns(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readNbt());
    }

    public static void send(ServerPlayer player, TalentedCat cat) {
        PacketHandler.sendTo(player, new PacketSyncAbilityCooldowns(cat.getId(), cat.combat().writeCooldowns()));
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(catId);
        buf.writeNbt(casts);
    }

    @Override
    protected void handleClient() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncCooldowns(catId, casts));
    }
}
