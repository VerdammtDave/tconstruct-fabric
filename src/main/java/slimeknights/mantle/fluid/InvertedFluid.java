package slimeknights.mantle.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import slimeknights.neo.neoforge.fluids.BaseFlowingFluid;

/** Flowing fluid used by Mantle's inverted-fluid registrations. */
public class InvertedFluid extends BaseFlowingFluid {
  public InvertedFluid(Properties properties) {
    super(properties);
  }

  @Override
  public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
    FlowingFluidEffects.animate(this, level, pos, state, random);
  }

  @Override
  protected ParticleOptions getDripParticle() {
    return FlowingFluidEffects.drip(this);
  }
}
