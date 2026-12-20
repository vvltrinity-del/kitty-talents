package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

/**
 * Fabric glue for {@link KTGameTests}, active only when the server runs game tests ({@code -Dfabric-api.gametest}):
 * test functions go in the builtin registry at mod init; test instances and the per-batch environments are added to
 * the datapack registries while they load ({@link com.kittytalents.mixin.RegistryDataLoaderGameTestMixin}), the way
 * Fabric API adds its own {@code @GameTest} methods. Nothing is registered in a normal game.
 */
public final class FabricGameTestRegistration {
    private FabricGameTestRegistration() {}

    public static boolean enabled() {
        return System.getProperty("fabric-api.gametest") != null;
    }

    /** From {@code onInitialize}: the test functions. */
    public static void registerFunctions() {
        if (!enabled()) return;
        List<KTGameTests.Def> defs = KTGameTests.all();
        for (KTGameTests.Def d : defs) Registry.register(BuiltInRegistries.TEST_FUNCTION, d.id(), d.function());
        KittyRegressionGameTests.ApiListener.register(); // the API test's addon-style goal listener
        KittyTalents.LOGGER.info("[GameTest] registered {} Kitty Talents test functions", defs.size());
    }

    /** While the datapack registries load: one environment per batch, then every test instance. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerDynamicEntries(List<RegistryLoadTask<?>> tasks) {
        if (!enabled()) return;
        Registry<GameTestInstance> instances = null;
        Registry<TestEnvironmentDefinition<?>> environments = null;
        for (RegistryLoadTask<?> task : tasks) {
            if (task.registry.key() == Registries.TEST_INSTANCE) instances = (Registry) task.registry;
            else if (task.registry.key() == Registries.TEST_ENVIRONMENT) environments = (Registry) task.registry;
        }
        if (instances == null || environments == null) return;
        for (String batch : KTGameTests.batches()) {
            Registry.register(environments, KTGameTests.environmentFor(batch), new TestEnvironmentDefinition.AllOf(List.of()));
        }
        for (KTGameTests.Def d : KTGameTests.all()) {
            Holder<TestEnvironmentDefinition<?>> env = environments.getOrThrow(ResourceKey.create(Registries.TEST_ENVIRONMENT, d.environment()));
            // sky_access: 26.x roofs a test with barriers otherwise; 1.20.1 test areas were open to the sky.
            TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(env, Level.OVERWORLD, d.structure(), d.maxTicks(),
                    d.setupTicks(), d.required(), Rotation.NONE, false, d.maxAttempts(), d.requiredSuccesses(), true, 0);
            Registry.register(instances, d.id(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, d.id()), data));
        }
    }
}
