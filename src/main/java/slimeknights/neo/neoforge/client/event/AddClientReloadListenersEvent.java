package slimeknights.neo.neoforge.client.event;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Lets mods add resource pack reload listeners on the client. Registration goes straight to Fabric's resource loader. */
public class AddClientReloadListenersEvent extends Event implements IModBusEvent {
  public void addListener(Identifier id, PreparableReloadListener listener) {
    ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id, listener);
  }
}
