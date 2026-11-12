package slimeknights.neo.neoforge.common.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import slimeknights.neo.neoforge.registries.NeoForgeRegistries;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Emulation of NeoForge's data load condition. JSON format is identical, key is "neoforge:conditions". */
public interface ICondition {
  String DEFAULT_FIELD = "neoforge:conditions";

  Codec<ICondition> CODEC = Codec.lazyInitialized(() -> NeoForgeRegistries.CONDITION_SERIALIZERS.byNameCodec().dispatch(ICondition::codec, Function.identity()));
  Codec<List<ICondition>> LIST_CODEC = Codec.lazyInitialized(() -> CODEC.listOf());

  boolean test(IContext context);

  MapCodec<? extends ICondition> codec();

  /** Checks the conditions array on the given JSON object, if any. Returns true if there are none or all pass. */
  static <T> boolean conditionsMatched(ConditionalOps<T> ops, T json) {
    if (!(json instanceof JsonObject object) || !object.has(DEFAULT_FIELD)) {
      return true;
    }
    JsonElement conditions = object.get(DEFAULT_FIELD);
    List<ICondition> parsed = LIST_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, conditions).getOrThrow(IllegalStateException::new);
    for (ICondition condition : parsed) {
      if (!condition.test(ops.context())) {
        return false;
      }
    }
    return true;
  }

  /** Writes the given conditions onto the JSON object */
  static <T> void writeConditions(DynamicOps<T> ops, T json, List<ICondition> conditions) {
    if (json instanceof JsonObject object && !conditions.isEmpty()) {
      JsonArray array = (JsonArray) LIST_CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, conditions).getOrThrow();
      object.add(DEFAULT_FIELD, array);
    }
  }

  /** Context available while testing conditions. */
  interface IContext {
    /** Context with no tags available, returns empty tags */
    IContext EMPTY = new IContext() {
      @Override
      public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        return Collections.emptyList();
      }
    };

    /** Context where tags are not loaded yet, requesting one is an error */
    IContext TAGS_INVALID = new IContext() {
      @Override
      public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        throw new UnsupportedOperationException("Tags are not available in this context: " + key);
      }
    };

    <T> Collection<Holder<T>> getTag(TagKey<T> key);

    default <T> java.util.Map<net.minecraft.resources.Identifier, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) {
      return Collections.emptyMap();
    }
  }
}
