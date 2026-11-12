package slimeknights.neo.neoforge.client.event;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.resources.Identifier;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Registers item model types (the "type" field of an item model definition) */
public class RegisterItemModelsEvent extends Event implements IModBusEvent {
  public void register(Identifier id, MapCodec<? extends ItemModel.Unbaked> codec) {
    net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE, id, codec);
  }
}
