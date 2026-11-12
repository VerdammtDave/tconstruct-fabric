package slimeknights.tconstruct.library.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import slimeknights.neo.neoforge.network.handling.IPayloadContext;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends the recipes of Tinkers and Mantle to clients for the book pages. Since 26.1 a client has no recipe manager, so a dedicated
 * server has to send the recipes the book shows. They travel as JSON in small batches and are decoded on the client.
 */
public record SyncBookRecipesPacket(boolean reset, List<Identifier> ids, List<String> json) implements CustomPacketPayload {
  public static final Type<SyncBookRecipesPacket> TYPE = new Type<>(TConstruct.getResource("sync_book_recipes"));
  public static final StreamCodec<RegistryFriendlyByteBuf, SyncBookRecipesPacket> STREAM_CODEC = StreamCodec.composite(
    ByteBufCodecs.BOOL, SyncBookRecipesPacket::reset,
    Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncBookRecipesPacket::ids,
    ByteBufCodecs.stringUtf8(262144).apply(ByteBufCodecs.list()), SyncBookRecipesPacket::json,
    SyncBookRecipesPacket::new);
  private static final int BATCH = 40;

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  /** Runs on the client */
  public void handle(IPayloadContext context) {
    context.enqueueWork(() -> slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.receive(this));
  }

  /** Sends all book relevant recipes to the player, a no-op for the host of an integrated server since that client reads the server directly */
  public static void sendTo(MinecraftServer server, ServerPlayer player) {
    if (server.isSingleplayer()) {
      return;
    }
    RegistryAccess access = server.registryAccess();
    RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
    List<Identifier> ids = new ArrayList<>();
    List<String> json = new ArrayList<>();
    boolean reset = true;
    for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
      String namespace = holder.id().identifier().getNamespace();
      if (!namespace.equals(TConstruct.MOD_ID) && !namespace.equals("mantle")) {
        continue;
      }
      var encoded = Recipe.DIRECT_CODEC.encodeStart(ops, holder.value());
      if (encoded.result().isEmpty()) {
        continue;
      }
      ids.add(holder.id().identifier());
      json.add(encoded.result().get().toString());
      if (ids.size() >= BATCH) {
        TinkerNetwork.getInstance().sendTo(new SyncBookRecipesPacket(reset, List.copyOf(ids), List.copyOf(json)), player);
        reset = false;
        ids.clear();
        json.clear();
      }
    }
    TinkerNetwork.getInstance().sendTo(new SyncBookRecipesPacket(reset, List.copyOf(ids), List.copyOf(json)), player);
  }

  /** Decodes the recipes of this packet, used by the client cache */
  public List<RecipeHolder<?>> decode(RegistryAccess access) {
    RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
    List<RecipeHolder<?>> result = new ArrayList<>();
    for (int i = 0; i < ids.size(); i++) {
      try {
        JsonElement element = JsonParser.parseString(json.get(i));
        var decoded = Recipe.DIRECT_CODEC.parse(ops, element);
        if (decoded.result().isPresent()) {
          result.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, ids.get(i)), decoded.result().get()));
        }
      } catch (RuntimeException e) {
        TConstruct.LOG.warn("Failed to decode the synced book recipe {}", ids.get(i), e);
      }
    }
    return result;
  }
}
