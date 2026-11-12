package slimeknights.tconstruct.library.client.recipe;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import slimeknights.tconstruct.library.recipe.SyncBookRecipesPacket;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recipes for the client side book pages. Since 26.1 a client holds no recipe manager. In singleplayer and on a LAN host the recipes come
 * from the integrated server, on a dedicated server the server sends the Tinkers and Mantle recipes in {@link SyncBookRecipesPacket}.
 */
public final class ClientRecipeCache {
  private ClientRecipeCache() {}

  /** Recipes received from a dedicated server for the current connection */
  private static final Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> RECEIVED = new HashMap<>();
  private static long revision = 0;

  /** Recipes of the integrated server or the ones received from a dedicated server */
  public record RecipesView(MinecraftServer server, Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> received) {
    /** All recipes */
    public Collection<RecipeHolder<?>> values() {
      return server != null ? server.getRecipeManager().getRecipes() : List.copyOf(received.values());
    }

    /** All recipes of the given type */
    @SuppressWarnings("unchecked")
    public <T extends Recipe<?>> Collection<RecipeHolder<T>> byType(RecipeType<T> type) {
      return values().stream()
                     .filter(holder -> holder.value().getType() == type)
                     .map(holder -> (RecipeHolder<T>) holder)
                     .toList();
    }

    /** Gets a recipe by key, or null */
    public RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key) {
      if (server != null) {
        return server.getRecipeManager().byKey(key).orElse(null);
      }
      return received.get(key);
    }
  }

  /** Snapshot of the recipes available to the client */
  public record Snapshot(RegistryAccess registryAccess, RecipesView recipes, long revision) {}

  /** Gets the current snapshot */
  public static Snapshot getSnapshot() {
    Minecraft mc = Minecraft.getInstance();
    MinecraftServer server = mc.getSingleplayerServer();
    RegistryAccess access = mc.level != null ? mc.level.registryAccess() : RegistryAccess.EMPTY;
    return new Snapshot(access, new RecipesView(server, RECEIVED), server == null ? revision : 1);
  }

  /** Called on the client thread with a batch of recipes from the server */
  public static void receive(SyncBookRecipesPacket packet) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null) {
      return;
    }
    if (packet.reset()) {
      RECEIVED.clear();
    }
    for (RecipeHolder<?> holder : packet.decode(mc.level.registryAccess())) {
      RECEIVED.put(holder.id(), holder);
    }
    revision++;
  }

  /** Drops the recipes of the old connection */
  public static void clear() {
    RECEIVED.clear();
    revision++;
  }
}
