package slimeknights.tconstruct.shared;

import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import slimeknights.mantle.registration.object.FenceBuildingBlockObject;
import slimeknights.mantle.registration.object.ItemObject;
import slimeknights.mantle.registration.object.MetalItemObject;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.shared.block.KnightMetalBlock;
import slimeknights.tconstruct.shared.block.OrientableBlock;
import slimeknights.tconstruct.shared.block.SlimesteelBlock;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import java.util.function.Consumer;


/**
 * Contains bommon blocks and items used in crafting materials
 */
@SuppressWarnings("unused")
public final class TinkerMaterials extends TinkerModule {
  // ores
  public static final MetalItemObject cobalt = BLOCKS.registerMetal("cobalt", metalBuilder(MapColor.COLOR_BLUE), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject steel = BLOCKS.registerMetal("steel", metalBuilder(MapColor.STONE), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  // tier 3
  public static final MetalItemObject slimesteel     = BLOCKS.registerMetal("slimesteel", () -> new SlimesteelBlock(metalBuilder(MapColor.WARPED_WART_BLOCK).noOcclusion()), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject amethystBronze = BLOCKS.registerMetal("amethyst_bronze", metalBuilder(MapColor.COLOR_PURPLE), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject roseGold       = BLOCKS.registerMetal("rose_gold", metalBuilder(MapColor.TERRACOTTA_WHITE), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject pigIron        = BLOCKS.registerMetal("pig_iron", () -> new OrientableBlock(metalBuilder(MapColor.COLOR_PINK)), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  // tier 4
  public static final MetalItemObject cinderslime = BLOCKS.registerMetal("cinderslime", () -> new SlimesteelBlock(metalBuilder(MapColor.COLOR_ORANGE).sound(BlockSoundSets.NETHERITE_BLOCK).noOcclusion()), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject queensSlime = BLOCKS.registerMetal("queens_slime", metalBuilder(MapColor.COLOR_GREEN).sound(BlockSoundSets.NETHERITE_BLOCK), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject manyullyn   = BLOCKS.registerMetal("manyullyn", metalBuilder(MapColor.COLOR_PURPLE).sound(BlockSoundSets.NETHERITE_BLOCK), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject hepatizon   = BLOCKS.registerMetal("hepatizon", metalBuilder(MapColor.TERRACOTTA_BLUE).sound(BlockSoundSets.NETHERITE_BLOCK), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject knightmetal = BLOCKS.registerMetal("knightmetal", () -> new KnightMetalBlock(metalBuilder(MapColor.GRASS).sound(BlockSoundSets.NETHERITE_BLOCK).noOcclusion()), TOOLTIP_BLOCK_ITEM, ITEM_PROPS);
  public static final MetalItemObject knightslime = BLOCKS.registerMetal("knightslime", () -> new SlimesteelBlock(metalBuilder(MapColor.COLOR_BLACK).noOcclusion()), BLOCK_ITEM, ITEM_PROPS);
  // future
  public static final MetalItemObject soulsteel   = BLOCKS.registerMetal("soulsteel", metalBuilder(MapColor.COLOR_BROWN).noOcclusion(), BLOCK_ITEM, ITEM_PROPS);

  // nuggets
  public static final ItemObject<Item> netheriteNugget = ITEMS.register("netherite_nugget", ITEM_PROPS);
  public static final ItemObject<Item> debrisNugget = ITEMS.register("debris_nugget", TOOLTIP_ITEM);

  // non-metal
  public static final ItemObject<Item> necroticBone = ITEMS.register("necrotic_bone", TOOLTIP_ITEM);
  public static final ItemObject<Item> venombone = ITEMS.register("venombone", TOOLTIP_ITEM);
  public static final ItemObject<Item> blazingBone = ITEMS.register("blazing_bone", TOOLTIP_ITEM);
  public static final ItemObject<Item> necroniumBone = ITEMS.register("necronium_bone", TOOLTIP_ITEM);
  public static final FenceBuildingBlockObject nahuatl = BLOCKS.registerFenceBuilding("nahuatl", builder(MapColor.COLOR_PURPLE, BlockSoundSets.WOOD).instrument(NoteBlockInstrument.BASS).requiresCorrectToolForDrops().strength(25f, 300f), BLOCK_ITEM);
  public static final FenceBuildingBlockObject blazewood = BLOCKS.registerFenceBuilding("blazewood", woodBuilder(MapColor.TERRACOTTA_RED).requiresCorrectToolForDrops().strength(25f, 300f).lightLevel(s -> 7), BLOCK_ITEM);

  /** Registers the material predicate types for the data files, called once during mod init */
  public static void registerPredicates() {
    var loader = slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate.LOADER;
    loader.register(slimeknights.tconstruct.TConstruct.getResource("variant"), slimeknights.tconstruct.library.json.predicate.material.MaterialVariantPredicate.LOADER);
    loader.register(slimeknights.tconstruct.TConstruct.getResource("id"), slimeknights.tconstruct.library.json.predicate.material.MaterialIdPredicate.LOADER);
    loader.register(slimeknights.tconstruct.TConstruct.getResource("has_part"), slimeknights.tconstruct.library.json.predicate.material.MaterialHasPartPredicate.LOADER);
    loader.register(slimeknights.tconstruct.TConstruct.getResource("stat_type"), slimeknights.tconstruct.library.json.predicate.material.MaterialStatTypePredicate.LOADER);
    loader.register(slimeknights.tconstruct.TConstruct.getResource("castable"), slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate.CASTABLE.getLoader());
    loader.register(slimeknights.tconstruct.TConstruct.getResource("composite"), slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate.COMPOSITE.getLoader());
    loader.register(slimeknights.tconstruct.TConstruct.getResource("craftable"), slimeknights.tconstruct.library.json.predicate.material.MaterialDefinitionPredicate.CRAFTABLE.getLoader());
    loader.register(slimeknights.tconstruct.TConstruct.getResource("not_hidden"), slimeknights.tconstruct.library.json.predicate.material.MaterialDefinitionPredicate.NOT_HIDDEN.getLoader());
    loader.register(slimeknights.tconstruct.TConstruct.getResource("registered"), slimeknights.tconstruct.library.json.predicate.material.MaterialDefinitionPredicate.REGISTERED.getLoader());
    loader.register(slimeknights.tconstruct.TConstruct.getResource("tier"), slimeknights.tconstruct.library.json.predicate.material.MaterialTierPredicate.LOADER);
  }

  /** Adds all relevant items to the creative tab, called by general tab */
  public static void addTabItems(ItemDisplayParameters itemDisplayParameters, Output output) {
    // non-metals
    // necrotic bone is in world
    output.accept(venombone);
    output.accept(blazingBone);
    acceptIfMaterial(output, necroniumBone, MaterialIds.necronium);
    accept(output, nahuatl);
    accept(output, blazewood);

    // natural ores
    accept(output, cobalt);
    accept(output, steel);
    output.accept(debrisNugget);
    // mod alloys
    accept(output, slimesteel);
    accept(output, amethystBronze);
    accept(output, roseGold);
    accept(output, pigIron);
    accept(output, cinderslime);
    accept(output, queensSlime);
    accept(output, manyullyn);
    accept(output, hepatizon);
    output.accept(netheriteNugget);
    accept(output, knightmetal);
    accept(output, knightslime);
    // fake storage items make more sense here than tool parts
    Consumer<ItemStack> consumer = output::accept;
    TinkerToolParts.fakeIngot.get().addVariants(consumer, "");
    TinkerToolParts.fakeStorageBlockItem.get().addVariants(consumer, "");
    // future: soulsteel
  }

  /** Adds a metal to the tab */
  private static void accept(Output output, MetalItemObject metal) {
    output.accept(metal.getIngot());
    output.accept(metal.getNugget());
    output.accept(metal.get());
  }
}
