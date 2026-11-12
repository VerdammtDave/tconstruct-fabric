package slimeknights.neo.neoforge.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Menu factory that receives the extra data written by the server when opening the menu. */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
  T create(int windowId, Inventory inv, RegistryFriendlyByteBuf data);
}
