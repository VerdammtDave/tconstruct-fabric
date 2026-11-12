package slimeknights.neo.neoforge.network.event;

import slimeknights.neo.neoforge.network.registration.PayloadRegistrar;

/** Event passed to payload registration callbacks. Posted once from the mod initializer. */
public class RegisterPayloadHandlersEvent {
  public PayloadRegistrar registrar(String version) {
    return new PayloadRegistrar(version);
  }
}
