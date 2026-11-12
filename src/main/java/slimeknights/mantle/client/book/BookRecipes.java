package slimeknights.mantle.client.book;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import javax.annotation.Nullable;

/**
 * File: BookRecipes.java.
 *
 * Recipes the server synced to this client, for book pages that show a recipe by ID
 * ({@code mantle:crafting} and {@code mantle:smelting}).
 *
 * Why: before Minecraft 26.1 every client had the full recipe manager, so books simply looked the recipe
 * up in the client level. Since 26.1 a client level only holds recipe displays; the server sends the
 * recipes of the types that some mod requested through {@code OnDatapackSyncEvent#sendRecipes}, and
 * NeoForge hands them to the client in {@link RecipesReceivedEvent}. Pages used to fall back to the
 * integrated server only, so in multiplayer they drew an empty grid. This keeps the received map for
 * the connection and drops it on logout. Mods whose books show recipes must request those recipe types
 * on the server (Continuum Construct requests the crafting type for its books).
 */
public final class BookRecipes {
  private BookRecipes() {}

  /** Registers the client listeners, called once during client setup. Nothing to do: recipes come from the integrated server */
  public static void init() {}

  /**
   * Gets a recipe by key. Only available in singleplayer or on a LAN host, where the integrated server holds the recipes;
   * on a dedicated server the client has no recipe manager any more, so book pages that show a recipe stay empty.
   * @param key  Recipe key
   * @return  Recipe holder, or null if not available
   */
  @Nullable
  public static RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key) {
    return slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.getSnapshot().recipes().byKey(key);
  }
}
