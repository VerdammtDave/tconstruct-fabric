package slimeknights.neo.neoforge.items;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menu slot backed by an {@link IItemHandler}, same behavior as NeoForge's SlotItemHandler. */
public class SlotItemHandler extends Slot {
  private static final Container EMPTY = new net.minecraft.world.SimpleContainer(0);

  private final IItemHandler handler;
  private final int index;

  public SlotItemHandler(IItemHandler handler, int index, int x, int y) {
    super(EMPTY, index, x, y, net.minecraft.world.inventory.Slot.Section.CONTAINER);
    this.handler = handler;
    this.index = index;
  }

  public IItemHandler getItemHandler() {
    return handler;
  }

  @Override
  public boolean mayPlace(ItemStack stack) {
    return !stack.isEmpty() && handler.isItemValid(index, stack);
  }

  @Override
  public ItemStack getItem() {
    return handler.getStackInSlot(index);
  }

  @Override
  public void set(ItemStack stack) {
    if (handler instanceof IItemHandlerModifiable modifiable) {
      modifiable.setStackInSlot(index, stack);
    }
    setChanged();
  }

  public int getSlotIndex() {
    return index;
  }

  public void initialize(ItemStack stack) {
    set(stack);
  }

  @Override
  public int getMaxStackSize() {
    return handler.getSlotLimit(index);
  }

  @Override
  public int getMaxStackSize(ItemStack stack) {
    ItemStack maxAdd = stack.copy();
    maxAdd.setCount(Math.min(stack.getMaxStackSize(), handler.getSlotLimit(index)));
    ItemStack remainder = handler.insertItem(index, maxAdd, true);
    return handler.getSlotLimit(index) - remainder.getCount();
  }

  @Override
  public boolean mayPickup(Player player) {
    return !handler.extractItem(index, 1, true).isEmpty();
  }

  @Override
  public ItemStack remove(int amount) {
    return handler.extractItem(index, amount, false);
  }

  @Override
  public boolean hasItem() {
    return !getItem().isEmpty();
  }
}
