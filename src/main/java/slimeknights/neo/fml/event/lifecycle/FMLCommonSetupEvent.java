package slimeknights.neo.fml.event.lifecycle;

import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Setup phase after registration. Fabric has no separate phase, so this is posted at the end of the mod initializer. */
public class FMLCommonSetupEvent extends Event implements IModBusEvent {
  /** Runs the task right away, there is no parallel dispatch on Fabric */
  public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
    work.run();
    return java.util.concurrent.CompletableFuture.completedFuture(null);
  }
}
