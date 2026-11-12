package slimeknights.neo.neoforge.registries;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.HashMap;
import java.util.Map;

/** Registries that exist in NeoForge but not in vanilla/Fabric, created on demand as plain MappedRegistry instances. */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class ShimRegistries {
  private static final Map<Identifier, MappedRegistry<?>> REGISTRIES = new HashMap<>();

  private ShimRegistries() {}

  /** Creates a registry key in the neoforge namespace */
  public static <T> ResourceKey<Registry<T>> key(String name) {
    return ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("neoforge", name));
  }

  /** Gets or creates the registry for the given key */
  public static <T> MappedRegistry<T> getOrCreate(ResourceKey<? extends Registry<T>> key) {
    return (MappedRegistry<T>) REGISTRIES.computeIfAbsent(key.identifier(), id -> new MappedRegistry<>((ResourceKey) key, Lifecycle.stable()));
  }

  public static <T> MappedRegistry<T> getOrNull(ResourceKey<? extends Registry<T>> key) {
    return (MappedRegistry<T>) REGISTRIES.get(key.identifier());
  }
}
