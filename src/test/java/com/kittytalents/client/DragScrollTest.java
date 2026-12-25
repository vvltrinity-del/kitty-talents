package com.kittytalents.client;

import com.kittytalents.client.gui.theme.DragScroll;
import com.kittytalents.util.TimeText;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DragScrollTest {
    @Test
    void smallMovesAddUpToRows() {
        DragScroll d = new DragScroll();
        int rows = 0;
        for (int i = 0; i < 24; i++) rows += d.rows(-3, 24); // the finger moves up 72 pixels
        assertEquals(3, rows);
        assertEquals(-1, d.rows(24, 24)); // and back down
        d.rows(-20, 24);
        d.reset();
        assertEquals(0, d.rows(-20, 24));
    }

    @Test
    void clock() {
        assertEquals("5:00", TimeText.clock(300));
        assertEquals("0:07", TimeText.clock(7));
        assertEquals("1:01:01", TimeText.clock(3661));
    }
}
