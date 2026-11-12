package slimeknights.neo.neoforge.items;

import net.minecraft.world.item.ItemStack;

/** Slot based item storage, same contract as NeoForge's IItemHandler. */
public interface IItemHandler {
  int getSlots();

  ItemStack getStackInSlot(int slot);

  /** Inserts into the slot, returns the remainder that did not fit */
  ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

  /** Extracts from the slot, returns what was (or would be) taken */
  ItemStack extractItem(int slot, int amount, boolean simulate);

  int getSlotLimit(int slot);

  boolean isItemValid(int slot, ItemStack stack);
}
