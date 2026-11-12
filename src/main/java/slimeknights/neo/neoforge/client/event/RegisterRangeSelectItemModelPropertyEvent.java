package slimeknights.neo.neoforge.client.event;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Registers numeric item model properties */
public class RegisterRangeSelectItemModelPropertyEvent extends Event implements IModBusEvent {
  public void register(Identifier id, MapCodec<? extends RangeSelectItemModelProperty> codec) {
    RangeSelectItemModelProperties.ID_MAPPER.put(id, codec);
  }
}
