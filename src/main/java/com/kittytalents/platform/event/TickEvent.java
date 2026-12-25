package com.kittytalents.platform.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** End-of-tick events, named like Forge's so the handlers keep their signatures. */
public final class TickEvent {
    private TickEvent() {}

    public enum LogicalSide {
        CLIENT, SERVER;

        public boolean isClient() { return this == CLIENT; }
        public boolean isServer() { return this == SERVER; }
    }

    public static final class ServerTickEvent {
        private ServerTickEvent() {}

        public record Post(MinecraftServer server) {}
    }

    public static final class LevelTickEvent {
        private LevelTickEvent() {}

        public record Post(Level level) {
            public LogicalSide side() { return level.isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER; }
        }
    }

    public static final class PlayerTickEvent {
        private PlayerTickEvent() {}

        public record Post(Player player) {
            public LogicalSide side() { return player.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER; }
        }
    }

    public static final class ClientTickEvent {
        private ClientTickEvent() {}

        public record Post() {}
    }
}
