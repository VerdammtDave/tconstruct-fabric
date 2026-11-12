package slimeknights.tconstruct.shared.item;

import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.client.book.BookScreenOpener;
import slimeknights.mantle.item.AbstractBookItem;
import slimeknights.tconstruct.library.client.book.TinkerBook;

public class TinkerBookItem extends AbstractBookItem {
  private final BookType bookType;
  public TinkerBookItem(Properties props, BookType bookType) {
    super(props);
    this.bookType = bookType;
  }

  @Override
  public BookScreenOpener getBook(ItemStack stack) {
    return TinkerBook.getBook(bookType);
  }

  @Override
  public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
    // only preload when a player really hovers the item in an inventory; JEI asks for the tooltip of every item while it starts,
    // which loaded all books on the render thread and delayed joining a world by about ten seconds
    net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
    if (minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> && !(minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
      TinkerBook.preloadAsync(bookType);
    }
    super.appendHoverText(stack, context, display, tooltip, flag);
  }

  /** Simple enum to allow selecting the book on the client */
  public enum BookType {
    MATERIALS_AND_YOU,
    PUNY_SMELTING,
    MIGHTY_SMELTING,
    TINKERS_GADGETRY,
    FANTASTIC_FOUNDRY,
    ENCYCLOPEDIA
  }
}
