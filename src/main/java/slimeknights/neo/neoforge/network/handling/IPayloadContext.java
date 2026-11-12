package slimeknights.neo.neoforge.network.handling;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

import java.util.concurrent.CompletableFuture;

/** Context passed to payload handlers, emulating NeoForge's IPayloadContext. Handlers run on the game thread on Fabric. */
public interface IPayloadContext {
  /** The player that sent the packet (server side) or the local player (client side) */
  Player player();

  /** Which direction the packet travelled */
  PacketFlow flow();

  /** Runs the task on the game thread. Fabric already dispatches handlers there, so this runs immediately. */
  default CompletableFuture<Void> enqueueWork(Runnable task) {
    try {
      task.run();
      return CompletableFuture.completedFuture(null);
    } catch (Throwable t) {
      return CompletableFuture.failedFuture(t);
    }
  }

  /** Sends a packet back to the sender */
  void reply(CustomPacketPayload payload);
}
