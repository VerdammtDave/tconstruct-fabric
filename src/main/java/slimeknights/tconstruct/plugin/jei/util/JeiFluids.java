package slimeknights.tconstruct.plugin.jei.util;

import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.fabric.ingredients.fluids.JeiFluidIngredient;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import slimeknights.neo.neoforge.fluids.FluidStack;
import mezz.jei.api.fabric.constants.FabricTypes;

import java.util.ArrayList;
import java.util.List;

/** Converts between the fluid stacks of the mod (millibuckets) and JEI's Fabric fluid ingredients (droplets, 81 per millibucket) */
public final class JeiFluids {
  private static final long DROPLETS_PER_MB = 81;

  private JeiFluids() {}

  /** Converts a fluid stack for JEI */
  public static IJeiFluidIngredient toJei(FluidStack stack) {
    return new JeiFluidIngredient(FluidVariant.of(stack.getFluid()), (long) stack.getAmount() * DROPLETS_PER_MB);
  }

  /** Converts fluid stacks for JEI */
  public static List<IJeiFluidIngredient> toJei(List<FluidStack> stacks) {
    List<IJeiFluidIngredient> result = new ArrayList<>(stacks.size());
    for (FluidStack stack : stacks) {
      result.add(toJei(stack));
    }
    return result;
  }

  /** Converts a JEI fluid back to a fluid stack */
  public static FluidStack fromJei(IJeiFluidIngredient ingredient) {
    return new FluidStack(ingredient.getFluidVariant().getFluid(), (int) (ingredient.getAmount() / DROPLETS_PER_MB));
  }

  /** Gets the fluid displayed in the slot, or empty */
  public static FluidStack displayed(IRecipeSlotView slot) {
    return slot.getDisplayedIngredient(FabricTypes.FLUID_STACK).map(JeiFluids::fromJei).orElse(FluidStack.EMPTY);
  }

  /** Converts a capacity in millibuckets to the unit of the JEI fluid renderer */
  public static long droplets(long millibuckets) {
    return millibuckets * DROPLETS_PER_MB;
  }
}
