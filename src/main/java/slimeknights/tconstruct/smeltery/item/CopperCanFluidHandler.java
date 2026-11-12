package slimeknights.tconstruct.smeltery.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.library.fluid.ItemTankHandler;
import slimeknights.tconstruct.library.recipe.FluidValues;

/** Fluid handler of the copper can item: exactly one ingot of fluid. */
public class CopperCanFluidHandler extends ItemTankHandler {
  public CopperCanFluidHandler(ItemStack stack) {
    super(stack.copyWithCount(1), true);
  }

  @Override
  protected FluidStack readFluid(ItemStack stack) {
    Fluid fluid = CopperCanItem.getFluid(stack);
    if (fluid == Fluids.EMPTY) {
      return FluidStack.EMPTY;
    }
    FluidStack fluidStack = new FluidStack(fluid, FluidValues.INGOT);
    CompoundTag tag = CopperCanItem.getFluidTag(stack);
    if (tag != null) {
      fluidStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
    return fluidStack;
  }

  @Override
  protected void writeFluid(ItemStack stack, FluidStack fluid) {
    if (fluid.isEmpty()) {
      CopperCanItem.removeFluid(stack);
    } else {
      CopperCanItem.setFluid(stack, fluid);
    }
  }

  @Override
  protected int capacity() {
    return FluidValues.INGOT;
  }
}
