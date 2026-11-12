package slimeknights.neo.neoforge.common;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Emulation of NeoForge's ModConfigSpec with the same builder API. Values are kept in memory with their defaults;
 * {@link #load(Path)} reads and writes a JSON file (groups become nested objects) so the pack can be configured.
 */
public class ModConfigSpec {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

  private final Map<String, ConfigValue<?>> values;

  private ModConfigSpec(Map<String, ConfigValue<?>> values) {
    this.values = values;
  }

  /** Loads values from the file if present and writes the file back so new options appear with their defaults. */
  public void load(Path file) {
    JsonObject root = new JsonObject();
    if (Files.exists(file)) {
      try (Reader reader = Files.newBufferedReader(file)) {
        JsonElement parsed = com.google.gson.JsonParser.parseReader(reader);
        if (parsed.isJsonObject()) {
          root = parsed.getAsJsonObject();
        }
      } catch (IOException | RuntimeException e) {
        System.err.println("[tconstruct] could not read config " + file + ", using defaults: " + e);
      }
    }
    for (Map.Entry<String, ConfigValue<?>> entry : values.entrySet()) {
      JsonElement element = find(root, entry.getKey());
      if (element != null) {
        entry.getValue().fromJson(element);
      }
    }
    JsonObject out = new JsonObject();
    for (Map.Entry<String, ConfigValue<?>> entry : values.entrySet()) {
      put(out, entry.getKey(), entry.getValue().toJson());
    }
    try {
      Files.createDirectories(file.getParent());
      try (Writer writer = Files.newBufferedWriter(file)) {
        GSON.toJson(out, writer);
      }
    } catch (IOException e) {
      System.err.println("[tconstruct] could not write config " + file + ": " + e);
    }
  }

  private static JsonElement find(JsonObject root, String path) {
    JsonElement current = root;
    for (String part : path.split("\\.")) {
      if (current == null || !current.isJsonObject() || !current.getAsJsonObject().has(part)) {
        return null;
      }
      current = current.getAsJsonObject().get(part);
    }
    return current;
  }

  private static void put(JsonObject root, String path, JsonElement value) {
    String[] parts = path.split("\\.");
    JsonObject current = root;
    for (int i = 0; i < parts.length - 1; i++) {
      JsonElement child = current.get(parts[i]);
      if (child == null || !child.isJsonObject()) {
        child = new JsonObject();
        current.add(parts[i], child);
      }
      current = child.getAsJsonObject();
    }
    current.add(parts[parts.length - 1], value);
  }

  // ---- values

  public static class ConfigValue<T> implements Supplier<T> {
    protected final String path;
    protected final T defaultValue;
    protected T value;
    protected final Predicate<Object> validator;

    protected ConfigValue(String path, T defaultValue, Predicate<Object> validator) {
      this.path = path;
      this.defaultValue = defaultValue;
      this.value = defaultValue;
      this.validator = validator;
    }

    @Override
    public T get() { return value; }

    public T getRaw() { return value; }

    public T getDefault() { return defaultValue; }

    public void set(T value) { this.value = value; }

    public void save() {}

    public void clearCache() {}

    public String getPath() { return path; }

    @SuppressWarnings("unchecked")
    void fromJson(JsonElement element) {
      try {
        Object parsed = parse(element);
        if (parsed != null && validator.test(parsed)) {
          this.value = (T) parsed;
        }
      } catch (RuntimeException e) {
        // keep default on malformed entries
      }
    }

    protected Object parse(JsonElement element) {
      if (defaultValue instanceof Boolean) return element.getAsBoolean();
      if (defaultValue instanceof Integer) return element.getAsInt();
      if (defaultValue instanceof Long) return element.getAsLong();
      if (defaultValue instanceof Double) return element.getAsDouble();
      if (defaultValue instanceof Float) return element.getAsFloat();
      if (defaultValue instanceof String) return element.getAsString();
      if (defaultValue instanceof List<?>) {
        List<Object> list = new ArrayList<>();
        for (JsonElement child : element.getAsJsonArray()) {
          list.add(child.getAsString());
        }
        return list;
      }
      return null;
    }

    JsonElement toJson() {
      Object v = value;
      if (v instanceof Boolean b) return new JsonPrimitive(b);
      if (v instanceof Number n) return new JsonPrimitive(n);
      if (v instanceof Enum<?> e) return new JsonPrimitive(e.name());
      if (v instanceof List<?> l) {
        JsonArray array = new JsonArray();
        for (Object o : l) array.add(String.valueOf(o));
        return array;
      }
      return new JsonPrimitive(String.valueOf(v));
    }
  }

  public static class BooleanValue extends ConfigValue<Boolean> implements java.util.function.BooleanSupplier {
    @Override public boolean getAsBoolean() { return get(); }
    BooleanValue(String path, boolean def) { super(path, def, o -> true); }
  }

  public static class IntValue extends ConfigValue<Integer> {
    private final int min, max;
    IntValue(String path, int def, int min, int max) { super(path, def, o -> o instanceof Integer i && i >= min && i <= max); this.min = min; this.max = max; }
  }

  public static class LongValue extends ConfigValue<Long> {
    LongValue(String path, long def, long min, long max) { super(path, def, o -> o instanceof Long l && l >= min && l <= max); }
  }

  public static class DoubleValue extends ConfigValue<Double> {
    DoubleValue(String path, double def, double min, double max) { super(path, def, o -> o instanceof Double d && d >= min && d <= max); }
  }

  public static class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
    private final Class<E> type;
    EnumValue(String path, E def) { super(path, def, o -> true); this.type = def.getDeclaringClass(); }

    @Override
    protected Object parse(JsonElement element) {
      return Enum.valueOf(type, element.getAsString().toUpperCase(java.util.Locale.ROOT));
    }
  }

  // ---- builder

  public static class Builder {
    private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();
    private final List<String> groups = new ArrayList<>();

    private String path(String name) {
      return groups.isEmpty() ? name : String.join(".", groups) + "." + name;
    }

    private <V extends ConfigValue<?>> V add(V value) {
      values.put(value.getPath(), value);
      return value;
    }

    public Builder comment(String... lines) { return this; }
    public Builder comment(String line) { return this; }
    public Builder translation(String key) { return this; }
    public Builder worldRestart() { return this; }
    public Builder gameRestart() { return this; }
    public Builder push(String group) { groups.add(group); return this; }
    public Builder push(List<String> path) { groups.addAll(path); return this; }
    public Builder pop() { groups.remove(groups.size() - 1); return this; }
    public Builder pop(int count) { for (int i = 0; i < count; i++) pop(); return this; }

    public BooleanValue define(String name, boolean def) { return add(new BooleanValue(path(name), def)); }
    public <T> ConfigValue<T> define(String name, T def) { return add(new ConfigValue<>(path(name), def, o -> true)); }
    public <T> ConfigValue<T> define(String name, T def, Predicate<Object> validator) { return add(new ConfigValue<>(path(name), def, validator)); }
    public <T> ConfigValue<T> define(String name, Supplier<T> def, Predicate<Object> validator) { return add(new ConfigValue<>(path(name), def.get(), validator)); }

    public IntValue defineInRange(String name, int def, int min, int max) { return add(new IntValue(path(name), def, min, max)); }
    public LongValue defineInRange(String name, long def, long min, long max) { return add(new LongValue(path(name), def, min, max)); }
    public DoubleValue defineInRange(String name, double def, double min, double max) { return add(new DoubleValue(path(name), def, min, max)); }

    public <E extends Enum<E>> EnumValue<E> defineEnum(String name, E def) { return add(new EnumValue<>(path(name), def)); }

    public <T> ConfigValue<List<? extends T>> defineList(String name, List<? extends T> def, Predicate<Object> validator) {
      return add(new ConfigValue<>(path(name), def, validator));
    }

    public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String name, List<? extends T> def, Predicate<Object> validator) {
      return defineList(name, def, validator);
    }

    public ModConfigSpec build() { return new ModConfigSpec(values); }

    /** Runs the factory with this builder and pairs its result with the built spec */
    public <T> org.apache.commons.lang3.tuple.Pair<T, ModConfigSpec> configure(java.util.function.Function<Builder, T> consumer) {
      T instance = consumer.apply(this);
      return org.apache.commons.lang3.tuple.Pair.of(instance, build());
    }
  }
}
