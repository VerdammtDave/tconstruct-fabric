package slimeknights.tconstruct.library.recipe;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Recipe lookups for code that runs on both logical sides. A server level answers from its recipe manager, a client level knows
 * no recipes (the client only holds recipe displays), so the lookups return nothing there. Crafting results are server authoritative anyway.
 */
public final class SidedRecipeLookup {
  private SidedRecipeLookup() {}

  /** View of the recipes of one side */
  public record Recipes(@Nullable RecipeManager manager, @Nullable slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.RecipesView view) {
    public static final Recipes EMPTY = new Recipes(null, null);

    public Recipes(@Nullable RecipeManager manager) {
      this(manager, null);
    }

    /** All recipes of the given type */
    @SuppressWarnings("unchecked")
    public <T extends Recipe<?>> Collection<RecipeHolder<T>> byType(RecipeType<T> type) {
      if (manager == null) {
        return view == null ? List.of() : view.byType(type);
      }
      return manager.getRecipes().stream().filter(holder -> holder.value().getType() == type).map(holder -> (RecipeHolder<T>) holder).toList();
    }

    /** All recipes */
    public Collection<RecipeHolder<?>> values() {
      return manager == null ? (view == null ? List.of() : List.copyOf(view.values())) : List.copyOf(manager.getRecipes());
    }

    /** Recipe by its ID, or null */
    @Nullable
    public RecipeHolder<?> byKey(Identifier id) {
      if (manager == null) {
        if (view == null) {
          return null;
        }
        return view.byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id));
      }
      for (RecipeHolder<?> holder : manager.getRecipes()) {
        if (holder.id().identifier().equals(id)) {
          return holder;
        }
      }
      return null;
    }
  }

  /** Wraps a recipe manager */
  public static Recipes of(@Nullable RecipeManager manager) {
    return manager == null ? Recipes.EMPTY : new Recipes(manager);
  }

  /** Gets every recipe this side knows */
  public static Recipes recipes(@Nullable Level level) {
    if (level != null && level.isClientSide()) {
      // a client has no recipe manager, it reads the integrated server or the recipes the dedicated server synced
      return new Recipes(null, slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.getSnapshot().recipes());
    }
    if (level == null || level.getServer() == null) {
      return Recipes.EMPTY;
    }
    return new Recipes(level.getServer().getRecipeManager());
  }

  /** Finds the first recipe of the type that matches the input */
  public static <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getRecipeFor(@Nullable Level level, RecipeType<T> type, I input) {
    if (level == null || level.getServer() == null) {
      return Optional.empty();
    }
    return level.getServer().getRecipeManager().getRecipeFor(type, input, level);
  }

  /** Gets a recipe by ID, or null */
  @Nullable
  public static RecipeHolder<?> byId(@Nullable Level level, Identifier id) {
    return recipes(level).byKey(id);
  }
}
