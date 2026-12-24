package com.kittytalents.loader;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Forge finds event handler, GameTest and mixin classes by itself; on Fabric they are lists written by hand. A class
 * missing from its list would silently do nothing, so these tests compare the lists with the sources.
 */
public class SubscribersTest {
    private static final Path JAVA = Path.of("src/main/java");
    private static final Pattern PACKAGE = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE);
    private static final Pattern MARKED = Pattern.compile("^( *)@(?:[\\w.]+\\.)?EventBusSubscriber\\b[^\\n]*(?:\\n *@[^\\n]*)*\\n *(?:public |private |protected |static |final |abstract )*(?:class|interface|enum|record) (\\w+)", Pattern.MULTILINE);

    private static String read(Path p) {
        try {
            return Files.readString(p).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<Path> sources(String under) throws IOException {
        try (Stream<Path> s = Files.walk(JAVA.resolve(under))) {
            return s.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    private static Set<String> listed(String file, String pattern) {
        Set<String> out = new TreeSet<>();
        Matcher m = Pattern.compile(pattern).matcher(read(JAVA.resolve(file)));
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    public void everyEventHandlerClassIsRegistered() throws IOException {
        Set<String> marked = new TreeSet<>();
        for (Path p : sources("com/kittytalents")) {
            String s = read(p);
            Matcher m = MARKED.matcher(s);
            while (m.find()) {
                Matcher pkg = PACKAGE.matcher(s);
                assertTrue(pkg.find());
                String file = p.getFileName().toString().replace(".java", "");
                marked.add(pkg.group(1) + "." + (m.group(1).isEmpty() ? m.group(2) : file + "." + m.group(2)));
            }
        }
        Set<String> listed = listed("com/kittytalents/loader/Subscribers.java", "register\\((com\\.[\\w.]+)\\.class\\)");
        listed.addAll(listed("com/kittytalents/loader/client/ClientSubscribers.java", "register\\((com\\.[\\w.]+)\\.class\\)"));
        assertEquals(marked, listed);
        assertTrue(marked.size() > 15, "found only " + marked);
    }

    @Test
    public void everyGameTestClassIsRegistered() throws IOException {
        Set<String> marked = new TreeSet<>();
        for (Path p : sources("com/kittytalents/test")) {
            String s = read(p);
            if (s.contains("\n@GameTestHolder")) marked.add(p.getFileName().toString().replace(".java", ""));
        }
        assertEquals(marked, listed("com/kittytalents/test/FabricGameTests.java", "\\n {12}(\\w+)\\.class"));
        assertTrue(marked.size() > 15, "found only " + marked);
    }

    @Test
    public void everyMixinIsListed() throws IOException {
        String main = read(Path.of("src/main/resources/kittytalents.mixins.json"));
        String compat = read(Path.of("src/main/resources/kittytalents.compat.mixins.json"));
        for (Path p : sources("com/kittytalents/mixin")) {
            String name = JAVA.resolve("com/kittytalents/mixin").relativize(p).toString().replace('\\', '/').replace(".java", "").replace('/', '.');
            if (!name.endsWith("Mixin")) continue;
            boolean listed = name.startsWith("compat.") ? compat.contains("\"" + name.substring(7) + "\"") : main.contains("\"" + name + "\"");
            assertTrue(listed, name);
        }
    }

    /** Porting Lib (Create, Farmer's Delight) adds Forge's own method names to the same classes: equal names crash the game. */
    @Test
    public void methodsAddedToVanillaClassesHaveTheirOwnNames() {
        for (Class<?> c : List.of(com.kittytalents.loader.ext.EntityExt.class, com.kittytalents.loader.ext.BlockEntityExt.class)) {
            for (var m : c.getDeclaredMethods()) assertTrue(m.getName().startsWith("kt") || m.isSynthetic(), c.getSimpleName() + "." + m.getName());
        }
    }
}
