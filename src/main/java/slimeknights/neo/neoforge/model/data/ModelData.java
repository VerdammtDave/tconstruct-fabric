package slimeknights.neo.neoforge.model.data;

import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/** Extra data handed to models for rendering, a small stand-in for NeoForge's ModelData. */
public final class ModelData {
  public static final ModelData EMPTY = new ModelData(Map.of());

  private final Map<ModelProperty<?>, Object> properties;

  private ModelData(Map<ModelProperty<?>, Object> properties) {
    this.properties = properties;
  }

  public static Builder builder() {
    return new Builder();
  }

  public boolean has(ModelProperty<?> property) {
    return properties.containsKey(property);
  }

  @Nullable
  @SuppressWarnings("unchecked")
  public <T> T get(ModelProperty<T> property) {
    return (T) properties.get(property);
  }

  public Builder derive() {
    Builder builder = new Builder();
    builder.properties.putAll(properties);
    return builder;
  }

  public static final class Builder {
    private final Map<ModelProperty<?>, Object> properties = new IdentityHashMap<>();

    private Builder() {}

    public <T> Builder with(ModelProperty<T> property, T value) {
      if (!property.test(value)) {
        throw new IllegalArgumentException("Value " + value + " is not valid for property " + property);
      }
      properties.put(property, value);
      return this;
    }

    public ModelData build() {
      return new ModelData(Map.copyOf(properties));
    }
  }
}
