package slimeknights.neo.neoforge.items.wrapper;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Exposes one side of a vanilla WorldlyContainer as an item handler. */
public class SidedInvWrapper extends InvWrapper {
  private final WorldlyContainer worldly;
  @Nullable
  private final Direction side;

  public SidedInvWrapper(WorldlyContainer inv, @Nullable Direction side) {
    super(inv);
    this.worldly = inv;
    this.side = side;
  }

  private int[] slots() {
    return side == null ? new int[0] : worldly.getSlotsForFace(side);
  }

  private int translate(int slot) {
    int[] slots = slots();
    return slot >= 0 && slot < slots.length ? slots[slot] : -1;
  }

  @Override
  public int getSlots() {
    return side == null ? worldly.getContainerSize() : slots().length;
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    int real = side == null ? slot : translate(slot);
    return real < 0 ? ItemStack.EMPTY : super.getStackInSlot(real);
  }

  @Override
  public void setStackInSlot(int slot, ItemStack stack) {
    int real = side == null ? slot : translate(slot);
    if (real >= 0) {
      super.setStackInSlot(real, stack);
    }
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    int real = side == null ? slot : translate(slot);
    return real >= 0 && super.isItemValid(real, stack);
  }

  @Override
  public int getSlotLimit(int slot) {
    return super.getSlotLimit(slot);
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    int real = side == null ? slot : translate(slot);
    if (real < 0 || (side != null && !worldly.canPlaceItemThroughFace(real, stack, side))) {
      return stack;
    }
    return super.insertItem(real, stack, simulate);
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    int real = side == null ? slot : translate(slot);
    if (real < 0) {
      return ItemStack.EMPTY;
    }
    if (side != null && !worldly.canTakeItemThroughFace(real, worldly.getItem(real), side)) {
      return ItemStack.EMPTY;
    }
    return super.extractItem(real, amount, simulate);
  }
}
