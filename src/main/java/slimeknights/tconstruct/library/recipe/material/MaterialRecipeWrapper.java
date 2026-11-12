package slimeknights.tconstruct.library.recipe.material;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;

import java.util.List;

/**
 * Datagen-only recipe wrapper carrying the extra fields used by material crafting serializers.
 * The outer Mantle wrapper changes the serializer; this wrapper carries the fields to the codec.
 */
record MaterialRecipeWrapper<T extends RecipeInput>(
  Recipe<T> recipe,
  String parts,
  int partCount,
  List<MaterialVariantId> extraMaterials
) implements Recipe<T> {
  MaterialRecipeWrapper {
    extraMaterials = List.copyOf(extraMaterials);
  }

  @Override
  public boolean matches(T input, Level level) {
    return recipe.matches(input, level);
  }

  @Override
  public ItemStack assemble(T input) {
    return recipe.assemble(input);
  }

  @Override
  public boolean isSpecial() {
    return recipe.isSpecial();
  }

  @Override
  public boolean showNotification() {
    return recipe.showNotification();
  }

  @Override
  public String group() {
    return recipe.group();
  }

  @Override
  public RecipeSerializer<? extends Recipe<T>> getSerializer() {
    return recipe.getSerializer();
  }

  @Override
  public RecipeType<? extends Recipe<T>> getType() {
    return recipe.getType();
  }

  @Override
  public PlacementInfo placementInfo() {
    return recipe.placementInfo();
  }

  @Override
  public List<RecipeDisplay> display() {
    return recipe.display();
  }

  @Override
  public RecipeBookCategory recipeBookCategory() {
    return recipe.recipeBookCategory();
  }

  /** Finds the material wrapper (datagen only; there is no serializer override wrapper on Fabric). */
  static MaterialRecipeWrapper<?> find(Recipe<?> recipe) {
    return recipe instanceof MaterialRecipeWrapper<?> wrapped ? wrapped : null;
  }

  /** Finds the original vanilla recipe below the datagen wrapper. */
  static Recipe<?> original(Recipe<?> recipe) {
    return recipe instanceof MaterialRecipeWrapper<?> wrapped ? original(wrapped.recipe()) : recipe;
  }
}
