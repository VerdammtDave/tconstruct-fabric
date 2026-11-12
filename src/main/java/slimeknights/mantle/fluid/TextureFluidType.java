package slimeknights.mantle.fluid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import slimeknights.neo.neoforge.fluids.FluidType;

/** Fluid type whose client extensions are supplied by the active NeoForge client defaults. */
public class TextureFluidType extends FluidType {
  public TextureFluidType(Properties properties) {
    super(properties);
  }

}