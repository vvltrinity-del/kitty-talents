package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestFunction;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Registers the GameTest classes the way NeoForge does for {@code @GameTestHolder} (test structures under the mod's own
 * namespace, no class prefix). Only used on the GameTest server. FabricGameTestsTest checks that no class is missing.
 */
public final class FabricGameTests {
    private FabricGameTests() {}

    public static final List<Class<?>> CLASSES = List.of(
            KittyAiGameTests.class,
            KittyBugHuntGameTests.class,
            KittyCombatAuditGameTests.class,
            KittyEnchantGameTests.class,
            KittyFiveFixGameTests.class,
            KittyFiveOneOneGameTests.class,
            KittyGearGameTests.class,
            KittyLivingGameTests.class,
            KittyNetworkGameTests.class,
            KittyPassFiveGameTests.class,
            KittyPassFourGameTests.class,
            KittyPlaytestFixGameTests.class,
            KittyPlaytestGameTests.class,
            KittyProducerStickGameTests.class,
            KittyRegistryGameTests.class,
            KittyRegressionGameTests.class,
            KittySixZeroGameTests.class,
            KittyHopperGameTests.class,
            KittySmelterSupplyGameTests.class,
            KittyTalentGameTests.class,
            KittyTalentsGameTests.class,
            KittyTogetherGameTests.class,
            KittyTuningGameTests.class,
            KittyWardenArenaGameTests.class);

    @SuppressWarnings("unchecked")
    public static void register() {
        Collection<TestFunction> all = GameTestRegistry.getAllTestFunctions(); // vanilla's own list, not a copy
        int before = all.size();
        for (Class<?> c : CLASSES) {
            Method[] methods = c.getDeclaredMethods();
            Arrays.sort(methods, Comparator.comparing(Method::getName)); // reflection order changes between runs
            for (Method m : methods) {
                if (m.isAnnotationPresent(GameTest.class)) all.add(function(c, m, m.getAnnotation(GameTest.class)));
                if (m.isAnnotationPresent(GameTestGenerator.class)) all.addAll((Collection<TestFunction>) invoke(m));
            }
        }
        KittyTalents.LOGGER.info("[GameTest] registered {} tests", all.size() - before);
    }

    private static TestFunction function(Class<?> c, Method m, GameTest t) {
        String namespace = c.getAnnotation(GameTestHolder.class).value();
        String name = c.getSimpleName().toLowerCase(Locale.ROOT) + "." + m.getName().toLowerCase(Locale.ROOT);
        String structure = namespace + ":" + (t.template().isEmpty() ? m.getName().toLowerCase(Locale.ROOT) : t.template());
        return new TestFunction(t.batch(), name, structure, StructureUtils.getRotationForRotationSteps(t.rotationSteps()), t.timeoutTicks(),
                t.setupTicks(), t.required(), t.manualOnly(), t.requiredSuccesses(), t.attempts(), t.skyAccess(), h -> invoke(m, h));
    }

    private static Object invoke(Method m, GameTestHelper... args) {
        try {
            return m.invoke(null, (Object[]) args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new RuntimeException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
