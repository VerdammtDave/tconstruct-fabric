package slimeknights.tconstruct.library.fluid;

import net.minecraft.world.item.ItemStack;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandlerItem;

/** Fluid handler for an item that stores a single fluid in its data. Subclasses define how the fluid is read and written. */
public abstract class ItemTankHandler implements IFluidHandlerItem {
  protected ItemStack container;
  /** If true the item only fills and drains completely, nothing in between */
  private final boolean atomic;

  protected ItemTankHandler(ItemStack container, boolean atomic) {
    this.container = container;
    this.atomic = atomic;
  }

  /** Reads the fluid stored in the stack */
  protected abstract FluidStack readFluid(ItemStack stack);

  /** Writes the fluid to the stack, an empty stack clears it */
  protected abstract void writeFluid(ItemStack stack, FluidStack fluid);

  /** Gets the capacity of the item */
  protected abstract int capacity();

  @Override
  public ItemStack getContainer() {
    return container;
  }

  @Override public int getTanks() { return 1; }
  @Override public FluidStack getFluidInTank(int tank) { return readFluid(container); }
  @Override public int getTankCapacity(int tank) { return capacity(); }
  @Override public boolean isFluidValid(int tank, FluidStack stack) { return !stack.isEmpty(); }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (resource.isEmpty() || container.isEmpty()) {
      return 0;
    }
    FluidStack current = readFluid(container);
    if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, resource)) {
      return 0;
    }
    int space = capacity() - current.getAmount();
    int filled = Math.min(space, resource.getAmount());
    if (filled <= 0 || (atomic && filled < capacity())) {
      return 0;
    }
    if (action.execute()) {
      writeFluid(container, resource.copyWithAmount(current.getAmount() + filled));
    }
    return filled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    FluidStack current = readFluid(container);
    if (current.isEmpty() || !FluidStack.isSameFluidSameComponents(current, resource)) {
      return FluidStack.EMPTY;
    }
    return drain(resource.getAmount(), action);
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    FluidStack current = readFluid(container);
    if (current.isEmpty() || maxDrain <= 0) {
      return FluidStack.EMPTY;
    }
    int drained = Math.min(current.getAmount(), maxDrain);
    if (atomic && drained < current.getAmount()) {
      return FluidStack.EMPTY;
    }
    FluidStack result = current.copyWithAmount(drained);
    if (action.execute()) {
      writeFluid(container, drained >= current.getAmount() ? FluidStack.EMPTY : current.copyWithAmount(current.getAmount() - drained));
    }
    return result;
  }
}
