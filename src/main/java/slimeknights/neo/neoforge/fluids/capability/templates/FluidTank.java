package slimeknights.neo.neoforge.fluids.capability.templates;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.IFluidTank;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;

import java.util.function.Predicate;

/** Simple single fluid tank, emulation of the NeoForge FluidTank */
public class FluidTank implements IFluidHandler, IFluidTank {
  protected Predicate<FluidStack> validator;
  protected FluidStack fluid = FluidStack.EMPTY;
  protected int capacity;

  public FluidTank(int capacity) {
    this(capacity, stack -> true);
  }

  public FluidTank(int capacity, Predicate<FluidStack> validator) {
    this.capacity = capacity;
    this.validator = validator;
  }

  public FluidTank setCapacity(int capacity) {
    this.capacity = capacity;
    return this;
  }

  public FluidTank setValidator(Predicate<FluidStack> validator) {
    if (validator != null) {
      this.validator = validator;
    }
    return this;
  }

  /** Called whenever the contents change */
  protected void onContentsChanged() {}

  public void setFluid(FluidStack stack) {
    this.fluid = stack;
  }

  public boolean isEmpty() {
    return fluid.isEmpty();
  }

  public int getSpace() {
    return Math.max(0, capacity - fluid.getAmount());
  }

  @Override public FluidStack getFluid() { return fluid; }
  @Override public int getFluidAmount() { return fluid.getAmount(); }
  @Override public int getCapacity() { return capacity; }
  @Override public boolean isFluidValid(FluidStack stack) { return validator.test(stack); }
  @Override public int getTanks() { return 1; }
  @Override public FluidStack getFluidInTank(int tank) { return fluid; }
  @Override public int getTankCapacity(int tank) { return capacity; }
  @Override public boolean isFluidValid(int tank, FluidStack stack) { return isFluidValid(stack); }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (resource.isEmpty() || !isFluidValid(resource)) {
      return 0;
    }
    if (action.simulate()) {
      if (fluid.isEmpty()) {
        return Math.min(capacity, resource.getAmount());
      }
      if (!FluidStack.isSameFluidSameComponents(fluid, resource)) {
        return 0;
      }
      return Math.min(capacity - fluid.getAmount(), resource.getAmount());
    }
    if (fluid.isEmpty()) {
      fluid = resource.copyWithAmount(Math.min(capacity, resource.getAmount()));
      onContentsChanged();
      return fluid.getAmount();
    }
    if (!FluidStack.isSameFluidSameComponents(fluid, resource)) {
      return 0;
    }
    int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
    if (filled > 0) {
      fluid.grow(filled);
      onContentsChanged();
    }
    return filled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(resource, fluid)) {
      return FluidStack.EMPTY;
    }
    return drain(resource.getAmount(), action);
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    int drained = Math.min(fluid.getAmount(), maxDrain);
    FluidStack stack = fluid.copyWithAmount(drained);
    if (action.execute() && drained > 0) {
      fluid.shrink(drained);
      if (fluid.getAmount() <= 0) {
        fluid = FluidStack.EMPTY;
      }
      onContentsChanged();
    }
    return drained > 0 ? stack : FluidStack.EMPTY;
  }

  /** Writes the contents to a tag */
  public CompoundTag writeToNBT(HolderLookup.Provider registries, CompoundTag tag) {
    if (!fluid.isEmpty()) {
      tag.put("fluid", FluidStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), fluid).getOrThrow());
    }
    return tag;
  }

  /** Reads the contents from a tag */
  public FluidTank readFromNBT(HolderLookup.Provider registries, CompoundTag tag) {
    fluid = tag.get("fluid") == null ? FluidStack.EMPTY
      : FluidStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("fluid")).result().orElse(FluidStack.EMPTY);
    return this;
  }
}
