package com.kittytalents.loader.event;

import com.kittytalents.loader.eventbus.api.Event;
import com.kittytalents.loader.network.NetworkDirection.Side;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Forge posts each of these at the start and the end of a tick; here only the end is, the one the mod uses. */
public class TickEvent extends Event {
    public enum Phase { START, END }

    public final Side side;
    public final Phase phase;

    public TickEvent(Side side, Phase phase) {
        this.side = side;
        this.phase = phase;
    }

    public static class ServerTickEvent extends TickEvent {
        private final MinecraftServer server;

        public ServerTickEvent(MinecraftServer server, Phase phase) {
            super(Side.SERVER, phase);
            this.server = server;
        }

        public MinecraftServer getServer() { return server; }
    }

    public static class LevelTickEvent extends TickEvent {
        public final Level level;

        public LevelTickEvent(Level level, Phase phase) {
            super(level.isClientSide ? Side.CLIENT : Side.SERVER, phase);
            this.level = level;
        }
    }

    public static class PlayerTickEvent extends TickEvent {
        public final Player player;

        public PlayerTickEvent(Player player, Phase phase) {
            super(player.level().isClientSide ? Side.CLIENT : Side.SERVER, phase);
            this.player = player;
        }
    }

    public static class ClientTickEvent extends TickEvent {
        public ClientTickEvent(Phase phase) { super(Side.CLIENT, phase); }
    }

    /** A frame was drawn. */
    public static class RenderTickEvent extends TickEvent {
        public final float renderTickTime;

        public RenderTickEvent(Phase phase, float renderTickTime) {
            super(Side.CLIENT, phase);
            this.renderTickTime = renderTickTime;
        }
    }
}
