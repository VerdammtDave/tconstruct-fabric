package slimeknights.tconstruct.data;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.shared.block.SlimeType;

import java.util.concurrent.CompletableFuture;

/** Generates the recipes of the slime boots and the slimesling */
public class GadgetRecipeProvider extends FabricRecipeProvider {
  public GadgetRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
    super(output, registries);
  }

  @Override
  public String getName() {
    return "Tinkers' Construct Gadget Recipes";
  }

  /** Gets the slime ball of the type */
  private static Item slimeBall(SlimeType type) {
    return type == SlimeType.EARTH ? Items.SLIME_BALL : BuiltInRegistries.ITEM.getValue(TConstruct.getResource(type.getSerializedName() + "_slime_ball"));
  }

  /** Gets the congealed slime of the type */
  private static Item congealed(SlimeType type) {
    return BuiltInRegistries.ITEM.getValue(TConstruct.getResource(type.getSerializedName() + "_congealed_slime"));
  }

  private static ResourceKey<Recipe<?>> key(String path) {
    return ResourceKey.create(Registries.RECIPE, TConstruct.getResource(path));
  }

  @Override
  protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipeContext, BootstrapContext<Advancement> advancementContext) {
    return new RecipeProvider(recipeContext, advancementContext) {
      @Override
      public void buildRecipes() {
        for (SlimeType type : SlimeType.values()) {
          Item ball = slimeBall(type);
          Item congealed = congealed(type);
          shaped(RecipeCategory.COMBAT, TinkerGadgets.slimeBoots.get(type))
            .define('A', ball)
            .define('B', congealed)
            .pattern("A A")
            .pattern("B B")
            .unlockedBy("has_item", has(congealed))
            .save(output, key("gadgets/slime_boots/" + type.getSerializedName()));
          shaped(RecipeCategory.TOOLS, TinkerGadgets.slimeSling.get(type))
            .define('S', Items.STRING)
            .define('C', congealed)
            .define('B', ball)
            .pattern("SCS")
            .pattern("B B")
            .pattern(" B ")
            .unlockedBy("has_item", has(congealed))
            .save(output, key("gadgets/slimesling/" + type.getSerializedName()));
        }
      }
    };
  }
}
