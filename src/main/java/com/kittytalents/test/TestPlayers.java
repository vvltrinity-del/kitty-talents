package com.kittytalents.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/**
 * Stand-in for the 1.20.1 Forge FakePlayer, which 26.x no longer has: a survival {@link ServerPlayer} with a connection
 * to nowhere, so packets the mod sends it are dropped instead of failing. It is not in the player list unless a test
 * adds it to a level.
 */
public final class TestPlayers {
    private TestPlayers() {}

    public static ServerPlayer create(ServerLevel level, GameProfile profile) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        ServerGamePacketListenerImpl listener = new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie); // sets player.connection
        connection.setupInboundProtocol(
                net.minecraft.network.protocol.game.GameProtocols.SERVERBOUND_TEMPLATE.bind(
                        net.minecraft.network.RegistryFriendlyByteBuf.decorator(level.registryAccess()),
                        new net.minecraft.network.protocol.game.GameProtocols.Context() {
                            @Override public boolean hasInfiniteMaterials() { return false; }
                            @Override public boolean canUseCommandBlocks() { return false; }
                        }),
                listener);
        // The game test server defaults to creative, where nothing is used up; the 1.20.1 FakePlayer was survival.
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    public static ServerPlayer create(ServerLevel level, String name) {
        return create(level, new GameProfile(UUID.randomUUID(), name));
    }

    /** A test player standing at {@code rel} inside the test structure and added to the level. */
    public static ServerPlayer join(GameTestHelper h, BlockPos rel, String name) {
        ServerPlayer p = create(h.getLevel(), name);
        BlockPos at = h.absolutePos(rel);
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        h.getLevel().addNewPlayer(p);
        return p;
    }
}
