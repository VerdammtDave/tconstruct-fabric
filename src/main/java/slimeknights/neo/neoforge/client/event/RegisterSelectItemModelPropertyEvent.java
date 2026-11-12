package slimeknights.neo.neoforge.client.event;

import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Registers select item model properties */
public class RegisterSelectItemModelPropertyEvent extends Event implements IModBusEvent {
  public void register(Identifier id, SelectItemModelProperty.Type<?, ?> type) {
    net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, id, type);
  }
}
