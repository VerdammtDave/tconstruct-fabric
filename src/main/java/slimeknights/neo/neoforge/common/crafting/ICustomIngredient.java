package slimeknights.neo.neoforge.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Stream;

/** NeoForge-style custom ingredient on top of Fabric's CustomIngredient. */
public interface ICustomIngredient extends CustomIngredient {
  @Override
  boolean test(ItemStack stack);

  @Override
  Stream<Holder<Item>> items();

  /** True if matching only depends on the item, false if the stack must be tested */
  boolean isSimple();

  IngredientType<?> getType();

  @Override
  default boolean requiresTesting() {
    return !isSimple();
  }

  @Override
  default CustomIngredientSerializer<?> getSerializer() {
    return getType().serializer();
  }
}
