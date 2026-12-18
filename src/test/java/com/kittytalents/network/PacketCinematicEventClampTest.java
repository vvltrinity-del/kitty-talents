package com.kittytalents.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Long display names must never reach writeUtf over its limit, or the server crashes while sending. */
public class PacketCinematicEventClampTest {

    @Test
    public void shortTextIsUnchanged() {
        assertEquals("Mittens felled Wither", PacketCinematicEvent.clamp("Mittens felled Wither", 96));
        assertEquals("", PacketCinematicEvent.clamp(null, 96));
    }

    @Test
    public void captainSubtitleWithLongNamesFitsTheLimit() {
        String cat = "C".repeat(32);   // rename packet limit
        String mob = "Z".repeat(50);   // anvil name tag limit
        String subtitle = "Captain " + cat + " marked " + mob + " (12 cats)";
        assertTrue(subtitle.length() > PacketCinematicEvent.MAX_SUBTITLE);
        String clamped = PacketCinematicEvent.clamp(subtitle, PacketCinematicEvent.MAX_SUBTITLE);
        assertEquals(PacketCinematicEvent.MAX_SUBTITLE, clamped.length());
        assertTrue(clamped.endsWith("..."));
    }

    @Test
    public void neverSplitsASurrogatePair() {
        String s = "a".repeat(92) + "\uD83D\uDC31" + "tail"; // cat emoji straddles the cut point
        String clamped = PacketCinematicEvent.clamp(s, 96);
        assertTrue(clamped.length() <= 96);
        assertTrue(!Character.isHighSurrogate(clamped.charAt(clamped.length() - 4)));
    }
}
