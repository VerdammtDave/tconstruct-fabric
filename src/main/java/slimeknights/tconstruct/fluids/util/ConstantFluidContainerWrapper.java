package slimeknights.tconstruct.fluids.util;

import net.minecraft.world.item.ItemStack;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandlerItem;

/** Fluid handler for a full container item that holds a fixed amount of a fluid and turns into the empty container when drained. */
public class ConstantFluidContainerWrapper implements IFluidHandlerItem {
  private final FluidStack fluid;
  private final ItemStack emptyStack;
  private ItemStack container;

  public ConstantFluidContainerWrapper(ItemStack container, FluidStack fluid, ItemStack emptyStack) {
    this.container = container;
    this.fluid = fluid;
    this.emptyStack = emptyStack;
  }

  @Override
  public ItemStack getContainer() {
    return container;
  }

  private boolean isFull() {
    return !container.isEmpty() && container != emptyStack && !ItemStack.isSameItem(container, emptyStack);
  }

  @Override public int getTanks() { return 1; }
  @Override public FluidStack getFluidInTank(int tank) { return isFull() ? fluid.copy() : FluidStack.EMPTY; }
  @Override public int getTankCapacity(int tank) { return fluid.getAmount(); }
  @Override public boolean isFluidValid(int tank, FluidStack stack) { return stack.is(fluid.getFluid()); }
  @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    if (!isFull() || !resource.is(fluid.getFluid())) {
      return FluidStack.EMPTY;
    }
    return drain(resource.getAmount(), action);
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    if (!isFull() || maxDrain < fluid.getAmount()) {
      return FluidStack.EMPTY;
    }
    if (action.execute()) {
      container = emptyStack.copy();
    }
    return fluid.copy();
  }
}
