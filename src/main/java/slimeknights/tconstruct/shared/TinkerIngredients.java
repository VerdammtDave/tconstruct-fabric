package slimeknights.tconstruct.shared;

import slimeknights.neo.bus.api.SubscribeEvent;
import slimeknights.neo.neoforge.registries.NeoForgeRegistries;
import slimeknights.neo.neoforge.registries.RegisterEvent;
import slimeknights.tconstruct.library.recipe.ingredient.MaterialIngredient;
import slimeknights.tconstruct.library.recipe.ingredient.MaterialValueIngredient;

/** Registers the material ingredient types, the other custom ingredient types are registered by the common and tool modules */
public class TinkerIngredients {
  /** Some types are already registered by other modules, only add the missing ones */
  private static <T extends slimeknights.neo.neoforge.common.crafting.IngredientType<?>> void registerOnce(RegisterEvent event, net.minecraft.resources.Identifier id, java.util.function.Supplier<T> type) {
    if (!event.getRegistry(NeoForgeRegistries.Keys.INGREDIENT_TYPES).containsKey(id)) {
      event.register(NeoForgeRegistries.Keys.INGREDIENT_TYPES, id, () -> type.get());
    }
  }

  @SubscribeEvent
  void registerIngredientTypes(RegisterEvent event) {
    if (event.getRegistryKey() == NeoForgeRegistries.Keys.INGREDIENT_TYPES) {
      registerOnce(event, MaterialIngredient.ID, () -> MaterialIngredient.TYPE);
      registerOnce(event, MaterialValueIngredient.ID, () -> MaterialValueIngredient.TYPE);
    }
  }
}
