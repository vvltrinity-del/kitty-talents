package com.kittytalents.network;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.client.cinematics.CinematicsClientDispatcher;
import net.minecraft.network.FriendlyByteBuf;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.fml.DistExecutor;

/**
 * Server -> Client broadcast for cutscenes, attack impact frames, procedural cat animations, and synced emotes.
 * Clients with cinematics toggled OFF ignore non-emote events cleanly with zero overhead.
 */
public final class PacketCinematicEvent extends PacketBase {
    /** Wire limits for the two strings. Longer text is cut before encoding, since writeUtf throws on overflow. */
    public static final int MAX_TITLE = 64;
    public static final int MAX_SUBTITLE = 96;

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
        this.title = clamp(title, MAX_TITLE);
        this.subtitle = clamp(subtitle, MAX_SUBTITLE);
        this.power = power;
        this.critOrKill = critOrKill;
    }

    public PacketCinematicEvent(FriendlyByteBuf buf) {
        this.type = CinematicEventType.fromOrdinal(buf.readVarInt());
        this.catEntityId = buf.readVarInt();
        this.accentArgb = buf.readInt();
        this.title = buf.readUtf(MAX_TITLE);
        this.subtitle = buf.readUtf(MAX_SUBTITLE);
        this.power = buf.readFloat();
        this.critOrKill = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(type.ordinal());
        buf.writeVarInt(catEntityId);
        buf.writeInt(accentArgb);
        buf.writeUtf(title, MAX_TITLE);
        buf.writeUtf(subtitle, MAX_SUBTITLE);
        buf.writeFloat(power);
        buf.writeBoolean(critOrKill);
    }

    /**
     * Cuts {@code s} to at most {@code max} chars, ending in "..." when cut. Display names (cat and name-tagged mob)
     * are joined into subtitles, so without this a long name throws an EncoderException on the server thread.
     */
    static String clamp(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        int end = max - 3;
        if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
        return s.substring(0, Math.max(0, end)) + "...";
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
