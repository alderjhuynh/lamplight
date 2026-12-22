package com.aura.lamplight.picturesque.tpcam.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Small Gson-backed replacement for the Forge config spec used by the original
 * Shoulder Surfing port. Keeps the same builder/value API so the ported config
 * classes stay readable while serializing to plain JSON.
 */
public final class ConfigSpec {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, ConfigValue<?>> entries = new LinkedHashMap<>();
    private Path path;
    private boolean loaded;

    public boolean isLoaded() {
        return this.loaded;
    }

    public void load(Path file) {
        this.path = file;
        JsonObject root = new JsonObject();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed != null && parsed.isJsonObject()) {
                    root = parsed.getAsJsonObject();
                }
            } catch (Exception ignored) {
            }
        }

        for (Map.Entry<String, ConfigValue<?>> entry : this.entries.entrySet()) {
            JsonElement element = resolve(root, entry.getKey().split("\\."));
            entry.getValue().load(element);
        }

        this.loaded = true;
        this.save();
    }

    public void save() {
        if (this.path == null) {
            return;
        }

        JsonObject root = new JsonObject();
        for (Map.Entry<String, ConfigValue<?>> entry : this.entries.entrySet()) {
            put(root, entry.getKey().split("\\."), entry.getValue().toJson());
        }

        try {
            Path parent = this.path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (Writer writer = Files.newBufferedWriter(this.path)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException ignored) {
        }
    }

    private static JsonElement resolve(JsonObject root, String[] path) {
        JsonObject current = root;
        for (int i = 0; i < path.length; i++) {
            JsonElement element = current.get(path[i]);
            if (element == null) {
                return null;
            }

            if (i == path.length - 1) {
                return element;
            }

            if (!element.isJsonObject()) {
                return null;
            }

            current = element.getAsJsonObject();
        }

        return null;
    }

    private static void put(JsonObject root, String[] path, JsonElement value) {
        JsonObject current = root;
        for (int i = 0; i < path.length - 1; i++) {
            String key = path[i];
            JsonElement existing = current.get(key);
            if (existing == null || !existing.isJsonObject()) {
                JsonObject child = new JsonObject();
                current.add(key, child);
                current = child;
            } else {
                current = existing.getAsJsonObject();
            }
        }

        current.add(path[path.length - 1], value);
    }

    <V extends ConfigValue<?>> V register(String path, V value) {
        this.entries.put(path, value);
        return value;
    }

    private static String join(Deque<String> stack, String name) {
        if (stack.isEmpty()) {
            return name;
        }

        StringBuilder builder = new StringBuilder();
        for (String part : stack) {
            builder.append(part).append('.');
        }
        return builder.append(name).toString();
    }

    public static class Builder {
        private final ConfigSpec spec;
        private final Deque<String> stack = new ArrayDeque<>();

        public Builder(ConfigSpec spec) {
            this.spec = spec;
        }

        public Builder push(String name) {
            this.stack.addLast(name);
            return this;
        }

        public Builder pop() {
            this.stack.removeLast();
            return this;
        }

        public Builder comment(String comment) {
            return this;
        }

        public Builder translation(String translation) {
            return this;
        }

        public Builder gameRestart() {
            return this;
        }

        public <T> ConfigValue<T> define(String name, T defaultValue) {
            return this.spec.register(join(this.stack, name), new ConfigValue<>(defaultValue));
        }

        public BooleanValue define(String name, boolean defaultValue) {
            return this.spec.register(join(this.stack, name), new BooleanValue(defaultValue));
        }

        public IntValue defineInRange(String name, int defaultValue, int min, int max) {
            return this.spec.register(join(this.stack, name), new IntValue(defaultValue, min, max));
        }

        public DoubleValue defineInRange(String name, double defaultValue, double min, double max) {
            return this.spec.register(join(this.stack, name), new DoubleValue(defaultValue, min, max));
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String name, T defaultValue, T... values) {
            return this.spec.register(join(this.stack, name), new EnumValue<>(defaultValue, java.util.Arrays.asList(values)));
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String name, T defaultValue, Collection<T> values) {
            return this.spec.register(join(this.stack, name), new EnumValue<>(defaultValue, values));
        }

        public ConfigValue<List<? extends String>> defineList(
                String name,
                Supplier<? extends List<? extends String>> defaultSupplier,
                Supplier<String> newElementSupplier,
                Predicate<Object> validator) {
            return this.spec.register(join(this.stack, name), new ListValue(defaultSupplier.get(), validator));
        }
    }

    public static class ConfigValue<T> {
        protected final T defaultValue;
        protected T value;

        protected ConfigValue(T defaultValue) {
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        public T get() {
            return this.value;
        }

        public void set(T value) {
            if (value != null) {
                this.value = this.sanitize(value);
            }
        }

        public T getDefault() {
            return this.defaultValue;
        }

        protected T sanitize(T value) {
            return value;
        }

        protected void load(JsonElement element) {
            if (element == null) {
                this.value = this.defaultValue;
                return;
            }

            try {
                T parsed = this.parse(element);
                if (parsed != null) {
                    this.value = this.sanitize(parsed);
                    return;
                }
            } catch (Exception ignored) {
            }

            this.value = this.defaultValue;
        }

        protected T parse(JsonElement element) {
            return null;
        }

        protected JsonElement toJson() {
            return toJsonElement(this.value);
        }
    }

    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(boolean defaultValue) {
            super(defaultValue);
        }

        @Override
        protected Boolean parse(JsonElement element) {
            return element.getAsBoolean();
        }
    }

    public static class IntValue extends ConfigValue<Integer> {
        private final int min;
        private final int max;

        IntValue(int defaultValue, int min, int max) {
            super(defaultValue);
            this.min = min;
            this.max = max;
        }

        @Override
        protected Integer sanitize(Integer value) {
            return Math.max(this.min, Math.min(this.max, value));
        }

        @Override
        protected Integer parse(JsonElement element) {
            return element.getAsInt();
        }
    }

    public static class DoubleValue extends ConfigValue<Double> {
        private final double min;
        private final double max;

        DoubleValue(double defaultValue, double min, double max) {
            super(defaultValue);
            this.min = min;
            this.max = max;
        }

        @Override
        protected Double sanitize(Double value) {
            return Math.max(this.min, Math.min(this.max, value));
        }

        @Override
        protected Double parse(JsonElement element) {
            return element.getAsDouble();
        }
    }

    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> {
        private final Collection<T> allowed;

        EnumValue(T defaultValue, Collection<T> allowed) {
            super(defaultValue);
            this.allowed = allowed;
        }

        @Override
        protected T sanitize(T value) {
            return this.allowed.contains(value) ? value : this.defaultValue;
        }

        @Override
        protected T parse(JsonElement element) {
            String name = element.getAsString();
            for (T constant : this.allowed) {
                if (constant.name().equalsIgnoreCase(name)) {
                    return constant;
                }
            }
            return this.defaultValue;
        }
    }

    public static class ListValue extends ConfigValue<List<? extends String>> {
        private final Predicate<Object> validator;

        ListValue(List<? extends String> defaultValue, Predicate<Object> validator) {
            super(new ArrayList<>(defaultValue));
            this.validator = validator;
        }

        @Override
        protected void load(JsonElement element) {
            if (element == null || !element.isJsonArray()) {
                this.value = new ArrayList<>(this.defaultValue);
                return;
            }

            this.value = this.parse(element);
        }

        @Override
        protected List<? extends String> sanitize(List<? extends String> value) {
            List<String> result = new ArrayList<>();
            for (String entry : value) {
                if (entry != null && (this.validator == null || this.validator.test(entry))) {
                    result.add(entry);
                }
            }
            return result;
        }

        @Override
        protected List<? extends String> parse(JsonElement element) {
            List<String> result = new ArrayList<>();
            JsonArray array = element.getAsJsonArray();
            for (JsonElement item : array) {
                if (item.isJsonPrimitive()) {
                    result.add(item.getAsString());
                }
            }
            return result;
        }
    }

    private static JsonElement toJsonElement(Object value) {
        if (value == null) {
            return JsonNull.INSTANCE;
        }

        if (value instanceof Enum<?> enumValue) {
            return new JsonPrimitive(enumValue.name().toLowerCase(Locale.ROOT));
        }

        if (value instanceof Boolean bool) {
            return new JsonPrimitive(bool);
        }

        if (value instanceof Number number) {
            return new JsonPrimitive(number);
        }

        if (value instanceof Collection<?> collection) {
            JsonArray array = new JsonArray();
            for (Object item : collection) {
                array.add(toJsonElement(item));
            }
            return array;
        }

        return new JsonPrimitive(value.toString());
    }
}
