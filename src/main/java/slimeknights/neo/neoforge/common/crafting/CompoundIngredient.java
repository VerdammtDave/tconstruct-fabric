package slimeknights.neo.neoforge.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** Matches if any child matches. Backed by Fabric's "any" ingredient. */
public final class CompoundIngredient {
  private CompoundIngredient() {}

  public static Ingredient of(List<Ingredient> children) {
    return children.size() == 1 ? children.get(0) : DefaultCustomIngredients.any(children.toArray(Ingredient[]::new));
  }

  public static Ingredient of(Ingredient... children) {
    return of(List.of(children));
  }
}
