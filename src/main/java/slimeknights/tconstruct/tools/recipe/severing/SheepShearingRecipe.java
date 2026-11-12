package slimeknights.tconstruct.tools.recipe.severing;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Blocks;
import slimeknights.mantle.data.loadable.field.ContextKey;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.recipe.ingredient.EntityIngredient;
import slimeknights.tconstruct.library.recipe.modifiers.severing.SeveringRecipe;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.mantle.recipe.container.IEmptyContainer;


public class SheepShearingRecipe extends SeveringRecipe {
  public static final RecordLoadable<SheepShearingRecipe> LOADER = RecordLoadable.create(ContextKey.ID.requiredField(), BASE_CHANCE_FIELD, LOOTING_BONUS_FIELD, SheepShearingRecipe::new);

  public SheepShearingRecipe(Identifier id, float baseChance, float lootingBonus) {
    super(id, EntityIngredient.of(net.minecraft.world.entity.EntityTypes.SHEEP), ItemOutput.fromItem(Blocks.WOOL.white(), 2), baseChance, lootingBonus);
  }

  @Override
  public RecipeSerializer<? extends Recipe<IEmptyContainer>> getSerializer() {
    return TinkerModifiers.sheepShearing.get();
  }

  @Override
  public ItemStack getOutput(Entity entity) {
    if (entity instanceof Sheep sheep) {
      if (!sheep.isSheared() && !sheep.isBaby()) {
        return new ItemStack(Blocks.WOOL.pick(sheep.getColor()), 2);
      }
    }
    return ItemStack.EMPTY;
  }
}
