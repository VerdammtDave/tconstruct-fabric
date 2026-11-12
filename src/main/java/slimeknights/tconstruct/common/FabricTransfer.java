package slimeknights.tconstruct.common;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.neo.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Bridges the handlers of the NeoForge style item and fluid API to Fabric's transfer API, so hoppers and other mods can
 * move items and fluids in and out of the smeltery blocks. Changes are simulated while a transaction is open and executed
 * when the transaction commits.
 */
public final class FabricTransfer {
  /** Fabric amounts are droplets, a millibucket is 81 of them */
  private static final long DROPLETS_PER_MB = 81;

  private FabricTransfer() {}

  /** Registers the item handler of a block entity type with Fabric's item storage */
  @SuppressWarnings("unchecked")
  public static <BE extends BlockEntity> void registerItems(BlockEntityType<BE> type, BiFunction<? super BE, @Nullable Direction, @Nullable IItemHandler> provider) {
    net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.registerForBlockEntity((be, side) -> {
      IItemHandler handler = provider.apply((BE) be, side);
      return handler == null ? null : new ItemStorageAdapter(handler);
    }, type);
  }

  /** Registers the fluid handler of a block entity type with Fabric's fluid storage */
  @SuppressWarnings("unchecked")
  public static <BE extends BlockEntity> void registerFluids(BlockEntityType<BE> type, BiFunction<? super BE, @Nullable Direction, @Nullable IFluidHandler> provider) {
    net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity((be, side) -> {
      IFluidHandler handler = provider.apply((BE) be, side);
      return handler == null ? null : new FluidStorageAdapter(handler);
    }, type);
  }

  /** Item handler as Fabric item storage */
  public record ItemStorageAdapter(IItemHandler handler) implements Storage<ItemVariant> {
    @Override
    public long insert(ItemVariant variant, long maxAmount, TransactionContext transaction) {
      if (variant.isBlank() || maxAmount <= 0) {
        return 0;
      }
      int wanted = (int) Math.min(maxAmount, variant.getItem().getDefaultMaxStackSize());
      ItemStack remaining = variant.toStack(wanted);
      for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
        remaining = handler.insertItem(slot, remaining, true);
      }
      int inserted = wanted - remaining.getCount();
      if (inserted > 0) {
        ItemStack toInsert = variant.toStack(inserted);
        transaction.addCloseCallback((ctx, result) -> {
          if (result == TransactionContext.Result.COMMITTED) {
            ItemStack left = toInsert.copy();
            for (int slot = 0; slot < handler.getSlots() && !left.isEmpty(); slot++) {
              left = handler.insertItem(slot, left, false);
            }
          }
        });
      }
      return inserted;
    }

    @Override
    public long extract(ItemVariant variant, long maxAmount, TransactionContext transaction) {
      if (variant.isBlank() || maxAmount <= 0) {
        return 0;
      }
      int wanted = (int) Math.min(maxAmount, variant.getItem().getDefaultMaxStackSize());
      int extracted = 0;
      List<int[]> plan = new ArrayList<>();
      for (int slot = 0; slot < handler.getSlots() && extracted < wanted; slot++) {
        ItemStack inSlot = handler.getStackInSlot(slot);
        if (!inSlot.isEmpty() && variant.matches(inSlot)) {
          ItemStack taken = handler.extractItem(slot, wanted - extracted, true);
          if (!taken.isEmpty()) {
            plan.add(new int[] {slot, taken.getCount()});
            extracted += taken.getCount();
          }
        }
      }
      if (extracted > 0) {
        transaction.addCloseCallback((ctx, result) -> {
          if (result == TransactionContext.Result.COMMITTED) {
            for (int[] step : plan) {
              handler.extractItem(step[0], step[1], false);
            }
          }
        });
      }
      return extracted;
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator() {
      List<StorageView<ItemVariant>> views = new ArrayList<>(handler.getSlots());
      for (int slot = 0; slot < handler.getSlots(); slot++) {
        views.add(new ItemSlotView(handler, slot));
      }
      return views.iterator();
    }
  }

