package com.kittytalents.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/**
 * The player GameTests use: behaves like the 1.20.1 FakePlayer. NeoForge's own FakePlayer can no longer ride anything
 * and its connection has no channel, so the mod's packet checks fail on it. Packets sent to this player are dropped.
 */
public final class TestPlayer extends ServerPlayer implements com.kittytalents.loader.neoforge.common.util.FakePlayer.Marker {
    private TestPlayer(ServerLevel level, GameProfile profile, CommonListenerCookie cookie) {
        super(level.getServer(), level, profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection); // gives the connection a channel
        new SilentListener(level, connection, this, cookie); // sets this.connection
        this.setGameMode(GameType.SURVIVAL); // the GameTest server defaults to creative
    }

    public static TestPlayer create(ServerLevel level, GameProfile profile) {
        return new TestPlayer(level, profile, CommonListenerCookie.createInitial(profile, false));
    }

    public static TestPlayer create(ServerLevel level, String name) {
        return create(level, new GameProfile(UUID.randomUUID(), name));
    }

    @Override public void displayClientMessage(Component message, boolean actionBar) {}
    @Override public void awardStat(Stat<?> stat, int amount) {}
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean canHarmPlayer(Player player) { return false; }
    @Override public void die(DamageSource source) {}
    @Override public void tick() {}

    private static final class SilentListener extends ServerGamePacketListenerImpl {
        SilentListener(ServerLevel level, Connection connection, ServerPlayer player, CommonListenerCookie cookie) {
            super(level.getServer(), connection, player, cookie);
        }

        @Override public void send(Packet<?> packet) {}
        @Override public void send(Packet<?> packet, PacketSendListener listener) {}
        @Override public void teleport(double x, double y, double z, float yRot, float xRot) {}
        @Override public void tick() {}
    }
}
