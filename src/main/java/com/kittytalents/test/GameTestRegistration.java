package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NeoForge glue for {@link KTGameTests}, active only where NeoForge enables game tests (dev runs and the game test
 * server): the test functions, one environment per batch, and every test instance.
 */
public final class GameTestRegistration {
    private GameTestRegistration() {}

    public static void register(IEventBus modBus) {
        if (!GameTestHooks.isGametestEnabled()) return;
        modBus.addListener(RegisterEvent.class, event -> event.register(Registries.TEST_FUNCTION, helper -> {
            for (KTGameTests.Def d : KTGameTests.all()) helper.register(d.id(), d.function());
            KittyTalents.LOGGER.info("[GameTest] registered {} Kitty Talents test functions", KTGameTests.all().size());
        }));
        modBus.addListener(GameTestRegistration::instances);
        GameTestWorldSetup.init();
    }

    private static void instances(RegisterGameTestsEvent event) {
        Map<Identifier, Holder<TestEnvironmentDefinition<?>>> environments = new HashMap<>();
        for (String batch : KTGameTests.batches()) {
            Identifier id = KTGameTests.environmentFor(batch);
            environments.put(id, event.registerEnvironment(id, new TestEnvironmentDefinition.AllOf(List.of())));
        }
        Holder<TestEnvironmentDefinition<?>> plain = event.registerEnvironment( // the event can't look up minecraft:default
                Identifier.fromNamespaceAndPath(KittyTalents.MODID, "default"), new TestEnvironmentDefinition.AllOf(List.of()));
        for (KTGameTests.Def d : KTGameTests.all()) {
            // sky_access: 26.x roofs a test with barriers otherwise; 1.20.1 test areas were open to the sky.
            TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(environments.getOrDefault(d.environment(), plain), Level.OVERWORLD,
                    d.structure(), d.maxTicks(), d.setupTicks(), d.required(), Rotation.NONE, false, d.maxAttempts(),
                    d.requiredSuccesses(), true, 0);
            event.registerTest(d.id(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, d.id()), data));
        }
    }
}
