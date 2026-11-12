package slimeknights.neo.neoforge.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Static helpers for {@link IItemHandler}, subset of NeoForge's ItemHandlerHelper. */
public final class ItemHandlerHelper {
  private ItemHandlerHelper() {}

  public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
    return !a.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
  }

  public static ItemStack copyStackWithSize(ItemStack stack, int size) {
    return size <= 0 ? ItemStack.EMPTY : stack.copyWithCount(size);
  }

  /** Inserts into the first slots that accept the stack, returns the remainder */
  public static ItemStack insertItem(IItemHandler dest, ItemStack stack, boolean simulate) {
    if (dest == null || stack.isEmpty()) {
      return stack;
    }
    for (int i = 0; i < dest.getSlots(); i++) {
      stack = dest.insertItem(i, stack, simulate);
      if (stack.isEmpty()) {
        return ItemStack.EMPTY;
      }
    }
    return stack;
  }

  /** Inserts the stack, preferring stacking onto existing items first */
  public static ItemStack insertItemStacked(IItemHandler inventory, ItemStack stack, boolean simulate) {
    if (inventory == null || stack.isEmpty()) {
      return stack;
    }
    if (!stack.isStackable()) {
      return insertItem(inventory, stack, simulate);
    }
    int slots = inventory.getSlots();
    for (int i = 0; i < slots; i++) {
      if (canItemStacksStack(inventory.getStackInSlot(i), stack)) {
        stack = inventory.insertItem(i, stack, simulate);
        if (stack.isEmpty()) {
          return ItemStack.EMPTY;
        }
      }
    }
    return insertItem(inventory, stack, simulate);
  }

  /** Gives the stack to the player's inventory or drops the remainder */
  public static void giveItemToPlayer(Player player, ItemStack stack) {
    if (!stack.isEmpty() && !player.getInventory().add(stack)) {
      player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
    }
  }

  @Nullable
  public static ItemStack insertIntoPlayer(Player player, ItemStack stack) {
    return player.getInventory().add(stack) ? ItemStack.EMPTY : stack;
  }
}
