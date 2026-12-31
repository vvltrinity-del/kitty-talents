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

    /** Drops a cat 60 blocks on a server running at {@code rate} of full speed; how often it lands on the client. */
    private static int landings(double rate) {
        PathTrail t = new PathTrail();
        double y = 120, speed = 0, serverY = 120, serverSpeed = 0, serverTicks = 0;
        int landings = 0, sent = 0;
        boolean grounded = false;
        for (int tick = 1; tick <= 1200; tick++) {
            speed = (speed + 0.08) * 0.98;
            y = Math.max(60, y - speed);
            if (y == 60) {
                speed = 0;
                if (!grounded) landings++;
            }
            grounded = y == 60;
            t.add(new Vec3(0, y, 0));
            for (serverTicks += rate; serverTicks >= 1; serverTicks--) {
                serverSpeed = (serverSpeed + 0.08) * 0.98;
                serverY = Math.max(60, serverY - serverSpeed);
                if (++sent % 4 != 0) continue;
                Vec3 offset = t.step(new Vec3(0, serverY, 0), new Vec3(0, y, 0));
                y += offset.y;
                t.shift(offset);
            }
        }
        assertEquals(60.0, y, 1.0E-9, "on the ground in the end");
        return landings;
    }

    /** 6.1.3 playtest: the cat fell, went back up into the air and fell again, over and over. */
    @Test
    void aFallOnASlowServerLandsOnce() {
        for (double rate : new double[]{1.0, 0.5, 0.25, 0.1}) assertEquals(1, landings(rate), "landings with the server at " + rate + " speed");
    }

    /** The server's cat rests where this client's passed on its way down: once both are at rest, the server is right. */
    @Test
    void bothAtRestButApartIsPutRight() {
        PathTrail t = new PathTrail();
        for (int i = 0; i <= 10; i++) t.add(new Vec3(0, 70 - i, 0));
        Vec3 server = new Vec3(0, 65, 0), cat = new Vec3(0, 60, 0), moved = Vec3.ZERO;
        for (int tick = 1; tick <= 60 && moved.equals(Vec3.ZERO); tick++) {
            t.add(cat);
            if (tick % 4 == 0) moved = t.step(server, cat);
        }
        assertEquals(new Vec3(0, 5, 0), moved);
    }
}
