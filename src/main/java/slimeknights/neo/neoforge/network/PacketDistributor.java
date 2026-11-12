package slimeknights.neo.neoforge.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Server to client packet sending, emulating the common parts of NeoForge's PacketDistributor. */
public final class PacketDistributor {
  private PacketDistributor() {}

  public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
    ServerPlayNetworking.send(player, payload);
  }

  private static net.minecraft.server.MinecraftServer currentServer;

  /** Remembers the running server, called from the mod initializer on server start and stop */
  public static void setServer(net.minecraft.server.MinecraftServer server) {
    currentServer = server;
  }

  public static void sendToAllPlayers(CustomPacketPayload payload) {
    if (currentServer == null) {
      throw new IllegalStateException("No server is running");
    }
    sendToAllPlayers(currentServer, payload);
  }

  public static void sendToAllPlayers(net.minecraft.server.MinecraftServer server, CustomPacketPayload payload) {
    for (ServerPlayer player : PlayerLookup.all(server)) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload) {
    for (ServerPlayer player : PlayerLookup.tracking(entity)) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
    sendToPlayersTrackingEntity(entity, payload);
    if (entity instanceof ServerPlayer self) {
      ServerPlayNetworking.send(self, payload);
    }
  }
}
