package slimeknights.neo.neoforge.server;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** Gives access to the running server, set from Fabric's server lifecycle events by the mod initializer. */
public final class ServerLifecycleHooks {
  private static volatile MinecraftServer currentServer;

  private ServerLifecycleHooks() {}

  public static void setCurrentServer(@Nullable MinecraftServer server) {
    currentServer = server;
  }

  @Nullable
  public static MinecraftServer getCurrentServer() {
    return currentServer;
  }
}
