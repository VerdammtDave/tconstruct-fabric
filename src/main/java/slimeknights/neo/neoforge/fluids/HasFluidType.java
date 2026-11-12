package slimeknights.neo.neoforge.fluids;

/** Implemented by mod fluids that bring their own physical properties, see {@link FluidType#of} */
public interface HasFluidType {
  FluidType getFluidType();
}
