package slimeknights.tconstruct.world;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import slimeknights.mantle.registration.object.EntityObject;
import slimeknights.tconstruct.world.entity.EnderSlimeEntity;
import slimeknights.tconstruct.world.entity.SkySlimeEntity;
import slimeknights.tconstruct.world.entity.SlimePlacementPredicate;
import slimeknights.tconstruct.world.entity.TerracubeEntity;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.dispenser.EquipmentDispenseItemBehavior;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import slimeknights.neo.bus.api.SubscribeEvent;
import slimeknights.neo.fml.event.lifecycle.FMLCommonSetupEvent;
import slimeknights.neo.neoforge.registries.NeoForgeRegistries;
import slimeknights.neo.neoforge.registries.DeferredHolder;
import slimeknights.mantle.registration.object.EntityObject;
import slimeknights.mantle.registration.object.EnumObject;
import slimeknights.mantle.registration.object.ItemObject;
import slimeknights.mantle.registration.object.WoodBlockObject;
import slimeknights.mantle.registration.object.WoodBlockObject.WoodVariant;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.Sounds;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.registration.GeodeItemObject;
import slimeknights.tconstruct.common.registration.GeodeItemObject.BudSize;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.json.loot.equipment.MobEquipmentManager;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.utils.Util;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.shared.TinkerMaterials;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.block.CongealedSlimeBlock;
import slimeknights.tconstruct.world.block.CrystalClusterBlock;
import slimeknights.tconstruct.world.block.DirtType;
import slimeknights.tconstruct.world.block.FoliageType;
import slimeknights.tconstruct.world.block.PiglinHeadBlock;
import slimeknights.tconstruct.world.block.PiglinWallHeadBlock;
import slimeknights.tconstruct.world.block.SlimeDirtBlock;
import slimeknights.tconstruct.world.block.SlimeGrassBlock;
import slimeknights.tconstruct.world.block.SlimeLeavesBlock;
import slimeknights.tconstruct.world.block.SlimeNyliumBlock;
import slimeknights.tconstruct.world.block.SlimePropaguleLeavesBlock;
import slimeknights.tconstruct.world.block.SlimeRootsBlock;
import slimeknights.tconstruct.world.block.SlimeSaplingBlock;
import slimeknights.tconstruct.world.block.SlimeFungusBlock;
import slimeknights.tconstruct.world.block.SlimePropaguleBlock;
import slimeknights.tconstruct.world.worldgen.trees.SlimeTree;
import slimeknights.tconstruct.world.block.SlimeTallGrassBlock;
import slimeknights.tconstruct.world.block.SlimeVineBlock;
import slimeknights.tconstruct.world.block.StickySlimeBlock;
import slimeknights.tconstruct.world.item.EndermanHeadItem;
import slimeknights.tconstruct.world.item.SlimeGrassSeedItem;

import java.util.EnumMap;
import java.util.Map;
import java.lang.reflect.Field;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Contains blocks and items relevant to structures and world gen
 */
@SuppressWarnings("unused")
public final class TinkerWorld extends TinkerModule {
  public TinkerWorld() {
    MobEquipmentManager.init();
  }

