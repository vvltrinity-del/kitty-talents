package com.kittytalents.loader.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;

public final class FakePlayerFactory {
    private FakePlayerFactory() {}

    private record Key(ServerLevel level, GameProfile profile) {}

    private static final Map<Key, FakePlayer> PLAYERS = new HashMap<>();

    public static FakePlayer get(ServerLevel level, GameProfile profile) {
        return PLAYERS.computeIfAbsent(new Key(level, profile), k -> new FakePlayer(level, profile));
    }

    /** The server stopped: don't keep its levels alive. */
    public static void clear() {
        PLAYERS.clear();
    }
}
