package slimeknights.neo.neoforge.fluids.capability;

import net.minecraft.world.item.ItemStack;

/** Fluid handler of an item stack */
public interface IFluidHandlerItem extends IFluidHandler {
  /** The stack in its current state, after filling or draining */
  ItemStack getContainer();
}
