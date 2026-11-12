package slimeknights.neo.neoforge.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Emulation of the NeoForge BaseFlowingFluid: a vanilla flowing fluid that is described by {@link Properties}.
 * Since 26.4 a flowing fluid is ONE fluid that has the source and flowing forms as states, there is no separate flowing fluid any more.
 */
public class BaseFlowingFluid extends FlowingFluid implements HasFluidType {
  private final Properties properties;

  public BaseFlowingFluid(Properties properties) {
    super(toVanilla(properties));
    this.properties = properties;
  }

  /** Vanilla properties for the fluid, the bucket is referenced by its registry key because the item registers later */
  private static Fluid.Properties toVanilla(Properties properties) {
    Fluid.Properties vanilla = Fluid.Properties.of().explosionResistance(properties.explosionResistance);
    if (properties.bucketKey != null) {
      vanilla.bucketItem(properties.bucketKey);
    }
    return vanilla;
  }

  /** Gets the type of this fluid */
  @Override
  public FluidType getFluidType() {
    return properties.fluidType.get();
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
  protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
    return direction == Direction.DOWN && other.getType() != this;
  }

  @Override
  public int getTickDelay(LevelReader level) {
    return properties.tickRate;
  }

  @Override
  protected BlockState createLegacyBlock(FluidState state) {
    if (properties.block != null) {
      return properties.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
    return Blocks.AIR.defaultBlockState();
  }

  /** Describes a flowing fluid, same builder as NeoForge uses */
  public static class Properties {
    private final Supplier<? extends FluidType> fluidType;
    private boolean canConvertToSource = false;
    private int slopeFindDistance = 4;
    private int levelDecreasePerBlock = 1;
    private float explosionResistance = 1;
    private int tickRate = 5;
    @Nullable
    private ResourceKey<Item> bucketKey;
    @Nullable
    private Supplier<? extends Item> bucket;
    @Nullable
    private Supplier<? extends LiquidBlock> block;

    /** The still and flowing arguments are kept for source compatibility with NeoForge, the fluid is a single instance now */
    public Properties(Supplier<? extends FluidType> fluidType, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
      this.fluidType = fluidType;
    }

    public Properties canConvertToSource(boolean canConvert) { this.canConvertToSource = canConvert; return this; }
    public Properties bucket(Supplier<? extends Item> bucket) { this.bucket = bucket; return this; }
    /** Registry key of the bucket item, needed as the fluid is created before the item */
    public Properties bucketKey(@Nullable ResourceKey<Item> key) { this.bucketKey = key; return this; }
    public Properties block(Supplier<? extends LiquidBlock> block) { this.block = block; return this; }
    public Properties slopeFindDistance(int distance) { this.slopeFindDistance = distance; return this; }
    public Properties levelDecreasePerBlock(int decrease) { this.levelDecreasePerBlock = decrease; return this; }
    public Properties explosionResistance(float resistance) { this.explosionResistance = resistance; return this; }
    public Properties tickRate(int tickRate) { this.tickRate = tickRate; return this; }
  }
}
