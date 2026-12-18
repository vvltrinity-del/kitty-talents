package com.kittytalents.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/** Loader services the Forge build got from FML (ModList, FMLPaths, FMLEnvironment, ServerLifecycleHooks). */
public final class Platform {
    private Platform() {}

    private static volatile @Nullable MinecraftServer server;

    public static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    public static boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    /** The running server (integrated or dedicated), or null when none is running. */
    public static @Nullable MinecraftServer getCurrentServer() {
        return server;
    }

    public static void setCurrentServer(@Nullable MinecraftServer s) {
        server = s;
    }
}
