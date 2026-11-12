package slimeknights.neo.neoforge.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** Matches if all children match. Backed by Fabric's "all" ingredient. */
public final class IntersectionIngredient {
  private IntersectionIngredient() {}

  public static Ingredient of(List<Ingredient> children) {
    return children.size() == 1 ? children.get(0) : DefaultCustomIngredients.all(children.toArray(Ingredient[]::new));
  }

  public static Ingredient of(Ingredient... children) {
    return of(List.of(children));
  }
}
