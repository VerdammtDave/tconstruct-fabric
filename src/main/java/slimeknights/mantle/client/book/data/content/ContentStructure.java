package slimeknights.mantle.client.book.data.content;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.mantle.client.book.repository.BookRepository;
import slimeknights.mantle.client.screen.book.ArrowButton;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.screen.book.element.AnimationToggleElement;
import slimeknights.mantle.client.screen.book.element.BookElement;
import slimeknights.mantle.client.screen.book.element.StructureElement;
import slimeknights.mantle.client.screen.book.element.TextElement;
import slimeknights.mantle.util.html.HtmlElement;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class ContentStructure extends PageContent {

  public static final transient Identifier ID = Mantle.getResource("structure");

  @Getter
  public String title;
  public String data;

  public TextData[] description;

  public transient StructureTemplate template = StructureTemplate.EMPTY;
  public transient List<StructureTemplate.StructureBlockInfo> templateBlocks = new ArrayList<>();

  @Override
  public void load() {
    BookRepository repo = this.parent.source;

    if (this.data == null || this.data.isEmpty()) {
      return;
    }

    Identifier location = repo.getIdentifier(this.data);
    Resource resource = repo.getResource(location);

    if (resource == null) {
      return;
    }

    CompoundTag compoundnbt;
    try {
      compoundnbt = NbtIo.readCompressed(resource.open(), NbtAccounter.unlimitedHeap());
      this.template = StructureTemplate.load(Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.BLOCK), compoundnbt);
    } catch (IOException e) {
      e.printStackTrace();
      return;
    }

    this.templateBlocks = readBlocks(compoundnbt);

    for (int i = 0; i < this.templateBlocks.size(); i++) {
      StructureTemplate.StructureBlockInfo info = this.templateBlocks.get(i);
      if (info.state() == Blocks.AIR.defaultBlockState()) {
        this.templateBlocks.remove(i);
        i--;
      } else if (info.state().isAir())
        // Usually means it contains a block that has been renamed
        Mantle.logger.error("Found non-default air block in template " + this.data);
    }
  }

  /**
   * Reads the blocks of the structure file directly. The template loader drops a whole block when it has a property that no longer exists,
   * and the book structures were saved with old properties, so every block would turn into air.
   */
  private static List<StructureTemplate.StructureBlockInfo> readBlocks(CompoundTag nbt) {
    List<StructureTemplate.StructureBlockInfo> result = new ArrayList<>();
    var palette = nbt.getListOrEmpty("palette");
    List<net.minecraft.world.level.block.state.BlockState> states = new ArrayList<>();
    for (int i = 0; i < palette.size(); i++) {
      CompoundTag entry = palette.getCompoundOrEmpty(i);
      net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(entry.getStringOr("Name", "minecraft:air"));
      net.minecraft.world.level.block.state.BlockState state = id == null ? Blocks.AIR.defaultBlockState()
        : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id).map(holder -> holder.value().defaultBlockState()).orElse(Blocks.AIR.defaultBlockState());
      CompoundTag props = entry.getCompoundOrEmpty("Properties");
      for (net.minecraft.world.level.block.state.properties.Property<?> property : state.getProperties()) {
        String value = props.getStringOr(property.getName(), null);
        if (value != null) {
          state = withProperty(state, property, value);
        }
      }
      states.add(state);
    }
    var blocks = nbt.getListOrEmpty("blocks");
    for (int i = 0; i < blocks.size(); i++) {
      CompoundTag block = blocks.getCompoundOrEmpty(i);
      var pos = block.getListOrEmpty("pos");
      int index = block.getIntOr("state", 0);
      if (pos.size() < 3 || index < 0 || index >= states.size()) {
        continue;
      }
      result.add(new StructureTemplate.StructureBlockInfo(new BlockPos(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0)), states.get(index), null));
    }
    return result;
  }

  private static <T extends Comparable<T>> net.minecraft.world.level.block.state.BlockState withProperty(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.state.properties.Property<T> property, String value) {
    return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
  }

  @SuppressWarnings("unchecked")
  private static List<StructureTemplate.StructureBlockInfo> getTemplateBlocks(StructureTemplate template) {
    try {
      Field palettesField = StructureTemplate.class.getDeclaredField("palettes");
      palettesField.setAccessible(true);
      List<StructureTemplate.Palette> palettes = (List<StructureTemplate.Palette>) palettesField.get(template);
      if (!palettes.isEmpty()) {
        return new ArrayList<>(palettes.get(0).blocks());
      }
    } catch (ReflectiveOperationException e) {
      Mantle.logger.error("Failed to read structure template palette", e);
    }
    return new ArrayList<>();
  }
  @Override
  public void build(BookData book, ArrayList<BookElement> list, boolean rightSide) {
    int y = getTitleHeight();

    if (this.title == null || this.title.isEmpty()) {
      y = 0;
    } else {
      this.addTitle(list, this.title);
    }

    int offset = 0;
    int structureSizeX = BookScreen.PAGE_WIDTH;
    int structureSizeY = BookScreen.PAGE_HEIGHT - y - 10;


    if (this.description != null && this.description.length > 0) {
      offset = 15;
      structureSizeX -= 2 * offset;
      structureSizeY -= 2 * offset;
      list.add(new TextElement(0, BookScreen.PAGE_HEIGHT - 10 - 2 * offset, BookScreen.PAGE_WIDTH, 2 * offset, this.description));
    }

    if (this.template != null && this.template.getSize() != BlockPos.ZERO) {
      boolean showButtons = this.template.getSize().getY() > 1;

      StructureElement structureElement = new StructureElement(offset, y, structureSizeX, structureSizeY, this.template, this.templateBlocks);
      list.add(structureElement);

      if (showButtons) {
        int col = book.appearance.structureButtonColor;
        int colHover = book.appearance.structureButtonColorHovered;
        int colToggled = book.appearance.structureButtonColorToggled;

        list.add(new AnimationToggleElement(BookScreen.PAGE_WIDTH - ArrowButton.ArrowType.REFRESH.w, 0, ArrowButton.ArrowType.REFRESH, col, colHover, colToggled, structureElement));
      }
    }
  }

  @Override
  public HtmlElement toHTML(BookData book) {
    return makeTitleHTML();
  }
}
