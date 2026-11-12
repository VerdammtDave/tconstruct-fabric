package slimeknights.neo.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import slimeknights.neo.bus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;

/**
 * Fires one {@link RegisterEvent} per registry on the given bus. NeoForge-only registries (conditions, ingredient types)
 * come first, then vanilla registries in their natural order (blocks come before items, so BlockItems can resolve blocks).
 */
public final class RegistryEvents {
  private RegistryEvents() {}

  public static void fireAll(IEventBus bus) {
    List<ResourceKey<? extends Registry<?>>> order = new ArrayList<>();
    order.add(NeoForgeRegistries.Keys.CONDITION_CODECS);
    order.add(NeoForgeRegistries.Keys.INGREDIENT_TYPES);
    order.add(NeoForgeRegistries.Keys.FLUID_TYPES);
    // dependencies first: blocks, fluids, entity/block entity types and attributes before items; the rest afterwards
    // fluids only reference their block lazily, but a liquid block needs its fluid instance, so fluids come first
    order.add(net.minecraft.core.registries.Registries.FLUID);
    order.add(net.minecraft.core.registries.Registries.BLOCK);
    order.add(net.minecraft.core.registries.Registries.RECIPE_TYPE);
    order.add(net.minecraft.core.registries.Registries.ENTITY_TYPE);
    order.add(net.minecraft.core.registries.Registries.ITEM);
    for (Identifier id : BuiltInRegistries.REGISTRY.keySet()) {
      Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(id);
      if (registry != null && !order.contains(registry.key())) {
        order.add(registry.key());
      }
    }
    for (ResourceKey<? extends Registry<?>> key : order) {
      bus.post(new RegisterEvent(key));
    }
  }
}
