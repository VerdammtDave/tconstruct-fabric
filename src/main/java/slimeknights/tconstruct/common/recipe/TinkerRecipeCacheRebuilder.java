package slimeknights.tconstruct.common.recipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.RecipesView;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingLookup;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingRecipe;
import slimeknights.tconstruct.library.recipe.casting.material.ToolCastingRecipe;
import slimeknights.tconstruct.library.recipe.fuel.MeltingFuel;
import slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipe;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialFluidRecipe;

import java.util.List;
import java.util.stream.Stream;

/** Rebuilds the client side recipe caches from the recipes the client can see (integrated server or synced from a dedicated server) */
public final class TinkerRecipeCacheRebuilder {
  private TinkerRecipeCacheRebuilder() {}

  /** Rebuilds the material, material casting and fuel lookups from a view of the recipes */
  public static void rebuildClient(RegistryAccess registryAccess, RecipesView recipes) {
    MaterialRecipeCache.setDisplayRegistryAccess(registryAccess);
    MaterialRecipeCache.rebuildRecipes(getRecipes(recipes, TinkerRecipeTypes.MATERIAL.get(), MaterialRecipe.class));

    List<MaterialCastingRecipe> materialCastingRecipes = Stream.concat(
      getRecipes(recipes, TinkerRecipeTypes.CASTING_TABLE.get(), MaterialCastingRecipe.class).stream(),
      getRecipes(recipes, TinkerRecipeTypes.CASTING_BASIN.get(), MaterialCastingRecipe.class).stream()).toList();
    List<ToolCastingRecipe> toolCastingRecipes = Stream.concat(
      getRecipes(recipes, TinkerRecipeTypes.CASTING_TABLE.get(), ToolCastingRecipe.class).stream(),
      getRecipes(recipes, TinkerRecipeTypes.CASTING_BASIN.get(), ToolCastingRecipe.class).stream()).toList();
    List<MaterialFluidRecipe> fluids = getRecipes(recipes, TinkerRecipeTypes.DATA.get(), MaterialFluidRecipe.class);
    MaterialCastingLookup.rebuildRecipesExact(fluids, materialCastingRecipes, toolCastingRecipes);
    MeltingFuelLookup.rebuild(getRecipes(recipes, TinkerRecipeTypes.FUEL.get(), MeltingFuel.class));
  }

  /** Gets all recipes of the given type and class */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static <C> List<C> getRecipes(RecipesView recipes, RecipeType<?> type, Class<C> clazz) {
    return ((java.util.Collection<RecipeHolder<?>>) (java.util.Collection) recipes.byType((RecipeType) type)).stream()
      .map(holder -> holder.value())
      .filter(clazz::isInstance)
      .map(clazz::cast)
      .toList();
  }
}
