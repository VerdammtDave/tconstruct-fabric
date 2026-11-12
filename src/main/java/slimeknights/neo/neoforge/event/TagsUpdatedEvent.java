package slimeknights.neo.neoforge.event;

import net.minecraft.core.RegistryAccess;

/** Posted on the shared bus after tags were (re)loaded. Wired to Fabric's tags loaded callback. */
public class TagsUpdatedEvent {
  private final RegistryAccess registryAccess;
  private final boolean client;

  public TagsUpdatedEvent(RegistryAccess registryAccess, boolean client) {
    this.registryAccess = registryAccess;
    this.client = client;
  }

  public RegistryAccess getLookupProvider() { return registryAccess; }
  public RegistryAccess getRegistryAccess() { return registryAccess; }
  public boolean isIntegratedServer() { return !client; }
}
