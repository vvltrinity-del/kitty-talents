package com.kittytalents.network;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.client.cinematics.CinematicsClientDispatcher;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Server -> Client broadcast for cutscenes, attack impact frames, procedural cat animations, and synced emotes.
 * Clients with cinematics toggled OFF ignore non-emote events cleanly with zero overhead.
 */
public final class PacketCinematicEvent extends PacketBase {
    private final CinematicEventType type;
    private final int catEntityId;
    private final int accentArgb;
    private final String title;
    private final String subtitle;
    private final float power;
    private final boolean critOrKill;

    public PacketCinematicEvent(CinematicEventType type, int catEntityId, int accentArgb,
                                String title, String subtitle, float power, boolean critOrKill) {
        this.type = type != null ? type : CinematicEventType.IMPACT_CLAW;
        this.catEntityId = catEntityId;
        this.accentArgb = accentArgb;
        this.title = title != null ? title : "";
        this.subtitle = subtitle != null ? subtitle : "";
        this.power = power;
        this.critOrKill = critOrKill;
    }

    public PacketCinematicEvent(FriendlyByteBuf buf) {
        this.type = CinematicEventType.fromOrdinal(buf.readVarInt());
        this.catEntityId = buf.readVarInt();
        this.accentArgb = buf.readInt();
        this.title = buf.readUtf(64);
        this.subtitle = buf.readUtf(96);
        this.power = buf.readFloat();
        this.critOrKill = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(type.ordinal());
        buf.writeVarInt(catEntityId);
        buf.writeInt(accentArgb);
        buf.writeUtf(title, 64);
        buf.writeUtf(subtitle, 96);
        buf.writeFloat(power);
        buf.writeBoolean(critOrKill);
    }

    @Override
    protected void handleClient() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CinematicsClientDispatcher.handle(this));
    }

    public CinematicEventType type() {
        return type;
    }

    public int catEntityId() {
        return catEntityId;
    }

    public int accentArgb() {
        return accentArgb;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public float power() {
        return power;
    }

    public boolean critOrKill() {
        return critOrKill;
    }
}
