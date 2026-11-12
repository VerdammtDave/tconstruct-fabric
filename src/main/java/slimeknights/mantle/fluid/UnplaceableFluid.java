package slimeknights.mantle.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import slimeknights.neo.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.registration.FluidBuilder;

import java.util.function.Supplier;

/** Fluid with a bucket form, but no block form (hence no flowing) */
public class UnplaceableFluid extends Fluid implements slimeknights.neo.neoforge.fluids.HasFluidType {
  /** Forge fluid attributes builder */
  private final Supplier<? extends FluidType> type;
  private final int tickRate;

  public UnplaceableFluid(FluidBuilder<?> builder) {
    this(builder.getType(), builder.getBucketKey(), builder.getExplosionResistance(), builder.getTickRate());
  }

  @SuppressWarnings("unused")  // API
  public UnplaceableFluid(Supplier<? extends FluidType> type, @Nullable ResourceKey<Item> bucketKey) {
    this(type, bucketKey, 100, 5);
  }

  public UnplaceableFluid(Supplier<? extends FluidType> type, @Nullable ResourceKey<Item> bucketKey, float explosionResistance, int tickRate) {
    super(properties(bucketKey, explosionResistance));
    this.type = type;
    this.tickRate = tickRate;
  }

  private static Fluid.Properties properties(@Nullable ResourceKey<Item> bucketKey, float explosionResistance) {
    Fluid.Properties properties = Fluid.Properties.of().explosionResistance(explosionResistance);
    if (bucketKey != null) {
      properties.bucketItem(bucketKey);
    }
    return properties;
  }

  public FluidType getFluidType() {
    return type.get();
  }

  @Override
  public boolean isFalling(FluidState state) {
    return false;
  }

  @Override
  protected boolean canBeReplacedWith(FluidState state, BlockGetter world, BlockPos pos, FluidState other, Direction side) {
    return false;
  }

  @Override
  public int getTickDelay(LevelReader world) {
    return tickRate;
  }

  @Override
  protected BlockState createLegacyBlock(FluidState state) {
    return Blocks.AIR.defaultBlockState();
  }


  /* Required methods */

  @Override
  protected Vec3 getFlow(BlockGetter world, BlockPos pos, FluidState state) {
    return Vec3.ZERO;
  }

  @Override
  public boolean isSource(FluidState state) {
    return true;
  }

  @Override
  public float getOwnHeight(FluidState state) {
    return 1;
  }

  @Override
  public float getHeight(FluidState state, BlockGetter world, BlockPos pos) {
    return 1;
  }

  @Override
  public int getAmount(FluidState state) {
    return 0;
  }

  @Override
  public VoxelShape getShape(FluidState state, BlockGetter world, BlockPos pos) {
    return Shapes.block();
  }
}
