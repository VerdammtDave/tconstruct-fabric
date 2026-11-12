package slimeknights.neo.neoforge.common.conditions;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.server.MinecraftServer;
import slimeknights.neo.neoforge.server.ServerLifecycleHooks;

import java.util.Collection;
import java.util.Collections;

/**
 * Condition context for data loaders that run after tags: asks the running server's registries for tag contents.
 * Falls back to the static registries when no server is available yet (early client data).
 */
public enum LiveConditionContext implements ICondition.IContext {
  INSTANCE;

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
    MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
    Registry<T> registry = null;
    if (server != null) {
      registry = server.registryAccess().lookup(key.registry()).orElse(null);
    }
    if (registry == null) {
      registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.registry().identifier());
    }
    if (registry == null) {
      return Collections.emptyList();
    }
    return registry.get(key).<Collection<Holder<T>>>map(set -> ((HolderSet.Named<T>) set).stream().toList()).orElse(Collections.emptyList());
  }
}
