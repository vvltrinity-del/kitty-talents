package com.kittytalents.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A Neko Night lasts until the morning after it started, including one forced during the day. */
class NekoNightTimingTest {

    @Test
    void forcedAtNoonLastsThroughTheNight() {
        long noon = 6000L;
        assertEquals(23500L, NekoNightManager.morningAfter(noon));
        assertFalse(NekoNightManager.isOver(noon, noon + 20));       // the next check (was: stopped at once)
        assertFalse(NekoNightManager.isOver(noon, 18000L));          // midnight
        assertTrue(NekoNightManager.isOver(noon, 23500L));           // morning
    }

    @Test
    void naturalStartEndsNextMorningOnLaterDays() {
        long dusk = 5 * 24000L + 12600L;
        assertEquals(5 * 24000L + 23500L, NekoNightManager.morningAfter(dusk));
        assertFalse(NekoNightManager.isOver(dusk, dusk + 5000));
        assertTrue(NekoNightManager.isOver(dusk, 6 * 24000L + 100L));
    }

    @Test
    void startedAfterMorningRunsToTheFollowingMorning() {
        long late = 23800L;
        assertEquals(47500L, NekoNightManager.morningAfter(late));
    }

    @Test
    void timeSetBackwardsEndsIt() {
        assertTrue(NekoNightManager.isOver(30000L, 1000L));
    }
}
