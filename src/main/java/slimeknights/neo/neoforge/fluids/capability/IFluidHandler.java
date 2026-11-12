package slimeknights.neo.neoforge.fluids.capability;

import slimeknights.neo.neoforge.fluids.FluidStack;

/** Emulation of the classic NeoForge fluid handler interface */
public interface IFluidHandler {
  /** Whether a fill or drain really changes the tank */
  enum FluidAction {
    EXECUTE, SIMULATE;

    public boolean execute() {
      return this == EXECUTE;
    }

    public boolean simulate() {
      return this == SIMULATE;
    }
  }

  int getTanks();
  FluidStack getFluidInTank(int tank);
  int getTankCapacity(int tank);
  boolean isFluidValid(int tank, FluidStack stack);
  int fill(FluidStack resource, FluidAction action);
  FluidStack drain(FluidStack resource, FluidAction action);
  FluidStack drain(int maxDrain, FluidAction action);
}
