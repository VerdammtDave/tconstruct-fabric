package slimeknights.neo.neoforge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Emulation of NeoForge's RegisterEvent. One event is fired per registry, in registry order (see {@link RegistryEvents}).
 * Calls for other registries than the one being fired are ignored, exactly like in NeoForge.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class RegisterEvent extends Event implements IModBusEvent {
  private final ResourceKey<? extends Registry<?>> registryKey;

  public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey) {
    this.registryKey = registryKey;
  }

  public ResourceKey<? extends Registry<?>> getRegistryKey() {
    return registryKey;
  }

  /** Gets the registry being filled */
  public Registry<?> getRegistry() {
    return lookup(registryKey);
  }

  public <T> Registry<T> getRegistry(ResourceKey<? extends Registry<T>> key) {
    return key.equals(registryKey) ? (Registry<T>) lookup(registryKey) : null;
  }

  /** Registers a value lazily; the supplier is only called if this event is for the given registry */
  public <T> void register(ResourceKey<? extends Registry<T>> key, Identifier name, Supplier<T> valueSupplier) {
    if (key.equals(registryKey)) {
      put((Registry<T>) lookup(key), name, valueSupplier.get());
    }
  }

  /** Registers values via a helper; the callback is only called if this event is for the given registry */
  public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<RegisterHelper<T>> consumer) {
    if (key.equals(registryKey)) {
      Registry<T> registry = (Registry<T>) lookup(key);
      consumer.accept((name, value) -> put(registry, name, value));
    }
  }

  @FunctionalInterface
  public interface RegisterHelper<T> {
    void register(Identifier name, T value);

    default void register(ResourceKey<T> key, T value) {
      register(key.identifier(), value);
    }
  }

  private static <T> void put(Registry<T> registry, Identifier name, T value) {
    ResourceKey<T> key = ResourceKey.create((ResourceKey) registry.key(), name);
    Holder.Reference<T> holder = Registry.registerForHolder(registry, key, value);
    DeferredRegister.notifyRegistered(registry.key(), holder);
  }

  private static Registry<?> lookup(ResourceKey<? extends Registry<?>> key) {
    Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key.identifier());
    if (registry == null) {
      registry = ShimRegistries.getOrNull((ResourceKey) key);
    }
    if (registry == null) {
      throw new IllegalStateException("Unknown registry " + key);
    }
    return registry;
  }
}