  /** One slot of an item handler */
  private record ItemSlotView(IItemHandler handler, int slot) implements StorageView<ItemVariant> {
    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
      ItemStack inSlot = handler.getStackInSlot(slot);
      if (inSlot.isEmpty() || !resource.matches(inSlot)) {
        return 0;
      }
      ItemStack taken = handler.extractItem(slot, (int) Math.min(maxAmount, inSlot.getCount()), true);
      if (!taken.isEmpty()) {
        int count = taken.getCount();
        transaction.addCloseCallback((ctx, result) -> {
          if (result == TransactionContext.Result.COMMITTED) {
            handler.extractItem(slot, count, false);
          }
        });
      }
      return taken.getCount();
    }

    @Override
    public boolean isResourceBlank() {
      return handler.getStackInSlot(slot).isEmpty();
    }

    @Override
    public ItemVariant getResource() {
      return ItemVariant.of(handler.getStackInSlot(slot));
    }

    @Override
    public long getAmount() {
      return handler.getStackInSlot(slot).getCount();
    }

    @Override
    public long getCapacity() {
      return handler.getSlotLimit(slot);
    }
  }

  /** Fluid handler as Fabric fluid storage */
  public record FluidStorageAdapter(IFluidHandler handler) implements Storage<FluidVariant> {
    private static FluidStack toStack(FluidVariant variant, long droplets) {
      return new FluidStack(variant.typeHolder(), (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB), variant.getComponentsPatch());
    }

    @Override
    public long insert(FluidVariant variant, long maxAmount, TransactionContext transaction) {
      if (variant.isBlank() || maxAmount < DROPLETS_PER_MB) {
        return 0;
      }
      FluidStack stack = toStack(variant, maxAmount);
      int filled = handler.fill(stack.copy(), IFluidHandler.FluidAction.SIMULATE);
      if (filled > 0) {
        FluidStack toFill = stack.copyWithAmount(filled);
        transaction.addCloseCallback((ctx, result) -> {
          if (result == TransactionContext.Result.COMMITTED) {
            handler.fill(toFill, IFluidHandler.FluidAction.EXECUTE);
          }
        });
      }
      return filled * DROPLETS_PER_MB;
    }

    @Override
    public long extract(FluidVariant variant, long maxAmount, TransactionContext transaction) {
      if (variant.isBlank() || maxAmount < DROPLETS_PER_MB) {
        return 0;
      }
      FluidStack stack = toStack(variant, maxAmount);
      FluidStack drained = handler.drain(stack.copy(), IFluidHandler.FluidAction.SIMULATE);
      if (!drained.isEmpty()) {
        FluidStack toDrain = stack.copyWithAmount(drained.getAmount());
        transaction.addCloseCallback((ctx, result) -> {
          if (result == TransactionContext.Result.COMMITTED) {
            handler.drain(toDrain, IFluidHandler.FluidAction.EXECUTE);
          }
        });
      }
      return drained.getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator() {
      List<StorageView<FluidVariant>> views = new ArrayList<>(handler.getTanks());
      for (int tank = 0; tank < handler.getTanks(); tank++) {
        views.add(new FluidTankView(handler, tank));
      }
      return views.iterator();
    }
  }

  /** One tank of a fluid handler */
  private record FluidTankView(IFluidHandler handler, int tank) implements StorageView<FluidVariant> {
    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
      return new FluidStorageAdapter(handler).extract(resource, maxAmount, transaction);
    }

    @Override
    public boolean isResourceBlank() {
      return handler.getFluidInTank(tank).isEmpty();
    }

    @Override
    public FluidVariant getResource() {
      FluidStack fluid = handler.getFluidInTank(tank);
      return fluid.isEmpty() ? FluidVariant.blank() : FluidVariant.of(fluid.getFluid(), fluid.getComponentsPatch());
    }

    @Override
    public long getAmount() {
      return handler.getFluidInTank(tank).getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public long getCapacity() {
      return handler.getTankCapacity(tank) * DROPLETS_PER_MB;
    }
  }
}
