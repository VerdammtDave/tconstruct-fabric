package slimeknights.neo.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import slimeknights.neo.neoforge.registries.RegistrationAware;

/** Serializer for a custom ingredient. Registers itself with Fabric's CustomIngredientSerializer once the id is known. */
public final class IngredientType<T extends ICustomIngredient> implements RegistrationAware {
  private final MapCodec<T> codec;
  private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;
  private Identifier id;
  private CustomIngredientSerializer<T> serializer;

  public IngredientType(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
    this.codec = codec;
    this.streamCodec = streamCodec;
  }

  public IngredientType(MapCodec<T> codec) {
    // no hand written network format: send the ingredient through its codec, needed for the recipe sync of JEI
    this(codec, net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec.codec()));
  }

  public MapCodec<T> codec() {
    return codec;
  }

  public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
    return streamCodec;
  }

  public Identifier id() {
    return id;
  }

  /** Fabric serializer for this type, only valid after registration */
  public CustomIngredientSerializer<T> serializer() {
    if (serializer == null) {
      throw new IllegalStateException("Ingredient type was not registered yet");
    }
    return serializer;
  }

  @Override
  public void onRegistered(Identifier id) {
    this.id = id;
    this.serializer = new CustomIngredientSerializer<>() {
      @Override
      public Identifier getIdentifier() {
        return id;
      }

      @Override
      public MapCodec<T> getCodec() {
        return codec;
      }

      @Override
      public StreamCodec<RegistryFriendlyByteBuf, T> getStreamCodec() {
        return streamCodec;
      }
    };
    CustomIngredientSerializer.register(serializer);
  }
}
