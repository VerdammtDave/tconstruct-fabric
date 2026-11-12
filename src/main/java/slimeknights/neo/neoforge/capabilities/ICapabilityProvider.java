package slimeknights.neo.neoforge.capabilities;

import org.jetbrains.annotations.Nullable;

/** Provides a capability instance for an object (entity, item stack, ...), or null if unsupported. */
@FunctionalInterface
public interface ICapabilityProvider<O, C, T> {
  @Nullable
  T getCapability(O object, C context);
}
