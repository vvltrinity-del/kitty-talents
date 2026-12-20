package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.registries.RegisterEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Forge glue for {@link KTGameTests}, active only when Forge enables game tests (dev runs and the game test server):
 * each test's function goes into the test function registry, and its test instance (plus one test environment per
 * batch) into a generated datapack that is always selected.
 */
public final class ForgeGameTestRegistration {
    private ForgeGameTestRegistration() {}

    private static final String PACK_ID = "kittytalents_gametests";

    public static void register(BusGroup modBus) {
        if (!ForgeGameTestHooks.isGametestEnabled()) return;
        RegisterEvent.getBus(modBus).addListener(event -> event.register(Registries.TEST_FUNCTION, helper -> {
            for (KTGameTests.Def d : KTGameTests.all()) helper.register(d.id(), d.function());
            KittyTalents.LOGGER.info("[GameTest] registered {} Kitty Talents test functions", KTGameTests.all().size());
        }));
        AddPackFindersEvent.BUS.addListener(event -> {
            if (event.getPackType() != PackType.SERVER_DATA) return;
            Path root = writePack();
            PackLocationInfo info = new PackLocationInfo(PACK_ID, Component.literal("Kitty Talents game tests"), PackSource.BUILT_IN, Optional.empty());
            Pack.Metadata meta = new Pack.Metadata(Component.literal("Kitty Talents game tests"), PackCompatibility.COMPATIBLE,
                    FeatureFlagSet.of(), List.of());
            Pack pack = new Pack(info, new PathPackResources.PathResourcesSupplier(root), meta,
                    new PackSelectionConfig(true, Pack.Position.TOP, false));
            event.addRepositorySource(consumer -> consumer.accept(pack));
        });
    }

    /** Writes the test instances and environments under {@code <game dir>/kittytalents-gametests} (rewritten each start). */
    private static Path writePack() {
        Path root = FMLPaths.GAMEDIR.get().resolve("kittytalents-gametests");
        try {
            if (Files.exists(root)) {
                try (Stream<Path> walk = Files.walk(root)) {
                    for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
                }
            }
            for (KTGameTests.Def d : KTGameTests.all()) {
                write(root, d.id(), "test_instance", KTGameTests.instanceJson(d));
            }
            for (String batch : KTGameTests.batches()) {
                write(root, KTGameTests.environmentFor(batch), "test_environment", KTGameTests.environmentJson());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write the Kitty Talents game test pack", e);
        }
        return root;
    }

    private static void write(Path root, Identifier id, String folder, String json) throws IOException {
        Path file = root.resolve("data").resolve(id.getNamespace()).resolve(folder).resolve(id.getPath() + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, json, StandardCharsets.UTF_8);
    }
}
