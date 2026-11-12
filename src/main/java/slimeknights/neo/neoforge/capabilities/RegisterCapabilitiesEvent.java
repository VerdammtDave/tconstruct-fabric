package slimeknights.neo.neoforge.capabilities;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

/** Fired once after all registries are filled, so mods can register capability providers. */
public class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
  public <T, C, E extends Entity> void registerEntity(EntityCapability<T, C> capability, EntityType<E> type, ICapabilityProvider<? super E, C, T> provider) {
    capability.register(type, provider);
  }

  public <T, C> void registerItem(ItemCapability<T, C> capability, ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
    for (ItemLike item : items) {
      capability.register(item.asItem(), provider);
    }
  }

  /** Registers for every item that is currently registered */
  public <T, C> void registerItem(ItemCapability<T, C> capability, ICapabilityProvider<ItemStack, C, T> provider, Iterable<Item> items) {
    for (Item item : items) {
      capability.register(item, provider);
    }
  }
}
