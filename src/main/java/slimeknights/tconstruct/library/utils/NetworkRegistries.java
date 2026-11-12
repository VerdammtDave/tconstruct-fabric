package slimeknights.tconstruct.library.utils;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** 26.4 hands out the registries of a network buffer as plain HolderGetter.Provider, the connection buffers are created from a RegistryAccess */
public final class NetworkRegistries {
  private NetworkRegistries() {}

  /** Registry access of the buffer */
  public static RegistryAccess access(RegistryFriendlyByteBuf buffer) {
    if (buffer.registries() instanceof RegistryAccess access) {
      return access;
    }
    throw new IllegalStateException("The buffer was not created from a registry access: " + buffer.registries());
  }
}
