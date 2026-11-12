package slimeknights.neo.neoforge.fluids.capability.templates;

import net.minecraft.world.item.ItemStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandlerItem;

/** Item fluid handler that never holds anything */
public class EmptyFluidHandlerItem extends EmptyFluidHandler implements IFluidHandlerItem {
  private final ItemStack container;

  public EmptyFluidHandlerItem(ItemStack container) {
    this.container = container;
  }

  @Override
  public ItemStack getContainer() {
    return container;
  }
}
