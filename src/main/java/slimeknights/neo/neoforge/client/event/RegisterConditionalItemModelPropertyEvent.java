package slimeknights.neo.neoforge.client.event;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Registers conditional item model properties */
public class RegisterConditionalItemModelPropertyEvent extends Event implements IModBusEvent {
  public void register(Identifier id, MapCodec<? extends ConditionalItemModelProperty> codec) {
    ConditionalItemModelProperties.ID_MAPPER.put(id, codec);
  }
}
