package com.kittytalents.util;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/**
 * Where the Twined cat was on this client in the last two seconds. The server's position arrives late, so it is compared
 * with the whole trail: on the trail it is only old news, off the trail the two sides really disagree.
 */
public final class PathTrail {
    private static final int TICKS = 40;
    /** Blocks the two sides may differ; normal rounding and timing stay below it. */
    private static final double TOLERANCE = 0.75D;

    /** Both sides at rest for this long, yet apart: they will not find each other by themselves. */
    private static final int REST_TICKS = 40, REST_PACKETS = 10;

    private final ArrayDeque<Vec3> trail = new ArrayDeque<>();
    /** Ticks this client's cat, and packets the server's cat, have not moved. */
    private int restTicks, serverRest;
    private Vec3 lastServer;

    public void clear() {
        trail.clear();
        restTicks = serverRest = 0;
        lastServer = null;
    }

    /**
     * A cat at rest adds nothing, so a slow server's news of a long fall is still on the trail after the landing. It used
     * to run out after two seconds: the landed cat was lifted to where the server's was still falling, and fell again,
     * over and over (6.1.3 playtest).
     */
    public void add(Vec3 position) {
        if (!trail.isEmpty() && trail.getLast().distanceToSqr(position) < 1.0E-6D) {
            restTicks++;
            return;
        }
        restTicks = 0;
        trail.addLast(position);
        if (trail.size() > TICKS) trail.removeFirst();
    }

    /** How far to move the cat so that this client agrees with the server; zero when it does. */
    public Vec3 correction(Vec3 server) {
        Vec3 best = null;
        for (Vec3 at : trail) {
            if (best == null || at.distanceToSqr(server) < best.distanceToSqr(server)) best = at;
        }
        return best == null || best.distanceToSqr(server) <= TOLERANCE * TOLERANCE ? Vec3.ZERO : server.subtract(best);
    }

    /** How far to move the cat now: small differences ease away. */
    public Vec3 step(Vec3 server, Vec3 current) {
        serverRest = lastServer != null && lastServer.distanceToSqr(server) < 1.0E-6D ? serverRest + 1 : 0;
        lastServer = server;
        Vec3 offset = correction(server);
        if (offset.lengthSqr() == 0.0D) {
            boolean stuckApart = serverRest >= REST_PACKETS && restTicks >= REST_TICKS && current.distanceToSqr(server) > TOLERANCE * TOLERANCE;
            return stuckApart ? server.subtract(current) : Vec3.ZERO;
        }
        return offset.lengthSqr() < 16.0D ? offset.scale(0.5D) : offset;
    }

    /** The cat was moved by {@code offset}: the trail moves along, or the next packet would correct the same thing again. */
    public void shift(Vec3 offset) {
        for (int i = trail.size(); i > 0; i--) trail.addLast(trail.removeFirst().add(offset));
    }
}
