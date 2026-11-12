package slimeknights.neo.neoforge.registries;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import slimeknights.neo.bus.api.IEventBus;
import slimeknights.neo.neoforge.common.conditions.ConditionBridge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Emulation of NeoForge's DeferredRegister for Fabric.
 * Entries are queued by register(...) and written into the real registry when {@link #register(IEventBus)} is called
 * (call it from the mod initializer, in the order that dependencies require).
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class DeferredRegister<T> {
  private final ResourceKey<? extends Registry<T>> registryKey;
  private final String namespace;
  private final Map<DeferredHolder<T, ? extends T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
  private boolean registered = false;

  protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
    this.registryKey = registryKey;
    this.namespace = namespace;
  }

  public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String namespace) {
    return new DeferredRegister<>(key, namespace);
  }

  public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
    return new DeferredRegister<>(registry.key(), namespace);
  }

  public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> supplier) {
    if (registered) {
      throw new IllegalStateException("Cannot add entries to a register that has already been registered: " + registryKey);
    }
    ResourceKey<T> key = ResourceKey.create((ResourceKey) registryKey, Identifier.fromNamespaceAndPath(namespace, name));
    DeferredHolder<T, I> holder = DeferredHolder.create(key);
    entries.put(holder, supplier);
    return holder;
  }

  public <I extends T> DeferredHolder<T, I> register(String name, Function<Identifier, ? extends I> factory) {
    Identifier id = Identifier.fromNamespaceAndPath(namespace, name);
    return register(name, () -> factory.apply(id));
  }

  /**
   * Hooks this register to the bus: its entries are written when the RegisterEvent of its registry is fired.
   * Before a bus is wired up (static initializers), call {@link #register()} to write immediately.
   */
  public void register(IEventBus bus) {
    bus.addListener(RegisterEvent.class, event -> {
      if (event.getRegistryKey().equals(registryKey)) {
        register();
      }
    });
  }

  /** Hooks values of NeoForge-only registries into the Fabric equivalents */
  static void notifyRegistered(ResourceKey<? extends Registry<?>> registryKey, Holder.Reference<?> holder) {
    Object value = holder.value();
    Identifier id = holder.key().identifier();
    if (value instanceof RegistrationAware aware) {
      aware.onRegistered(id);
    }
    if (registryKey.equals(NeoForgeRegistries.Keys.CONDITION_CODECS)) {
      ConditionBridge.register(id, (MapCodec) value);
    }
  }

  public void register() {
    if (registered) {
      return;
    }
    registered = true;
    Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
    if (registry == null) {
      registry = ShimRegistries.getOrNull(registryKey);
    }
    if (registry == null) {
      throw new IllegalStateException("Unknown registry " + registryKey);
    }
    for (Map.Entry<DeferredHolder<T, ? extends T>, Supplier<? extends T>> entry : new ArrayList<>(entries.entrySet())) {
      DeferredHolder<T, ? extends T> holder = entry.getKey();
      T value = entry.getValue().get();
      Holder.Reference<T> reference = Registry.registerForHolder(registry, holder.getKey(), value);
      holder.bind(reference);
      notifyRegistered(registryKey, reference);
    }
  }

  public Collection<DeferredHolder<T, ? extends T>> getEntries() {
    return Collections.unmodifiableCollection(entries.keySet());
  }

  public String getNamespace() {
    return namespace;
  }

  public ResourceKey<? extends Registry<T>> getRegistryKey() {
    return registryKey;
  }
}
