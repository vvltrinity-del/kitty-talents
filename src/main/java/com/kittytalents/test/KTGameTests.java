package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Every Kitty Talents game test, collected from the {@link KTGameTest} methods and {@link KTGameTestGenerator}s of
 * {@link #CLASSES}. Loader glue turns each {@link Def} into a test function (registry) and a test instance (datapack).
 *
 * <p>Ids match the 1.20.1 names: {@code kittytalents:<class>.<method>}, lower case.
 */
public final class KTGameTests {
    private KTGameTests() {}

    /** The Warden arena tests are left out: they need TaCZ, which has no 26.3 build. */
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
            KittyTuningGameTests.class);

    /** One generated test: {@code name} is the full id path, e.g. {@code kittycombat.twine_cast_feline_dash}. */
    public record Generated(String name, String template, int timeoutTicks, Consumer<GameTestHelper> function) {}

    public record Def(Identifier id, Consumer<GameTestHelper> function, Identifier structure, int maxTicks, int setupTicks,
                      String batch, boolean required, int maxAttempts, int requiredSuccesses) {
        public Identifier environment() {
            return batch.isEmpty() ? Identifier.withDefaultNamespace("default") : environmentFor(batch);
        }
    }

    private static List<Def> all;

    public static Identifier environmentFor(String batch) {
        return Identifier.fromNamespaceAndPath(KittyTalents.MODID, "batch_" + batch.toLowerCase(Locale.ROOT));
    }

    public static Identifier structure(String template) {
        return template.indexOf(':') >= 0 ? Identifier.parse(template) : Identifier.fromNamespaceAndPath(KittyTalents.MODID, template);
    }

    /** Every test, sorted by id. Generators run on the first call. */
    public static synchronized List<Def> all() {
        if (all != null) return all;
        Map<Identifier, Def> out = new LinkedHashMap<>();
        for (Class<?> cls : CLASSES) {
            String prefix = cls.getSimpleName().toLowerCase(Locale.ROOT) + ".";
            for (Method m : cls.getDeclaredMethods()) {
                KTGameTest t = m.getAnnotation(KTGameTest.class);
                if (t != null) {
                    check(m, Void.TYPE, GameTestHelper.class);
                    Identifier id = Identifier.fromNamespaceAndPath(KittyTalents.MODID, prefix + m.getName().toLowerCase(Locale.ROOT));
                    add(out, new Def(id, invoker(m), structure(t.template()), t.timeoutTicks(), t.setupTicks(), t.batch(),
                            t.required(), t.attempts(), t.requiredSuccesses()));
                }
                if (m.isAnnotationPresent(KTGameTestGenerator.class)) {
                    check(m, null);
                    for (Generated g : generate(m)) {
                        Identifier id = Identifier.fromNamespaceAndPath(KittyTalents.MODID, g.name().toLowerCase(Locale.ROOT));
                        add(out, new Def(id, g.function(), structure(g.template()), g.timeoutTicks(), 0, "", true, 1, 1));
                    }
                }
            }
        }
        List<Def> list = new ArrayList<>(out.values());
        list.sort(Comparator.comparing(d -> d.id().toString()));
        all = List.copyOf(list);
        return all;
    }

    /** Batch names that need their own test environment. */
    public static TreeSet<String> batches() {
        TreeSet<String> s = new TreeSet<>();
        for (Def d : all()) if (!d.batch().isEmpty()) s.add(d.batch());
        return s;
    }

    /** The test instance as datapack JSON ({@code data/<ns>/test_instance/<path>.json}). */
    public static String instanceJson(Def d) {
        return "{\"type\":\"minecraft:function\",\"function\":\"" + d.id() + "\",\"environment\":\"" + d.environment()
                + "\",\"structure\":\"" + d.structure() + "\",\"max_ticks\":" + d.maxTicks() + ",\"setup_ticks\":" + d.setupTicks()
                + ",\"required\":" + d.required() + ",\"max_attempts\":" + d.maxAttempts() + ",\"required_successes\":"
                + d.requiredSuccesses()
                // 26.x roofs a test with barriers unless it has sky access; 1.20.1 test areas were open to the sky
                // (heightmap lookups, e.g. base patrol waypoints, would land on the barrier ceiling).
                + ",\"sky_access\":true}";
    }

    /** An empty test environment, one per batch, so batched tests run apart from everything else. */
    public static String environmentJson() {
        return "{\"type\":\"minecraft:all_of\",\"definitions\":[]}";
    }

    private static void add(Map<Identifier, Def> out, Def d) {
        if (out.put(d.id(), d) != null) throw new IllegalStateException("Duplicate game test id " + d.id());
    }

    private static void check(Method m, Class<?> returns, Class<?>... params) {
        String where = m.getDeclaringClass().getName() + "." + m.getName();
        if (!Modifier.isStatic(m.getModifiers()) || !Modifier.isPublic(m.getModifiers())) {
            throw new IllegalStateException("Game test " + where + " must be public static");
        }
        if (returns != null && m.getReturnType() != returns) throw new IllegalStateException("Game test " + where + " must return void");
        if (params.length > 0 && !List.of(m.getParameterTypes()).equals(List.of(params))) {
            throw new IllegalStateException("Game test " + where + " must take one GameTestHelper");
        }
    }

    private static Consumer<GameTestHelper> invoker(Method m) {
        return h -> {
            try {
                m.invoke(null, h);
            } catch (InvocationTargetException e) {
                sneaky(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    @SuppressWarnings("unchecked")
    private static Collection<Generated> generate(Method m) {
        try {
            return (Collection<Generated>) m.invoke(null);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Game test generator " + m + " failed", e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void sneaky(Throwable e) throws E {
        throw (E) e;
    }
}
