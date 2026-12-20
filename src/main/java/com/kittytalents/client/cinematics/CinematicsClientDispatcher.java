package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.network.PacketCinematicEvent;

/**
 * Client-only dispatcher for {@link PacketCinematicEvent}.
 */
public final class CinematicsClientDispatcher {
    private CinematicsClientDispatcher() {}

    public static void handle(PacketCinematicEvent packet) {
        CinematicEventType type = packet.type();
        if (type.isCutscene()) {
            CutsceneDirector.play(type, packet.catEntityId(), packet.accentArgb(),
                    packet.title(), packet.subtitle(), packet.power(), false);
        } else if (type.isImpactFrame()) {
            ImpactFrameRenderer.trigger(type, packet.accentArgb(), packet.power(), packet.critOrKill(), false);
        } else {
            boolean forceEmote = type.isEmote() && packet.critOrKill();
            GeckoLibReloadBridge.triggerEvent(packet.catEntityId(), type, forceEmote);
        }
    }
}
