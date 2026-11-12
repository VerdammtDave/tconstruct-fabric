package slimeknights.neo.neoforge.capabilities;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Emulation of NeoForge's entity capabilities: providers are registered per entity type through
 * {@link RegisterCapabilitiesEvent}, lookups ask the providers of the entity's type in order.
 */
public final class EntityCapability<T, C> {
  private static final Map<Identifier, EntityCapability<?, ?>> ALL = new HashMap<>();

  private final Identifier name;
  private final Class<T> typeClass;
  private final Class<C> contextClass;
  private final Map<EntityType<?>, List<ICapabilityProvider<Entity, C, T>>> providers = new HashMap<>();

  private EntityCapability(Identifier name, Class<T> typeClass, Class<C> contextClass) {
    this.name = name;
    this.typeClass = typeClass;
    this.contextClass = contextClass;
  }

  @SuppressWarnings("unchecked")
  public static synchronized <T, C> EntityCapability<T, C> create(Identifier name, Class<T> typeClass, Class<C> contextClass) {
    return (EntityCapability<T, C>) ALL.computeIfAbsent(name, n -> new EntityCapability<>(n, typeClass, contextClass));
  }

  public static <T> EntityCapability<T, Void> createVoid(Identifier name, Class<T> typeClass) {
    return create(name, typeClass, Void.class);
  }

  public Identifier name() {
    return name;
  }

  public Class<T> typeClass() {
    return typeClass;
  }

  public Class<C> contextClass() {
    return contextClass;
  }

  @SuppressWarnings("unchecked")
  void register(EntityType<?> type, ICapabilityProvider<?, C, T> provider) {
    providers.computeIfAbsent(type, t -> new ArrayList<>()).add((ICapabilityProvider<Entity, C, T>) provider);
  }

  @Nullable
  public T getCapability(Entity entity, @Nullable C context) {
    List<ICapabilityProvider<Entity, C, T>> list = providers.get(entity.getType());
    if (list == null) {
      return null;
    }
    for (ICapabilityProvider<Entity, C, T> provider : list) {
      T result = provider.getCapability(entity, context);
      if (result != null) {
        return result;
      }
    }
    return null;
  }
}