  /** Creative tab for anything that is naturally found in the world */
  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> tabWorld = CREATIVE_TABS.register(
    "world", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0).title(TConstruct.makeTranslation("itemGroup", "world"))
                                  .icon(() -> new ItemStack(TinkerWorld.cobaltOre))
                                  .displayItems(TinkerWorld::addTabItems)
                                  .build());

  /*
   * Block base properties
   */

  /*
   * Metals
   */
  // ores
  public static final ItemObject<Block> cobaltOre = BLOCKS.register("cobalt_ore", () -> new Block(builder(MapColor.NETHER, BlockSoundSets.NETHER_ORE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(10.0F)), BLOCK_ITEM);
  public static final ItemObject<Block> rawCobaltBlock = BLOCKS.register("raw_cobalt_block", () -> new Block(builder(MapColor.COLOR_BLUE, BlockSoundSets.NETHER_ORE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(6.0f, 7.0f)), BLOCK_ITEM);
  public static final ItemObject<Item> rawCobalt = ITEMS.register("raw_cobalt", ITEM_PROPS);

  // shards
  public static final ItemObject<Item> steelShard = ITEMS.register("steel_shard", TOOLTIP_ITEM);
  public static final ItemObject<Item> cobaltShard = ITEMS.register("cobalt_shard", TOOLTIP_ITEM);
  public static final ItemObject<Item> knightmetalShard = ITEMS.register("knightmetal_shard", TOOLTIP_ITEM);
  public static final ItemObject<Block> steelCluster = BLOCKS.register("steel_cluster", () -> new CrystalClusterBlock(Sounds.SKY_CRYSTAL_CHIME.getSound(), 7, 3, clusterProps().mapColor(MapColor.STONE).lightLevel(state -> 5).sound(BlockSoundSets.METAL)), TOOLTIP_BLOCK_ITEM);
  public static final ItemObject<Block> cobaltCluster = BLOCKS.register("cobalt_cluster", () -> new CrystalClusterBlock(Sounds.ICHOR_CRYSTAL_CHIME.getSound(), 7, 3, clusterProps().mapColor(MapColor.COLOR_BLUE).lightLevel(state -> 8).sound(BlockSoundSets.NETHERITE_BLOCK)), TOOLTIP_BLOCK_ITEM);
  public static final ItemObject<Block> knightmetalCluster = BLOCKS.register("knightmetal_cluster", () -> new CrystalClusterBlock(Sounds.ENDER_CRYSTAL_CHIME.getSound(), 7, 3, clusterProps().mapColor(MapColor.GRASS).lightLevel(state -> 12).sound(BlockSoundSets.NETHERITE_BLOCK)), TOOLTIP_BLOCK_ITEM);

  // slime
  public static final EnumObject<SlimeType, SlimeBlock> slime = Util.make(() -> {
    Function<SlimeType,BlockBehaviour.Properties> slimeProps = type -> builder(type.getMapColor(), BlockSoundSets.SLIME_BLOCK).friction(0.8F).sound(BlockSoundSets.SLIME_BLOCK).bounceRestitution(1.0F).noOcclusion();
    return new EnumObject.Builder<SlimeType, SlimeBlock>(SlimeType.class)
      .put(SlimeType.EARTH, () -> (SlimeBlock)Blocks.SLIME_BLOCK)
      // sky slime: sticks to anything, but will not pull back
      .put(SlimeType.SKY,   BLOCKS.register("sky_slime", () -> new StickySlimeBlock(slimeProps.apply(SlimeType.SKY), (state, other) -> true), TOOLTIP_BLOCK_ITEM))
      // ichor: does not stick to self, but sticks to anything else
      .put(SlimeType.ICHOR, BLOCKS.register("ichor_slime", () -> new StickySlimeBlock(slimeProps.apply(SlimeType.ICHOR).lightLevel(s -> SlimeType.ICHOR.getLightLevel()),
                                                                                      (state, other) -> other.getBlock() != state.getBlock()), TOOLTIP_BLOCK_ITEM))
      // ender: only sticks to self
      .put(SlimeType.ENDER, BLOCKS.register("ender_slime", () -> new StickySlimeBlock(slimeProps.apply(SlimeType.ENDER), (state, other) -> other.getBlock() == state.getBlock()), TOOLTIP_BLOCK_ITEM))
      // blood slime: not sticky, and honey won't stick to it, good for bounce pads
      .build();
  });
  public static final EnumObject<SlimeType, CongealedSlimeBlock> congealedSlime = BLOCKS.registerEnum(SlimeType.values(), "congealed_slime", type -> new CongealedSlimeBlock(builder(type.getMapColor(), BlockSoundSets.SLIME_BLOCK).strength(0.5F).friction(0.5F).lightLevel(s -> type.getLightLevel())), TOOLTIP_BLOCK_ITEM);

  // island blocks
  public static final EnumObject<DirtType, Block> slimeDirt = BLOCKS.registerEnum(DirtType.TINKER, "slime_dirt", (type) -> new SlimeDirtBlock(builder(type.getMapColor(), BlockSoundSets.SLIME_BLOCK).strength(1.9f)), TOOLTIP_BLOCK_ITEM);
  public static final EnumObject<DirtType, Block> allDirt = new EnumObject.Builder<DirtType, Block>(DirtType.class).put(DirtType.VANILLA, () -> Blocks.DIRT).putAll(slimeDirt).build();

  /** Grass variants, the name represents the dirt type */
  public static final EnumObject<FoliageType, Block> vanillaSlimeGrass, earthSlimeGrass, skySlimeGrass, enderSlimeGrass, ichorSlimeGrass;
  /** Map of dirt type to slime grass type. Each slime grass is a map from foliage to grass type */
  public static final Map<DirtType, EnumObject<FoliageType, Block>> slimeGrass = new EnumMap<>(DirtType.class);

	static {
    Function<FoliageType,BlockBehaviour.Properties> slimeGrassProps = type -> builder(type.getMapColor(), BlockSoundSets.SLIME_BLOCK).strength(2.0f).requiresCorrectToolForDrops().randomTicks();
    Function<FoliageType, Block> slimeGrassRegister = type -> type.isNether() ? new SlimeNyliumBlock(slimeGrassProps.apply(type), type) : new SlimeGrassBlock(slimeGrassProps.apply(type), type);
    // blood is not an exact match for vanilla, but close enough
    FoliageType[] values = FoliageType.values();
    vanillaSlimeGrass = BLOCKS.registerEnum(values, "vanilla_slime_grass", slimeGrassRegister, TOOLTIP_BLOCK_ITEM);
    earthSlimeGrass   = BLOCKS.registerEnum(values, "earth_slime_grass",   slimeGrassRegister, TOOLTIP_BLOCK_ITEM);
    skySlimeGrass     = BLOCKS.registerEnum(values, "sky_slime_grass",     slimeGrassRegister, TOOLTIP_BLOCK_ITEM);
    enderSlimeGrass   = BLOCKS.registerEnum(values, "ender_slime_grass",   slimeGrassRegister, TOOLTIP_BLOCK_ITEM);
    ichorSlimeGrass   = BLOCKS.registerEnum(values, "ichor_slime_grass",   slimeGrassRegister, TOOLTIP_BLOCK_ITEM);
    slimeGrass.put(DirtType.VANILLA, vanillaSlimeGrass);
    slimeGrass.put(DirtType.EARTH, earthSlimeGrass);
    slimeGrass.put(DirtType.SKY,   skySlimeGrass);
    slimeGrass.put(DirtType.ENDER, enderSlimeGrass);
    slimeGrass.put(DirtType.ICHOR, ichorSlimeGrass);
  }
  public static final EnumObject<FoliageType, SlimeGrassSeedItem> slimeGrassSeeds = ITEMS.registerEnum(FoliageType.values(), "slime_grass_seeds", type -> new SlimeGrassSeedItem(ITEM_PROPS, type));

  /** Creates a wood variant properties function */
  private static Function<WoodVariant,BlockBehaviour.Properties> createSlimewood(MapColor planks, MapColor bark) {
    return type -> switch (type) {
      case WOOD -> BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.BASS).mapColor(bark).sound(BlockSoundSets.WOOD).requiresCorrectToolForDrops();
      case LOG -> BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.BASS).mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? planks : bark).sound(BlockSoundSets.WOOD).requiresCorrectToolForDrops();
      default -> BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.BASS).mapColor(planks).sound(BlockSoundSets.SLIME_BLOCK);
    };
  }

  // wood
  public static final WoodBlockObject greenheart  = BLOCKS.registerWood("greenheart",  createSlimewood(MapColor.COLOR_LIGHT_GREEN, MapColor.COLOR_GREEN),     false);
  public static final WoodBlockObject skyroot     = BLOCKS.registerWood("skyroot",     createSlimewood(MapColor.COLOR_CYAN,        MapColor.TERRACOTTA_CYAN), false);
  public static final WoodBlockObject bloodshroom = BLOCKS.registerWood("bloodshroom", createSlimewood(MapColor.COLOR_RED,         MapColor.COLOR_ORANGE),    false);
  public static final WoodBlockObject enderbark   = BLOCKS.registerWood("enderbark",   createSlimewood(MapColor.COLOR_BLACK,       MapColor.COLOR_BLACK),     false);
  public static final ItemObject<Block> enderbarkRoots = BLOCKS.register("enderbark_roots", () -> new SlimeRootsBlock(blockProps(BlockBehaviour.Properties.of()).mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASS).strength(0.7F).randomTicks().sound(BlockSoundSets.MANGROVE_ROOTS).noOcclusion().isSuffocating((state, getter, pos) -> false).isViewBlocking((state, getter, pos, box) -> false).noOcclusion()), BLOCK_ITEM);
  public static final EnumObject<SlimeType,Block> slimyEnderbarkRoots = BLOCKS.registerEnum(SlimeType.values(), "enderbark_roots", type -> new SlimeDirtBlock(blockProps(BlockBehaviour.Properties.of()).mapColor(type.getMapColor()).strength(0.7F).sound(BlockSoundSets.MUDDY_MANGROVE_ROOTS).lightLevel(s -> type.getLightLevel())), BLOCK_ITEM);

  // plants
  public static final EnumObject<FoliageType, SlimeTallGrassBlock> slimeFern, slimeTallGrass;
  static {
    Function<FoliageType,BlockBehaviour.Properties> props = type -> {
      BlockBehaviour.Properties properties = blockProps(BlockBehaviour.Properties.of()).mapColor(type.getMapColor());
      if (type.isNether()) {
        properties.sound(BlockSoundSets.ROOTS).offsetType(OffsetType.XZ);
      } else {
        properties.sound(BlockSoundSets.GRASS).offsetType(OffsetType.XYZ);
      }
      return properties.replaceable().instabreak().noCollision().pushReaction(PushReaction.POPPED);
    };
    slimeFern = BLOCKS.registerEnum(FoliageType.values(), "slime_fern", type -> new SlimeTallGrassBlock(props.apply(type), type), BLOCK_ITEM);
    slimeTallGrass = BLOCKS.registerEnum(FoliageType.values(), "slime_tall_grass", type -> new SlimeTallGrassBlock(props.apply(type), type), BLOCK_ITEM);
  }
  public static final EnumObject<FoliageType,FlowerPotBlock> pottedSlimeFern = BLOCKS.registerPottedEnum("slime_fern", slimeFern);

  // trees (saplings come with the worldgen stage)
  public static final EnumObject<FoliageType, Block> slimeSapling = Util.make(() -> {
    Function<FoliageType,BlockBehaviour.Properties> props = type -> builder(type.getMapColor(), type.isNether() ? BlockSoundSets.FUNGUS : BlockSoundSets.GRASS).instabreak().noCollision().pushReaction(PushReaction.POPPED);
    return new EnumObject.Builder<FoliageType,Block>(FoliageType.class)
      .putAll(BLOCKS.registerEnum(FoliageType.OVERWORLD, "slime_sapling", (type) -> new SlimeSaplingBlock(new SlimeTree(type).getTreeGrower(), type, props.apply(type).randomTicks()), TOOLTIP_BLOCK_ITEM))
      .put(FoliageType.BLOOD, BLOCKS.register("blood_slime_sapling", () -> new SlimeFungusBlock(props.apply(FoliageType.BLOOD), TinkerStructures.bloodSlimeFungus), TOOLTIP_BLOCK_ITEM))
      .put(FoliageType.ICHOR, BLOCKS.register("ichor_slime_sapling", () -> new SlimeFungusBlock(props.apply(FoliageType.ICHOR), TinkerStructures.ichorSlimeFungus), BLOCK_ITEM))
      .put(FoliageType.ENDER, BLOCKS.register("ender_slime_sapling", () -> new SlimePropaguleBlock(new SlimeTree(FoliageType.ENDER).getTreeGrower(), FoliageType.ENDER, props.apply(FoliageType.ENDER).randomTicks()), TOOLTIP_BLOCK_ITEM))
      .build();
  });
  public static final EnumObject<FoliageType,FlowerPotBlock> pottedSlimeSapling = BLOCKS.registerPottedEnum(FoliageType.values(), "slime_sapling", slimeSapling);
  public static final EnumObject<FoliageType, Block> slimeLeaves = new EnumObject.Builder<FoliageType, Block>(FoliageType.class)
    .putAll(BLOCKS.registerEnum(FoliageType.OVERWORLD, "slime_leaves", type -> new SlimeLeavesBlock(builder(type.getMapColor(), BlockSoundSets.GRASS).strength(1.0f).randomTicks().noOcclusion().isValidSpawn((state, getter, pos, entityType) -> false).isSuffocating((state, getter, pos) -> false).isViewBlocking((state, getter, pos, box) -> false).pushReaction(PushReaction.POPPED).isRedstoneConductor((state, getter, pos) -> false), type), BLOCK_ITEM))
    .putAll(BLOCKS.registerEnum(FoliageType.NETHER, "slime_leaves", type -> new Block(builder(type.getMapColor(), BlockSoundSets.WART_BLOCK).strength(1.5F).isValidSpawn((s, w, p, e) -> false)), BLOCK_ITEM))
    .put(FoliageType.ENDER, BLOCKS.register("ender_slime_leaves", () -> new SlimePropaguleLeavesBlock(builder(FoliageType.ENDER.getMapColor(), BlockSoundSets.GRASS).strength(1.0f).randomTicks().noOcclusion().isValidSpawn((state, getter, pos, entityType) -> false).isSuffocating((state, getter, pos) -> false).isViewBlocking((state, getter, pos, box) -> false).pushReaction(PushReaction.POPPED).isRedstoneConductor((state, getter, pos) -> false), FoliageType.ENDER), BLOCK_ITEM))
    .build();

  // slime vines
  public static final ItemObject<SlimeVineBlock> skySlimeVine, enderSlimeVine;
  static {
    Function<SlimeType,BlockBehaviour.Properties> props = type -> builder(type.getMapColor(), BlockSoundSets.GRASS).replaceable().strength(0.75F).noCollision().randomTicks().pushReaction(PushReaction.POPPED);
    skySlimeVine = BLOCKS.register("sky_slime_vine", () -> new SlimeVineBlock(props.apply(SlimeType.SKY), SlimeType.SKY), BLOCK_ITEM);
    enderSlimeVine = BLOCKS.register("ender_slime_vine", () -> new SlimeVineBlock(props.apply(SlimeType.ENDER), SlimeType.ENDER), BLOCK_ITEM);
  }

  // geodes
  // earth
  public static final GeodeItemObject earthGeode = BLOCKS.registerGeode("earth_slime_crystal", MapColor.COLOR_LIGHT_GREEN, Sounds.EARTH_CRYSTAL, Sounds.EARTH_CRYSTAL_CHIME.getSound(), Sounds.EARTH_CRYSTAL_CLUSTER, 3, ITEM_PROPS);
  // sky
  public static final GeodeItemObject skyGeode   = BLOCKS.registerGeode("sky_slime_crystal", MapColor.COLOR_BLUE, Sounds.SKY_CRYSTAL, Sounds.SKY_CRYSTAL_CHIME.getSound(), Sounds.SKY_CRYSTAL_CLUSTER, 0, ITEM_PROPS);
  // ichor
  public static final GeodeItemObject ichorGeode = BLOCKS.registerGeode("ichor_slime_crystal", MapColor.COLOR_ORANGE, Sounds.ICHOR_CRYSTAL, Sounds.ICHOR_CRYSTAL_CHIME.getSound(), Sounds.ICHOR_CRYSTAL_CLUSTER, 10, ITEM_PROPS);
  // ender
  public static final GeodeItemObject enderGeode = BLOCKS.registerGeode("ender_slime_crystal", MapColor.COLOR_PURPLE, Sounds.ENDER_CRYSTAL, Sounds.ENDER_CRYSTAL_CHIME.getSound(), Sounds.ENDER_CRYSTAL_CLUSTER, 7, ITEM_PROPS);


  // heads
  public static final EnumObject<TinkerHeadType,SkullBlock> heads = BLOCKS.registerEnumNoItem(TinkerHeadType.values(), "head", TinkerWorld::makeHead);
  public static final EnumObject<TinkerHeadType,WallSkullBlock> wallHeads = BLOCKS.registerEnumNoItem(TinkerHeadType.values(), "wall_head", TinkerWorld::makeWallHead);
  public static final EnumObject<TinkerHeadType,StandingAndWallBlockItem> headItems = ITEMS.registerEnum(TinkerHeadType.values(), "head", TinkerWorld::makeHeadItem);

  /*
   * Entities
   */
  // our own copy of the slime to make spawning a bit easier
  public static final EntityObject<SkySlimeEntity> skySlimeEntity = ENTITIES.registerWithEgg("sky_slime", () ->
    EntityType.Builder.of(SkySlimeEntity::new, MobCategory.MONSTER)
                      .clientTrackingRange(20)
                      .sized(0.52F, 0.52F).spawnDimensionsScale(4.0F),
                      0x47eff5, 0xacfff4);
  public static final EntityObject<EnderSlimeEntity> enderSlimeEntity = ENTITIES.registerWithEgg("ender_slime", () ->
    EntityType.Builder.of(EnderSlimeEntity::new, MobCategory.MONSTER)
                      .clientTrackingRange(32)
                      .sized(0.52F, 0.52F).spawnDimensionsScale(4.0F),
                      0x6300B0, 0xD37CFF);
  public static final EntityObject<TerracubeEntity> terracubeEntity = ENTITIES.registerWithEgg("terracube", () ->
    EntityType.Builder.of(TerracubeEntity::new, MobCategory.MONSTER)
                      .clientTrackingRange(8)
                      .sized(0.52F, 0.52F).spawnDimensionsScale(4.0F),
                      0xAFB9D6, 0xA1A7B1);

  /*
   * Particles
   */
  public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> skySlimeParticle = PARTICLE_TYPES.register("sky_slime", () -> new SimpleParticleType(false));
  public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> enderSlimeParticle = PARTICLE_TYPES.register("ender_slime", () -> new SimpleParticleType(false));
  public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> terracubeParticle = PARTICLE_TYPES.register("terracube", () -> new SimpleParticleType(false));

  /*
   * Features
   */
  // small veins, standard distribution
  // large veins, around y=16, up to 48


  /*
   * Events
   */


  /** Sets all fire info for the given wood */
  private static void setWoodFireInfo(WoodBlockObject wood) {
    // planks
    setFlammable(wood.get(), 5, 20);
    setFlammable(wood.getSlab(), 5, 20);
    setFlammable(wood.getStairs(), 5, 20);
    setFlammable(wood.getFence(), 5, 20);
    setFlammable(wood.getFenceGate(), 5, 20);
    // logs
    setFlammable(wood.getLog(), 5, 5);
    setFlammable(wood.getStrippedLog(), 5, 5);
    setFlammable(wood.getWood(), 5, 5);
    setFlammable(wood.getStrippedWood(), 5, 5);
  }



  /** Default attributes and spawn rules of our mobs, called once after registration */
  public static void setupEntities() {
    java.util.List<Block> skulls = new java.util.ArrayList<>();
    heads.forEach(h -> skulls.add(h));
    wallHeads.forEach(h -> skulls.add(h));
    slimeknights.tconstruct.common.BlockEntityTypeHelper.addBlocks(net.minecraft.world.level.block.entity.BlockEntityTypes.SKULL, skulls);
    net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(skySlimeEntity.get(), Monster.createMonsterAttributes());
    net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(enderSlimeEntity.get(), Monster.createMonsterAttributes());
    net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(terracubeEntity.get(), Monster.createMonsterAttributes());
    SpawnPlacements.register(skySlimeEntity.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new SlimePlacementPredicate<>(TinkerTags.Blocks.SKY_SLIME_SPAWN));
    SpawnPlacements.register(enderSlimeEntity.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new SlimePlacementPredicate<>(TinkerTags.Blocks.ENDER_SLIME_SPAWN));
    SpawnPlacements.register(terracubeEntity.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TerracubeEntity::canSpawnHere);
  }

  /** Makes the plants compostable through the compostable data component, registered once after the items exist */
  public static void setupCompost() {
    java.util.function.BiConsumer<net.minecraft.world.item.Item, String> add = (item, level) -> {};
    net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.MODIFY.register(context -> {
      java.util.function.BiConsumer<net.minecraft.world.item.Item,String> compost = (item, chance) -> context.modify(item, builder ->
        builder.set(net.minecraft.core.component.DataComponents.COMPOSTABLE, new net.minecraft.world.item.component.Compostable(
          net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONTEXT_INT_PROVIDER, net.minecraft.resources.Identifier.withDefaultNamespace("compostable/" + chance)))));
      slimeLeaves.forEach((type, block) -> compost.accept(block.asItem(), type.isNether() ? "medium_high" : "low"));
      slimeSapling.forEach(block -> compost.accept(block.asItem(), "low"));
      slimeTallGrass.forEach(block -> compost.accept(block.asItem(), "low"));
      slimeFern.forEach(block -> compost.accept(block.asItem(), "medium"));
      slimeGrassSeeds.forEach(item -> compost.accept(item, "low"));
      compost.accept(skySlimeVine.get().asItem(), "low_medium");
      compost.accept(enderSlimeVine.get().asItem(), "low_medium");
      compost.accept(enderbarkRoots.get().asItem(), "low_medium");
    });
  }

  /** Lets axes strip the slime logs and wood: 26.3 has the vanilla stripping in a data driven registry that mods cannot extend, so it is done on right click */
  public static void setupStripping() {
    java.util.Map<Block,Block> stripped = new java.util.IdentityHashMap<>();
    for (WoodBlockObject wood : new WoodBlockObject[] {greenheart, skyroot, bloodshroom, enderbark}) {
      stripped.put(wood.getLog(), wood.getStrippedLog());
      stripped.put(wood.getWood(), wood.getStrippedWood());
    }
    net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
      ItemStack stack = player.getItemInHand(hand);
      if (player.isSpectator() || !stack.is(net.minecraft.tags.ItemTags.AXES)) {
        return net.minecraft.world.InteractionResult.PASS;
      }
      net.minecraft.core.BlockPos pos = hit.getBlockPos();
      net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
      Block target = stripped.get(state.getBlock());
      if (target == null) {
        return net.minecraft.world.InteractionResult.PASS;
      }
      level.playSound(player, pos, net.minecraft.sounds.SoundEvents.AXE_STRIP.value(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
      if (!level.isClientSide()) {
        level.setBlock(pos, target.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, state.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)), 11);
        stack.hurtAndBreak(1, player, hand);
      }
      return net.minecraft.world.InteractionResult.SUCCESS;
    });
  }

  /** Fire info for the plants and vines, called once after registration */
  public static void setupFlammability() {
    BiConsumer<FoliageType, Block> plantFireInfo = (type, block) -> {
      if (!type.isNether()) {
        setFlammable(block, 30, 60);
      }
    };
    slimeLeaves.forEach(plantFireInfo);
    slimeTallGrass.forEach(plantFireInfo);
    slimeFern.forEach(plantFireInfo);
    setFlammable(skySlimeVine.get(), 15, 100);
    setFlammable(enderSlimeVine.get(), 15, 100);
    for (WoodBlockObject wood : new WoodBlockObject[] {greenheart, skyroot, bloodshroom, enderbark}) {
      setWoodFireInfo(wood);
    }
  }

  /** Adds all relevant items to the creative tab */
  private static void addTabItems(ItemDisplayParameters itemDisplayParameters, Output output) {
    // ores
    output.accept(cobaltOre);
    output.accept(rawCobalt);
    output.accept(rawCobaltBlock);

    // monsters
    output.accept(terracubeEntity);
    output.accept(skySlimeEntity);
    output.accept(enderSlimeEntity);

    // mob drops
    output.accept(TinkerMaterials.necroticBone);
    output.accept(TinkerModifiers.dragonScale);

    // earth is not in the loop as we only add congealed
    output.accept(congealedSlime.get(SlimeType.EARTH));
    for (SlimeType type : SlimeType.TINKER) {
      output.accept(TinkerCommons.slimeball.get(type));
      output.accept(slime.get(type));
      output.accept(congealedSlime.get(type));
    }

    // slime wood
    accept(output, greenheart);
    output.accept(slimeSapling.get(FoliageType.EARTH));
    output.accept(slimeLeaves.get(FoliageType.EARTH));
    accept(output, skyroot);
    output.accept(slimeSapling.get(FoliageType.SKY));
    output.accept(slimeLeaves.get(FoliageType.SKY));
    accept(output, bloodshroom);
    output.accept(slimeSapling.get(FoliageType.BLOOD));
    output.accept(slimeLeaves.get(FoliageType.BLOOD));
    accept(output, enderbark);
    output.accept(slimeSapling.get(FoliageType.ENDER));
    output.accept(slimeLeaves.get(FoliageType.ENDER));
    output.accept(enderbarkRoots);
    accept(output, slimyEnderbarkRoots);

    // slime foliage
    accept(output, slimeDirt);
    for (FoliageType type : FoliageType.VISIBLE) {
      output.accept(slimeTallGrass.get(type));
      output.accept(slimeFern.get(type));
      if (type == FoliageType.SKY) {
        output.accept(skySlimeVine);
      } else if (type == FoliageType.ENDER) {
        output.accept(enderSlimeVine);
      }
      output.accept(slimeGrassSeeds.get(type));
      output.accept(vanillaSlimeGrass.get(type));
      output.accept(earthSlimeGrass.get(type));
      output.accept(skySlimeGrass.get(type));
      output.accept(ichorSlimeGrass.get(type));
      output.accept(enderSlimeGrass.get(type));
    }

    // geodes
    accept(output, earthGeode);
    accept(output, skyGeode);
    output.accept(steelShard);
    output.accept(steelCluster);
    accept(output, ichorGeode);
    output.accept(cobaltShard);
    output.accept(cobaltCluster);
    accept(output, enderGeode);
    output.accept(knightmetalShard);
    output.accept(knightmetalCluster);
  }

  /** Add a geode to the creative tab */
  private static void accept(CreativeModeTab.Output output, GeodeItemObject geode) {
    output.accept(geode);
    output.accept(geode.getBlock());
    output.accept(geode.getBudding());
    for (BudSize size : BudSize.values()) {
      output.accept(geode.getBud(size));
    }
  }

  /* helpers */

  /** Creates a skull block for the given head type */
  private static SkullBlock makeHead(TinkerHeadType type) {
    BlockBehaviour.Properties props = blockProps(BlockBehaviour.Properties.of()).instrument(instrument(type)).strength(1.0F).pushReaction(PushReaction.POPPED).noOcclusion();
    if (type.isPiglin()) {
      return new PiglinHeadBlock(type, props);
    }
    return new SkullBlock(type, props);
  }

  /** Creates a skull wall block for the given head type */
  private static WallSkullBlock makeWallHead(TinkerHeadType type) {
    BlockBehaviour.Properties props = blockProps(BlockBehaviour.Properties.of()).instrument(instrument(type)).strength(1.0F).pushReaction(PushReaction.POPPED).noOcclusion().overrideLootTable(heads.get(type).getLootTable());
    if (type.isPiglin()) {
      return new PiglinWallHeadBlock(type, props);
    }
    return new WallSkullBlock(type, props);
  }

  /** Gets the note block instrument used by a skull. */
  private static NoteBlockInstrument instrument(TinkerHeadType type) {
    return switch (type) {
      case STRAY, VENOMBONE -> NoteBlockInstrument.SKELETON;
      case BLAZING_BONE, NECRONIUM -> NoteBlockInstrument.WITHER_SKELETON;
      case HUSK, DROWNED -> NoteBlockInstrument.ZOMBIE;
      case PIGLIN_BRUTE, ZOMBIFIED_PIGLIN -> NoteBlockInstrument.PIGLIN;
      default -> NoteBlockInstrument.CUSTOM_HEAD;
    };
  }

  /** Creates a skull wall block for the given head type */
  private static StandingAndWallBlockItem makeHeadItem(TinkerHeadType type) {
    Item.Properties properties = itemProps().rarity(Rarity.UNCOMMON);
    if (type == TinkerHeadType.ENDERMAN) {
      return new EndermanHeadItem(heads.get(type), wallHeads.get(type), properties, Direction.DOWN);
    }
    return new StandingAndWallBlockItem(heads.get(type), wallHeads.get(type), Direction.DOWN, properties);
  }

  private static void setFlammable(Block block, int igniteOdds, int burnOdds) {
    ((net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE).setFlammable(block, igniteOdds, burnOdds);
  }

  /** Properties for a cluster of shards. */
  private static Properties clusterProps() {
    return blockProps(BlockBehaviour.Properties.of()).forceSolidOn().noOcclusion().randomTicks().strength(2.5f).requiresCorrectToolForDrops().pushReaction(PushReaction.POPPED);
  }
}
