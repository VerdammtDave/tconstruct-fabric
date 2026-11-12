package slimeknights.neo.neoforge.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.FluidType;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Lookup of fluid handlers for block entities and items. Replaces NeoForge's capability lookup for fluids:
 * block entity types and items register a provider, other code asks for the handler through the find methods.
 */
public final class FluidCapabilities {
  private static final Map<BlockEntityType<?>,BiFunction<BlockEntity,Direction,IFluidHandler>> BLOCK_ENTITIES = new IdentityHashMap<>();
  private static final Map<Item,Function<ItemStack,IFluidHandlerItem>> ITEMS = new IdentityHashMap<>();

  private FluidCapabilities() {}

  /** Registers the fluid handler provider of a block entity type */
  @SuppressWarnings("unchecked")
  public static <BE extends BlockEntity> void registerBlockEntity(BlockEntityType<BE> type, BiFunction<? super BE,Direction,IFluidHandler> provider) {
    BLOCK_ENTITIES.put(type, (be, side) -> provider.apply((BE) be, side));
    // hoppers and other mods reach the same handler through Fabric's transfer API
    slimeknights.tconstruct.common.FabricTransfer.registerFluids(type, provider);
  }

  /** Registers the fluid handler provider of an item */
  public static void registerItem(Item item, Function<ItemStack,IFluidHandlerItem> provider) {
    ITEMS.put(item, provider);
  }

  /** Finds the fluid handler of a block, or null if it has none */
  @Nullable
  public static IFluidHandler findBlock(Level level, BlockPos pos, @Nullable Direction side) {
    BlockEntity be = level.getBlockEntity(pos);
    if (be == null) {
      return null;
    }
    BiFunction<BlockEntity,Direction,IFluidHandler> provider = BLOCK_ENTITIES.get(be.getType());
    if (provider != null) {
      return provider.apply(be, side);
    }
    return be instanceof IFluidHandler handler ? handler : null;
  }

  /** Finds the fluid handler of a single item, or null if it cannot hold fluids */
  @Nullable
  public static IFluidHandlerItem findItem(ItemStack stack) {
    if (stack.isEmpty()) {
      return null;
    }
    Function<ItemStack,IFluidHandlerItem> provider = ITEMS.get(stack.getItem());
    if (provider != null) {
      return provider.apply(stack);
    }
    if (stack.getItem() instanceof BucketItem bucket) {
      return new BucketHandler(stack.copyWithCount(1), bucket.content);
    }
    return null;
  }

  /** Handler of a bucket: empty buckets accept a bucket of any fluid that has a bucket item, full buckets give their fluid back */
  private static class BucketHandler implements IFluidHandlerItem {
    private ItemStack container;
    private final Fluid content;

    private BucketHandler(ItemStack container, Fluid content) {
      this.container = container;
      this.content = content;
    }

    @Override
    public ItemStack getContainer() {
      return container;
    }

    private boolean isEmptyBucket() {
      return content == Fluids.EMPTY;
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { return isEmptyBucket() ? FluidStack.EMPTY : new FluidStack(content, FluidType.BUCKET_VOLUME); }
    @Override public int getTankCapacity(int tank) { return FluidType.BUCKET_VOLUME; }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return isEmptyBucket() && slimeknights.mantle.fluid.FluidBuckets.get(stack.getFluid()) != net.minecraft.world.item.Items.AIR; }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
      if (!isEmptyBucket() || resource.getAmount() < FluidType.BUCKET_VOLUME || slimeknights.mantle.fluid.FluidBuckets.get(resource.getFluid()) == net.minecraft.world.item.Items.AIR) {
        return 0;
      }
      if (action.execute()) {
        container = new ItemStack(slimeknights.mantle.fluid.FluidBuckets.get(resource.getFluid()));
      }
      return FluidType.BUCKET_VOLUME;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
      if (isEmptyBucket() || !resource.is(content)) {
        return FluidStack.EMPTY;
      }
      return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
      if (isEmptyBucket() || maxDrain < FluidType.BUCKET_VOLUME) {
        return FluidStack.EMPTY;
      }
      if (action.execute()) {
        container = new ItemStack(net.minecraft.world.item.Items.BUCKET);
      }
      return new FluidStack(content, FluidType.BUCKET_VOLUME);
    }
  }
}
