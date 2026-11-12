package slimeknights.neo.neoforge.items;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/** Simple slot based item storage, same behavior as NeoForge's ItemStackHandler (without NBT serialization). */
public class ItemStackHandler implements IItemHandlerModifiable {
  protected NonNullList<ItemStack> stacks;

  public ItemStackHandler() {
    this(1);
  }

  public ItemStackHandler(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  public ItemStackHandler(NonNullList<ItemStack> stacks) {
    this.stacks = stacks;
  }

  public void setSize(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  @Override
  public int getSlots() {
    return stacks.size();
  }

  @Override
  public void setStackInSlot(int slot, ItemStack stack) {
    validateSlot(slot);
    this.stacks.set(slot, stack);
    onContentsChanged(slot);
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    validateSlot(slot);
    return this.stacks.get(slot);
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    if (stack.isEmpty()) {
      return ItemStack.EMPTY;
    }
    if (!isItemValid(slot, stack)) {
      return stack;
    }
    validateSlot(slot);
    ItemStack existing = this.stacks.get(slot);
    int limit = getStackLimit(slot, stack);
    if (!existing.isEmpty()) {
      if (!ItemStack.isSameItemSameComponents(stack, existing)) {
        return stack;
      }
      limit -= existing.getCount();
    }
    if (limit <= 0) {
      return stack;
    }
    boolean reachedLimit = stack.getCount() > limit;
    if (!simulate) {
      if (existing.isEmpty()) {
        this.stacks.set(slot, reachedLimit ? stack.copyWithCount(limit) : stack);
      } else {
        existing.grow(reachedLimit ? limit : stack.getCount());
      }
      onContentsChanged(slot);
    }
    return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    if (amount == 0) {
      return ItemStack.EMPTY;
    }
    validateSlot(slot);
    ItemStack existing = this.stacks.get(slot);
    if (existing.isEmpty()) {
      return ItemStack.EMPTY;
    }
    int toExtract = Math.min(amount, existing.getMaxStackSize());
    if (existing.getCount() <= toExtract) {
      if (!simulate) {
        this.stacks.set(slot, ItemStack.EMPTY);
        onContentsChanged(slot);
        return existing;
      }
      return existing.copy();
    }
    if (!simulate) {
      this.stacks.set(slot, existing.copyWithCount(existing.getCount() - toExtract));
      onContentsChanged(slot);
    }
    return existing.copyWithCount(toExtract);
  }

  @Override
  public int getSlotLimit(int slot) {
    return 64;
  }

  protected int getStackLimit(int slot, ItemStack stack) {
    return Math.min(getSlotLimit(slot), stack.getMaxStackSize());
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    return true;
  }

  protected void validateSlot(int slot) {
    if (slot < 0 || slot >= stacks.size()) {
      throw new RuntimeException("Slot " + slot + " not in valid range - [0," + stacks.size() + ")");
    }
  }

  protected void onContentsChanged(int slot) {}
}
