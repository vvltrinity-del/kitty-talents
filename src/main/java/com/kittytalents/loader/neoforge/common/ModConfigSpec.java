package com.kittytalents.loader.neoforge.common;

import com.kittytalents.KittyTalents;
import com.kittytalents.loader.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A small stand-in for NeoForge's class of this name: the same builder calls (push/pop, comment, define, defineInRange),
 * saved as a TOML file in the config folder ({@code config/<name>.toml}). Values are read once at startup; edit the
 * file and restart to change them. Out-of-range or unreadable values fall back to the default and the file is
 * rewritten with every key.
 */
public final class ModConfigSpec {
    private final List<ConfigValue<?>> values;
    private Path loadedFile;
    private boolean loaded;

    private ModConfigSpec(List<ConfigValue<?>> values) {
        this.values = values;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public void save() {
        if (loadedFile != null) write(loadedFile);
    }

    /** Loads {@code config/<fileName>}, then writes it back so new keys and comments appear. */
    public void load(String fileName) {
        Path file = FMLPaths.CONFIGDIR.get().resolve(fileName);
        this.loadedFile = file;
        this.loaded = true;
        Map<String, String> raw = new HashMap<>();
        if (Files.exists(file)) {
            try {
                String section = "";
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String t = line.strip();
                    if (t.isEmpty() || t.startsWith("#")) continue;
                    if (t.startsWith("[") && t.endsWith("]")) {
                        section = t.substring(1, t.length() - 1).strip();
                        continue;
                    }
                    int eq = t.indexOf('=');
                    if (eq <= 0) continue;
                    String key = t.substring(0, eq).strip();
                    String value = t.substring(eq + 1).strip();
                    int hash = value.indexOf(" #");
                    if (hash >= 0) value = value.substring(0, hash).strip();
                    raw.put(section.isEmpty() ? key : section + "." + key, value);
                }
            } catch (IOException e) {
                KittyTalents.LOGGER.warn("Could not read {}: {}", file, e.toString());
            }
        }
        for (ConfigValue<?> v : values) v.load(raw.get(v.path));
        write(file);
    }

    private void write(Path file) {
        StringBuilder sb = new StringBuilder();
        Map<String, List<ConfigValue<?>>> bySection = new LinkedHashMap<>();
        for (ConfigValue<?> v : values) bySection.computeIfAbsent(v.section, k -> new ArrayList<>()).add(v);
        bySection.forEach((section, list) -> {
            if (!section.isEmpty()) sb.append('[').append(section).append("]\n");
            for (ConfigValue<?> v : list) {
                for (String c : v.comment) sb.append("\t# ").append(c).append('\n');
                if (v.rangeText != null) sb.append("\t# Range: ").append(v.rangeText).append('\n');
                sb.append('\t').append(v.key).append(" = ").append(v.get()).append("\n\n");
            }
        });
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            KittyTalents.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }

    public static class Builder {
        private final List<String> path = new ArrayList<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private List<String> pendingComment = new ArrayList<>();

        public Builder push(String section) {
            path.add(section);
            return this;
        }

        public Builder pop() {
            if (!path.isEmpty()) path.remove(path.size() - 1);
            return this;
        }

        public Builder comment(String... lines) {
            pendingComment = new ArrayList<>(List.of(lines));
            return this;
        }

        public Builder translation(String key) {
            return this;
        }

        private <T, V extends ConfigValue<T>> V add(V v) {
            pendingComment = new ArrayList<>();
            values.add(v);
            return v;
        }

        private String section() {
            return String.join(".", path);
        }

        public BooleanValue define(String key, boolean def) {
            return add(new BooleanValue(section(), key, pendingComment, def));
        }

        public IntValue defineInRange(String key, int def, int min, int max) {
            return add(new IntValue(section(), key, pendingComment, def, min, max));
        }

        public DoubleValue defineInRange(String key, double def, double min, double max) {
            return add(new DoubleValue(section(), key, pendingComment, def, min, max));
        }

        public <E extends Enum<E>> EnumValue<E> defineEnum(String key, E def) {
            return add(new EnumValue<>(section(), key, pendingComment, def));
        }

        public ModConfigSpec build() {
            return new ModConfigSpec(List.copyOf(values));
        }
    }

    public abstract static class ConfigValue<T> implements Supplier<T> {
        final String section;
        final String key;
        final String path;
        final List<String> comment;
        final String rangeText;
        final T def;
        T value;

        ConfigValue(String section, String key, List<String> comment, T def, String rangeText) {
            this.section = section;
            this.key = key;
            this.path = section.isEmpty() ? key : section + "." + key;
            this.comment = comment;
            this.def = def;
            this.value = def;
            this.rangeText = rangeText;
        }

        @Override
        public T get() {
            return value;
        }

        public T getDefault() {
            return def;
        }

        public void set(T v) {
            value = v;
        }

        abstract T parse(String raw);

        void load(String raw) {
            if (raw == null) {
                value = def;
                return;
            }
            try {
                T parsed = parse(raw);
                value = parsed != null ? parsed : def;
            } catch (RuntimeException e) {
                value = def;
            }
        }
    }

    public static final class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(String s, String k, List<String> c, boolean def) {
            super(s, k, c, def, null);
        }

        @Override
        Boolean parse(String raw) {
            if (raw.equalsIgnoreCase("true")) return true;
            if (raw.equalsIgnoreCase("false")) return false;
            return null;
        }
    }

    public static final class IntValue extends ConfigValue<Integer> {
        private final int min;
        private final int max;

        IntValue(String s, String k, List<String> c, int def, int min, int max) {
            super(s, k, c, def, min + " ~ " + max);
            this.min = min;
            this.max = max;
        }

        @Override
        Integer parse(String raw) {
            int v = Integer.parseInt(raw);
            return v < min || v > max ? null : v;
        }
    }

    public static final class DoubleValue extends ConfigValue<Double> {
        private final double min;
        private final double max;

        DoubleValue(String s, String k, List<String> c, double def, double min, double max) {
            super(s, k, c, def, min + " ~ " + max);
            this.min = min;
            this.max = max;
        }

        @Override
        Double parse(String raw) {
            double v = Double.parseDouble(raw);
            return Double.isNaN(v) || v < min || v > max ? null : v;
        }
    }

    public static final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
        private final Class<E> enumClass;

        @SuppressWarnings("unchecked")
        EnumValue(String s, String k, List<String> c, E def) {
            super(s, k, c, def, null);
            this.enumClass = (Class<E>) def.getDeclaringClass();
        }

        @Override
        E parse(String raw) {
            String clean = raw.replace("\"", "").trim();
            for (E c : enumClass.getEnumConstants()) {
                if (c.name().equalsIgnoreCase(clean)) return c;
            }
            return null;
        }
    }
}
