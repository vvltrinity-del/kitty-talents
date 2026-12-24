package com.kittytalents.loader;

import com.kittytalents.KittyTalents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Adds plain reload listeners to Fabric, which wants each to have an id. */
public final class ReloadListeners {
    private ReloadListeners() {}

    private static int count;

    public static void add(PackType side, PreparableReloadListener listener) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "reload_" + side.name().toLowerCase(java.util.Locale.ROOT) + "_" + count++);
        ResourceManagerHelper.get(side).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return id; }

            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepare, ProfilerFiller apply,
                                                  Executor background, Executor game) {
                return listener.reload(barrier, manager, prepare, apply, background, game);
            }
        });
    }
}
