package com.kittytalents.network;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Drops packets a client repeats faster than a person could press the button. */
public final class RateLimit {
    private static final Map<ServerPlayer, Map<String, Integer>> LAST = new WeakHashMap<>();

    private RateLimit() {}

    /** True if {@code player}'s last allowed {@code key} was at least {@code ticks} ago. Server thread only. */
    public static boolean allow(ServerPlayer player, String key, int ticks) {
        int now = player.level().getServer().getTickCount();
        Map<String, Integer> keys = LAST.computeIfAbsent(player, p -> new HashMap<>());
        Integer last = keys.get(key);
        if (last != null && now >= last && now - last < ticks) return false;
        keys.put(key, now);
        return true;
    }
}
