package slimeknights.mantle.client.screen;

import com.google.common.collect.Lists;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix3x2fStack;
import slimeknights.mantle.inventory.MultiModuleContainerMenu;
import slimeknights.mantle.inventory.WrapperSlot;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class MultiModuleScreen<CONTAINER extends MultiModuleContainerMenu<?>> extends slimeknights.mantle.client.screen.TooltipContainerScreen<CONTAINER> {

  protected List<ModuleScreen<?,?>> modules = Lists.newArrayList();

  public int cornerX;
  public int cornerY;
  public int realWidth;
  public int realHeight;

  public MultiModuleScreen(CONTAINER container, Inventory playerInventory, Component title) {
    this(container, playerInventory, title, 176, 166);
  }

  public MultiModuleScreen(CONTAINER container, Inventory playerInventory, Component title, int imageWidth, int imageHeight) {
    super(container, playerInventory, title, imageWidth, imageHeight);

    this.realWidth = imageWidth;
    this.realHeight = imageHeight;
  }

  protected void addModule(ModuleScreen<?,?> module) {
    this.modules.add(module);
  }

  public List<Rect2i> getModuleAreas() {
    List<Rect2i> areas = new ArrayList<>(this.modules.size());
    for (ModuleScreen<?,?> module : this.modules) {
      areas.add(module.getArea());
    }
    return areas;
  }

  @Override
  protected void init() {
    this.realWidth = this.realWidth > 0 ? this.realWidth : this.imageWidth;
    this.realHeight = this.realHeight > 0 ? this.realHeight : this.imageHeight;

    super.init();

    this.leftPos = (this.width - this.realWidth) / 2;
    this.topPos = (this.height - this.realHeight) / 2;
    this.cornerX = this.leftPos;
    this.cornerY = this.topPos;
    // 26.4 builds the slot widgets inside super.init() from the position that used the plain image size, create them again for the real size
    this.updateSlotWidgets();

    for (ModuleScreen<?,?> module : this.modules) {
      module.resize(width, height);
      module.init();
      this.updateSubmodule(module);
    }
    this.syncSlotWidgetPositions();
  }

  @Override
  public void resize(int width, int height) {
    super.resize(width, height);

    for (ModuleScreen<?,?> module : this.modules) {
      module.resize(width, height);
      this.updateSubmodule(module);
    }
    this.syncSlotWidgetPositions();
  }

  @Override
  public void extractBackground(GuiGraphicsExtractor graphics) {
    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();
    float partialTicks = net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    super.extractBackground(graphics);
    for (ModuleScreen<?,?> module : this.modules) {
      module.handleDrawGuiContainerBackgroundLayer(graphics, partialTicks, mouseX, mouseY);
    }
  }

  @Override
  protected void extractLabels(GuiGraphicsExtractor graphics) {
    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();
    this.drawContainerName(graphics);
    this.drawPlayerInventoryName(graphics);

    Matrix3x2fStack poses = graphics.pose();
    for (ModuleScreen<?,?> module : this.modules) {
      poses.pushMatrix();
      poses.translate(module.guiLeft() - this.leftPos, module.guiTop() - this.topPos);
      module.handleDrawGuiContainerForegroundLayer(graphics, mouseX, mouseY);
      poses.popMatrix();
    }
  }

  @Override
  protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    super.extractTooltip(graphics, mouseX, mouseY);

    for (ModuleScreen<?,?> module : this.modules) {
      module.handleRenderHoveredTooltip(graphics, mouseX, mouseY);
    }
  }

  protected void drawBackground(GuiGraphicsExtractor graphics, Identifier background) {
    graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, background, this.cornerX, this.cornerY, 0, 0, this.realWidth, this.realHeight, 256, 256);
  }

  protected void drawContainerName(GuiGraphicsExtractor graphics) {
    // 26.1 skips text whose color has no alpha byte; official 0x404040 drew opaque
    graphics.text(this.font, this.getTitle(), 8, 6, 0xFF404040, false);
  }

  protected void drawPlayerInventoryName(GuiGraphicsExtractor graphics) {
    // 26.1 skips text whose color has no alpha byte; official 0x404040 drew opaque
    graphics.text(this.font, this.playerInventoryTitle, 8, this.realHeight - 96 + 2, 0xFF404040, false);
  }

  protected void updateSubmodule(ModuleScreen<?,?> module) {
    module.updatePosition(this.cornerX, this.cornerY, this.realWidth, this.realHeight);
  }

  /** Lets a screen hide single slots, for example slots that are not in use at the moment */
  protected boolean shouldDrawSlotWidget(Slot slot) {
    return true;
  }

  /** Slots are widgets in 26.4, a module that does not want to draw one of its slots hides the widget instead of skipping the draw call */
  private void updateModuleSlotVisibility() {
    for (net.minecraft.client.gui.components.inventory.SlotWidget widget : slotWidgets(this)) {
      {
        Slot slot = widget.slot();
        ModuleScreen<?,?> module = this.getModuleForSlot(slot.index);
        boolean draw = true;
        if (module != null) {
          Slot checked = slot instanceof WrapperSlot wrapper ? wrapper.parent : slot;
          draw = module.shouldDrawSlot(checked);
        }
        widget.setVisible(draw && this.shouldDrawSlotWidget(slot));
      }
    }
  }

  /** All slot widgets of a container screen. 26.4 keeps them inside slot groups, not as direct children of the screen */
  public static java.util.List<net.minecraft.client.gui.components.inventory.SlotWidget> slotWidgets(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
    java.util.List<net.minecraft.client.gui.components.inventory.SlotWidget> widgets = new java.util.ArrayList<>();
    for (net.minecraft.client.gui.components.events.GuiEventListener child : screen.children()) {
      if (child instanceof net.minecraft.client.gui.components.inventory.SlotWidget widget) {
        widgets.add(widget);
      } else if (child instanceof net.minecraft.client.gui.components.inventory.SlotGroup group) {
        widgets.addAll(group.children());
      }
    }
    return widgets;
  }

  /**
   * 26.4 slot widgets take their position from the slot once when they are created. Modules (side inventories) move their slots afterwards
   * and again while scrolling, so the widgets and the bounds of their slot groups (used for mouse hits) have to follow the slots.
   */
  protected void syncSlotWidgetPositions() {
    for (net.minecraft.client.gui.components.events.GuiEventListener child : this.children()) {
      if (child instanceof net.minecraft.client.gui.components.inventory.SlotWidget widget) {
        widget.setPosition(this.leftPos + widget.slot().x - 1, this.topPos + widget.slot().y - 1);
      } else if (child instanceof net.minecraft.client.gui.components.inventory.SlotGroup group) {
        for (net.minecraft.client.gui.components.inventory.SlotWidget widget : group.children()) {
          widget.setPosition(this.leftPos + widget.slot().x - 1, this.topPos + widget.slot().y - 1);
        }
        // sets the same x again and recomputes the group bounds
        group.updateX(this.leftPos);
      }
    }
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    this.syncSlotWidgetPositions();
    this.updateModuleSlotVisibility();
    super.extractRenderState(graphics);
  }

  public boolean isSlotHovering(Slot slotIn, double mouseX, double mouseY) {
    ModuleScreen<?,?> module = this.getModuleForSlot(slotIn.index);

    if (module != null) {
      Slot slot = slotIn;
      if (slotIn instanceof WrapperSlot wrapper) {
        slot = wrapper.parent;
      }

      if (!module.shouldDrawSlot(slot)) {
        return false;
      }
    }

    return this.isHovering(slotIn.x, slotIn.y, 16, 16, mouseX, mouseY);
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    ModuleScreen<?,?> module = this.getModuleForPoint(event.x(), event.y());

    if (module != null && module.handleMouseClicked(event.x(), event.y(), event.button())) {
      return false;
    }

    return super.mouseClicked(event, doubleClick);
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    ModuleScreen<?,?> module = this.getModuleForPoint(event.x(), event.y());

    if (module != null && module.handleMouseClickMove(event.x(), event.y(), event.button(), dx)) {
      return false;
    }

    return super.mouseDragged(event, dx, dy);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    ModuleScreen<?,?> module = this.getModuleForPoint(mouseX, mouseY);

    if (module != null && module.handleMouseScrolled(mouseX, mouseY, scrollY)) {
      return false;
    }

    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
  }

  /** The side modules (the slots next to the main screen) are part of the screen, clicking them is not clicking outside, which would throw the item out */
  @Override
  protected boolean hasClickedOutside(double mouseX, double mouseY) {
    return super.hasClickedOutside(mouseX, mouseY) && this.getModuleForPoint(mouseX, mouseY) == null;
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    ModuleScreen<?,?> module = this.getModuleForPoint(event.x(), event.y());

    if (module != null && module.handleMouseReleased(event.x(), event.y(), event.button())) {
      return false;
    }

    return super.mouseReleased(event);
  }

  @Nullable
  protected ModuleScreen<?,?> getModuleForPoint(double x, double y) {
    for (ModuleScreen<?,?> module : this.modules) {
      if (this.isPointInBounds(module.guiLeft(), module.guiTop(), module.guiRight(), module.guiBottom(), x, y)) {
        return module;
      }
    }

    return null;
  }

  protected boolean isPointInBounds(int left, int top, int right, int bottom, double x, double y) {
    return x >= left - 1 && x < right + 1 && y >= top - 1 && y < bottom + 1;
  }

  @Override
  protected boolean isHovering(int left, int top, int width, int height, double mouseX, double mouseY) {
    int x = this.leftPos;
    int y = this.topPos;
    mouseX -= x;
    mouseY -= y;
    return mouseX >= left - 1 && mouseX < left + width + 1 && mouseY >= top - 1 && mouseY < top + height + 1;
  }

  @Override
  public ScreenRectangle getRectangle() {
    return new ScreenRectangle(this.leftPos, this.topPos, this.realWidth, this.realHeight);
  }

  @Nullable
  protected ModuleScreen<?,?> getModuleForSlot(int slotNumber) {
    return this.getModuleForContainer(this.getMenu().getSlotContainer(slotNumber));
  }

  @Nullable
  protected ModuleScreen<?,?> getModuleForContainer(AbstractContainerMenu container) {
    for (ModuleScreen<?,?> module : this.modules) {
      if (module.getMenu() == container) {
        return module;
      }
    }

    return null;
  }

  @Override
  public CONTAINER getMenu() {
    return this.menu;
  }
}