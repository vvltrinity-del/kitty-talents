package com.kittytalents.ai;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;

/** Places, items or mobs a cat could not get to: it leaves them alone for a while instead of trying forever. */
public final class SkipList<T> {
    private final Map<T, Long> until = new HashMap<>();

    /** @param now game time */
    public boolean has(T what, long now) {
        if (until.isEmpty()) return false;
        Long end = until.get(what);
        if (end == null) return false;
        if (now < end) return true;
        until.remove(what);
        return false;
    }

    public void add(T what, long now, int ticks) {
        if (until.size() > 64) until.values().removeIf(end -> now >= end);
        until.put(what, now + ticks);
    }

    /** False in the air: a cat has no path then, which says nothing about the place. */
    public static boolean canLookForPath(TalentedCat cat) {
        return cat.onGround() || cat.isInWater();
    }

    /** Can the cat walk to {@code pos}, or at least to within {@code near} blocks of it? */
    public static boolean canReach(TalentedCat cat, BlockPos pos, double near) {
        var path = cat.getNavigation().createPath(pos, 1);
        return path != null && (path.canReach() || path.getDistToTarget() <= near);
    }
}
