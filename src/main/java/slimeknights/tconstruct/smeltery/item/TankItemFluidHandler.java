package slimeknights.tconstruct.smeltery.item;

import net.minecraft.world.item.ItemStack;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.library.fluid.ItemTankHandler;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;

/** Fluid handler of the tank items, which keep their fluid in the item data. */
public class TankItemFluidHandler extends ItemTankHandler {
  private final TankItem tankItem;

  public TankItemFluidHandler(TankItem tankItem, ItemStack stack) {
    super(stack.copyWithCount(1), false);
    this.tankItem = tankItem;
  }

  @Override
  protected FluidStack readFluid(ItemStack stack) {
    return tankItem.getTank(stack).getFluid();
  }

  @Override
  protected void writeFluid(ItemStack stack, FluidStack fluid) {
    TankItem.setTank(stack, fluid);
  }

  @Override
  protected int capacity() {
    return TankBlockEntity.getCapacity(container.getItem());
  }
}
