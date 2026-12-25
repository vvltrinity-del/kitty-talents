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

    private final ArrayDeque<Vec3> trail = new ArrayDeque<>();

    public void clear() { trail.clear(); }

    public void add(Vec3 position) {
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

    /** The cat was moved by {@code offset}: the trail moves along, or the next packet would correct the same thing again. */
    public void shift(Vec3 offset) {
        for (int i = trail.size(); i > 0; i--) trail.addLast(trail.removeFirst().add(offset));
    }
}
