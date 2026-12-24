package com.kittytalents.loader.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** A player that isn't a person: worker cats act through one, so protection mods see who owns the cat. */
public class FakePlayer extends net.fabricmc.fabric.api.entity.FakePlayer {
    /** Implemented by other stand-in players, such as the GameTest one. */
    public interface Marker {
    }

    public FakePlayer(ServerLevel level, GameProfile profile) {
        super(level, profile);
    }

    /** NeoForge's Player#isFakePlayer. */
    public static boolean is(Player player) {
        return player instanceof net.fabricmc.fabric.api.entity.FakePlayer || player instanceof Marker;
    }
}
