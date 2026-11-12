package slimeknights.neo.neoforge.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Emulation of the NeoForge BaseFlowingFluid: a vanilla flowing fluid that is described by {@link Properties}.
 * The properties know the {@link FluidType}, the source and flowing fluid, the bucket and the block.
 */
public abstract class BaseFlowingFluid extends FlowingFluid implements HasFluidType {
  /** Level property of flowing fluid states */
  public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL_FLOWING;

  private final Properties properties;

  protected BaseFlowingFluid(Properties properties) {
    this.properties = properties;
  }

  /** Gets the type of this fluid */
  @Override
  public FluidType getFluidType() {
    return properties.fluidType.get();
  }

  @Override
  public Fluid getFlowing() {
    return properties.flowing.get();
  }

  @Override
  public Fluid getSource() {
    return properties.still.get();
  }

  @Override
  protected boolean canConvertToSource(ServerLevel level) {
    return properties.canConvertToSource;
  }

  @Override
  protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
    BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
    net.minecraft.world.level.block.Block.dropResources(state, level, pos, blockEntity);
  }

  @Override
  protected int getSlopeFindDistance(LevelReader level) {
    return properties.slopeFindDistance;
  }

  @Override
  protected int getDropOff(LevelReader level) {
    return properties.levelDecreasePerBlock;
  }

  @Override
  public Item getBucket() {
    return properties.bucket == null ? Items.AIR : properties.bucket.get();
  }

  @Override
  protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
    return direction == Direction.DOWN && !isSame(fluid);
  }

  @Override
  public int getTickDelay(LevelReader level) {
    return properties.tickRate;
  }

  @Override
  protected float getExplosionResistance() {
    return properties.explosionResistance;
  }

  @Override
  protected BlockState createLegacyBlock(FluidState state) {
    if (properties.block != null) {
      return properties.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
    return Blocks.AIR.defaultBlockState();
  }

  @Override
  public boolean isSame(Fluid fluid) {
    return fluid == properties.still.get() || fluid == properties.flowing.get();
  }

  /** Particle shown when this fluid drips */
  @Nullable
  protected ParticleOptions getDripParticle() {
    return ParticleTypes.DRIPPING_WATER;
  }

  /** Flowing variant */
  public static class Flowing extends BaseFlowingFluid {
    public Flowing(Properties properties) {
      super(properties);
      registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
      super.createFluidStateDefinition(builder);
      builder.add(LEVEL);
    }

    @Override
    public int getAmount(FluidState state) {
      return state.getValue(LEVEL);
    }

    @Override
    public boolean isSource(FluidState state) {
      return false;
    }
  }

  /** Source variant */
  public static class Source extends BaseFlowingFluid {
    public Source(Properties properties) {
      super(properties);
    }

    @Override
    public int getAmount(FluidState state) {
      return 8;
    }

    @Override
    public boolean isSource(FluidState state) {
      return true;
    }
  }

  /** Describes a flowing fluid, same builder as NeoForge uses */
  public static class Properties {
    private final Supplier<? extends FluidType> fluidType;
    private final Supplier<? extends Fluid> still;
    private final Supplier<? extends Fluid> flowing;
    private boolean canConvertToSource = false;
    private int slopeFindDistance = 4;
    private int levelDecreasePerBlock = 1;
    private float explosionResistance = 1;
    private int tickRate = 5;
    @Nullable
    private Supplier<? extends Item> bucket;
    @Nullable
    private Supplier<? extends LiquidBlock> block;

    public Properties(Supplier<? extends FluidType> fluidType, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
      this.fluidType = fluidType;
      this.still = still;
      this.flowing = flowing;
    }

    public Properties canConvertToSource(boolean canConvert) { this.canConvertToSource = canConvert; return this; }
    public Properties bucket(Supplier<? extends Item> bucket) { this.bucket = bucket; return this; }
    public Properties block(Supplier<? extends LiquidBlock> block) { this.block = block; return this; }
    public Properties slopeFindDistance(int distance) { this.slopeFindDistance = distance; return this; }
    public Properties levelDecreasePerBlock(int decrease) { this.levelDecreasePerBlock = decrease; return this; }
    public Properties explosionResistance(float resistance) { this.explosionResistance = resistance; return this; }
    public Properties tickRate(int tickRate) { this.tickRate = tickRate; return this; }
  }
}
