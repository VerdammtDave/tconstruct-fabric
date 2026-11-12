package slimeknights.neo.fml.event.lifecycle;

import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Client setup phase, posted at the end of the client initializer. */
public class FMLClientSetupEvent extends Event implements IModBusEvent {
  public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
    work.run();
    return java.util.concurrent.CompletableFuture.completedFuture(null);
  }
}
