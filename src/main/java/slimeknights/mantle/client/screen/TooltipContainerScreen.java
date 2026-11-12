package slimeknights.mantle.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Container screen with a tooltip hook. Minecraft 26.4 removed extractTooltip from AbstractContainerScreen (slot widgets draw their own tooltips),
 * screens that draw extra tooltips override {@link #extractTooltip(GuiGraphicsExtractor, int, int)}, it runs after the screen content.
 */
public abstract class TooltipContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
  protected TooltipContainerScreen(T menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
  }

  protected TooltipContainerScreen(T menu, Inventory inventory, Component title, int width, int height) {
    super(menu, inventory, title, width, height);
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    super.extractRenderState(graphics);
    this.extractTooltip(graphics, graphics.mouseX(), graphics.mouseY());
  }

  /** Draws additional tooltips, called after everything else */
  protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
