package com.kittytalents.network;

import com.kittytalents.client.network.ClientPacketHandlers;
import com.kittytalents.loader.fml.DistExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.kittytalents.loader.api.distmarker.Dist;

/** Server -> the Twined player: where the cat really is. Its own client moves the cat itself and ignores vanilla's updates. */
public class PacketTwinePosition extends PacketBase {
    /** Ticks between two of these. */
    public static final int INTERVAL = 4;

    private final int catEntityId;
    private final Vec3 position;

    public PacketTwinePosition(int catEntityId, Vec3 position) {
        this.catEntityId = catEntityId;
        this.position = position;
    }

    public PacketTwinePosition(FriendlyByteBuf buf) {
        this.catEntityId = buf.readInt();
        this.position = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(catEntityId);
        buf.writeDouble(position.x);
        buf.writeDouble(position.y);
        buf.writeDouble(position.z);
    }

    @Override
    protected void handleClient() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleTwinePosition(catEntityId, position));
    }
}
