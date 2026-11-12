package slimeknights.neo.neoforge.registries;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import slimeknights.neo.neoforge.common.conditions.ICondition;
import slimeknights.neo.neoforge.common.crafting.IngredientType;

/** NeoForge's extra registries, backed by plain registries managed by {@link ShimRegistries}. */
public final class NeoForgeRegistries {
  private NeoForgeRegistries() {}

  public static final class Keys {
    public static final ResourceKey<Registry<MapCodec<? extends ICondition>>> CONDITION_CODECS = ShimRegistries.key("condition_codecs");
    public static final ResourceKey<Registry<IngredientType<?>>> INGREDIENT_TYPES = ShimRegistries.key("ingredient_type");

    public static final ResourceKey<Registry<slimeknights.neo.neoforge.fluids.FluidType>> FLUID_TYPES = ShimRegistries.key("fluid_type");

    private Keys() {}
  }

  public static final Registry<MapCodec<? extends ICondition>> CONDITION_SERIALIZERS = ShimRegistries.getOrCreate(Keys.CONDITION_CODECS);
  public static final Registry<IngredientType<?>> INGREDIENT_TYPES = ShimRegistries.getOrCreate(Keys.INGREDIENT_TYPES);
  public static final Registry<slimeknights.neo.neoforge.fluids.FluidType> FLUID_TYPES = ShimRegistries.getOrCreate(Keys.FLUID_TYPES);
}
