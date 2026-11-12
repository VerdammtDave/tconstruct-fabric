package slimeknights.tconstruct.library.recipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import slimeknights.neo.bus.api.IEventBus;
import slimeknights.neo.neoforge.registries.DeferredRegister;
import slimeknights.neo.neoforge.registries.DeferredHolder;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipe;
import slimeknights.tconstruct.library.recipe.modifiers.severing.SeveringRecipe;
import slimeknights.tconstruct.library.recipe.molding.MoldingRecipe;
import slimeknights.tconstruct.library.recipe.partbuilder.IPartBuilderRecipe;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe;
import slimeknights.tconstruct.library.recipe.worktable.IModifierWorktableRecipe;

/**
 * Class containing all of Continuum Construct recipe types
 */
public class TinkerRecipeTypes {
  /** Deferred instance */
  private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, TConstruct.MOD_ID);

  public static final DeferredHolder<RecipeType<IPartBuilderRecipe>, RecipeType<IPartBuilderRecipe>> PART_BUILDER = register("part_builder");
  public static final DeferredHolder<RecipeType<MaterialRecipe>, RecipeType<MaterialRecipe>> MATERIAL = register("material");
  public static final DeferredHolder<RecipeType<ITinkerStationRecipe>, RecipeType<ITinkerStationRecipe>> TINKER_STATION = register("tinker_station");
  public static final DeferredHolder<RecipeType<IModifierWorktableRecipe>, RecipeType<IModifierWorktableRecipe>> MODIFIER_WORKTABLE = register("modifier_worktable");

  // casting
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.casting.ICastingRecipe>, RecipeType<slimeknights.tconstruct.library.recipe.casting.ICastingRecipe>> CASTING_BASIN = register("casting_basin");
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.casting.ICastingRecipe>, RecipeType<slimeknights.tconstruct.library.recipe.casting.ICastingRecipe>> CASTING_TABLE = register("casting_table");
  public static final DeferredHolder<RecipeType<MoldingRecipe>, RecipeType<MoldingRecipe>> MOLDING_TABLE = register("molding_table");
  public static final DeferredHolder<RecipeType<MoldingRecipe>, RecipeType<MoldingRecipe>> MOLDING_BASIN = register("molding_basin");

  // smeltery
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe>, RecipeType<slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe>> MELTING = register("melting");
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.entitymelting.EntityMeltingRecipe>, RecipeType<slimeknights.tconstruct.library.recipe.entitymelting.EntityMeltingRecipe>> ENTITY_MELTING = register("entity_melting");
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.fuel.MeltingFuel>, RecipeType<slimeknights.tconstruct.library.recipe.fuel.MeltingFuel>> FUEL = register("fuel");
  public static final DeferredHolder<RecipeType<slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe>, RecipeType<slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe>> ALLOYING = register("alloying");

  // modifiers
  public static final DeferredHolder<RecipeType<SeveringRecipe>, RecipeType<SeveringRecipe>> SEVERING = register("severing");

  /** Internal recipe type for recipes that are not pulled by any specific crafting block */
  public static final DeferredHolder<RecipeType<Recipe<?>>, RecipeType<Recipe<?>>> DATA = register("data");

  /** Initializes the deferred register */
  public static void init(IEventBus bus) {
    TYPES.register(bus);
  }

  /**
   * Registers a new recipe type, prefixing with the mod ID
   * @param name  Recipe type name
   * @param <T>   Recipe type
   * @return  Registered recipe type
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  static <T extends Recipe<?>> DeferredHolder<RecipeType<T>, RecipeType<T>> register(String name) {
    return (DeferredHolder) TYPES.register(name, () -> new RecipeType<T>() {
      @Override
      public String toString() {
        return TConstruct.MOD_ID + ":" + name;
      }
    });
  }
}
