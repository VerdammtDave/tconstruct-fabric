package slimeknights.neo.neoforge.common;

import slimeknights.neo.bus.api.IEventBus;
import slimeknights.neo.bus.api.SimpleEventBus;

public final class NeoForge {
  /** Shared bus for game events. Events that Fabric already provides as callbacks are NOT posted here. */
  public static final IEventBus EVENT_BUS = new SimpleEventBus();

  private NeoForge() {}
}
