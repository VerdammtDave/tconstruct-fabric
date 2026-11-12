package slimeknights.neo.neoforge.fluids;

import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;

/** A single tank, emulation of the NeoForge IFluidTank */
public interface IFluidTank {
  FluidStack getFluid();
  int getFluidAmount();
  int getCapacity();
  boolean isFluidValid(FluidStack stack);
  int fill(FluidStack resource, IFluidHandler.FluidAction action);
  FluidStack drain(int maxDrain, IFluidHandler.FluidAction action);
  FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action);
}
