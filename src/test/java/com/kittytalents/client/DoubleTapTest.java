package com.kittytalents.client;

import com.kittytalents.util.DoubleTap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DoubleTapTest {
    /** '#' is a tick with the key held. Returns how often it counted as a double tap. */
    private static int taps(String ticks) {
        DoubleTap t = new DoubleTap();
        int n = 0;
        for (char c : ticks.toCharArray()) if (t.tick(c == '#')) n++;
        return n;
    }

    @Test
    void onlyTwoQuickPressesCount() {
        assertEquals(1, taps("##..##"));
        assertEquals(0, taps("##########"), "holding is one press");
        assertEquals(0, taps("#..........#"), "too slow");
        assertEquals(1, taps("#.#.#"), "the third press starts over");
        assertEquals(2, taps("#.#.#.#"));
    }
}
