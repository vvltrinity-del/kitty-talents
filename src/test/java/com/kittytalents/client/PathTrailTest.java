package com.kittytalents.client;

import com.kittytalents.util.PathTrail;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PathTrailTest {
    private static PathTrail run() {
        PathTrail t = new PathTrail();
        for (int i = 0; i <= 20; i++) t.add(new Vec3(i, 64, 0));
        return t;
    }

    @Test
    void lateNewsIsNoDifference() {
        assertEquals(Vec3.ZERO, run().correction(new Vec3(12.3, 64, 0))); // the server is 8 ticks behind on the same path
        assertEquals(Vec3.ZERO, new PathTrail().correction(new Vec3(1, 2, 3)));
    }

    @Test
    void offThePathIsPutRightOnce() {
        PathTrail t = run();
        Vec3 server = new Vec3(20, 64, 9); // a blink only the server did
        Vec3 offset = t.correction(server);
        assertEquals(new Vec3(0, 0, 9), offset);
        t.shift(offset);
        assertEquals(Vec3.ZERO, t.correction(server));
    }

    @Test
    void aServerLeftFarBehindPullsBack() {
        PathTrail t = new PathTrail();
        for (int i = 0; i < 100; i++) t.add(new Vec3(i, 64, 0));
        assertEquals(new Vec3(-60, 0, 0), t.correction(new Vec3(0, 64, 0)));
    }
}
