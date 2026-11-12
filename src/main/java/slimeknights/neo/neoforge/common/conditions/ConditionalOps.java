package slimeknights.neo.neoforge.common.conditions;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

/** Pairs a DynamicOps with the condition context to test conditions against. Replaces NeoForge's wrapping ops. */
public record ConditionalOps<T>(DynamicOps<T> ops, ICondition.IContext context) {
  /** Ops for JSON data loaders: conditions are tested against the live tags of the running server */
  public static ConditionalOps<JsonElement> live() {
    return new ConditionalOps<>(JsonOps.INSTANCE, LiveConditionContext.INSTANCE);
  }
}
