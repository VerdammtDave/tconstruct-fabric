package slimeknights.tconstruct.library.fluid;

import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;


/**
 * Fluid handler wrapper that only allows filling
 */
public class FillOnlyFluidHandler implements IFluidHandler {
	private final IFluidHandler parent;
	public FillOnlyFluidHandler(IFluidHandler parent) {
		this.parent = parent;
	}

	@Override
	public int getTanks() {
		return parent.getTanks();
	}

	@Nonnull
	@Override
	public FluidStack getFluidInTank(int tank) {
		return parent.getFluidInTank(tank);
	}

	@Override
	public int getTankCapacity(int tank) {
		return parent.getTankCapacity(tank);
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return false;
	}

	@Override
	public int fill(FluidStack resource, slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
		return parent.fill(resource, action);
	}

	@Nonnull
	@Override
	public FluidStack drain(FluidStack resource, slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
		return FluidStack.EMPTY;
	}

	@Nonnull
	@Override
	public FluidStack drain(int maxDrain, slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
		return FluidStack.EMPTY;
	}
}
