package slimeknights.neo.neoforge.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.world.item.crafting.Ingredient;

/** Matches the base but not the subtracted ingredient. Backed by Fabric's "difference" ingredient. */
public final class DifferenceIngredient {
  private DifferenceIngredient() {}

  public static Ingredient of(Ingredient base, Ingredient subtracted) {
    return DefaultCustomIngredients.difference(base, subtracted);
  }
}
