package slimeknights.tconstruct.common.registration;

import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.PushReaction;
import slimeknights.mantle.registration.deferred.BlockDeferredRegister;
import slimeknights.mantle.registration.deferred.ItemDeferredRegister;
import slimeknights.mantle.registration.object.BuildingBlockObject;
import slimeknights.mantle.registration.object.ItemObject;
import slimeknights.mantle.registration.object.WoodBlockObject;
import slimeknights.mantle.registration.object.WoodBlockObject.WoodVariant;
import slimeknights.neo.neoforge.registries.DeferredHolder;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.BlockEntityTypeHelper;

import java.util.function.Function;
import java.util.function.Supplier;

/** Additional methods in deferred register extension */
@SuppressWarnings({"UnusedReturnValue", "rawtypes", "unchecked"})
public class BlockDeferredRegisterExtension extends BlockDeferredRegister {
  public BlockDeferredRegisterExtension(String modID) {
    super(modID);
  }

  /**
   * Registers a full wood set (planks, logs, doors, signs, ...) the way Mantle did.
   * @param name             Name of the wood
   * @param behaviorCreator  Creates the base properties for the variants
   * @param flammable        Unused, fire info is registered by the caller
   */
  public WoodBlockObject registerWood(String name, Function<WoodVariant,Properties> behaviorCreator, boolean flammable) {
    var id = resource(name);
    BlockSetType setType = new BlockSetTypeBuilder().register(id);
    WoodType woodType = new WoodTypeBuilder().register(id, setType);
    Function<Block, ? extends BlockItem> item = block -> new BlockItem(block, ItemDeferredRegister.setIdFromCurrentKey(new Item.Properties()));

    // planks with slab and stairs, plus fence
    Supplier<Properties> planks = () -> setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(2.0f, 3.0f));
    BuildingBlockObject planksObj = registerBuilding(name + "_planks", () -> new Block(planks.get()), item);
    ItemObject<FenceBlock> fence = register(name + "_fence", () -> new FenceBlock(setIdFromCurrentKey(BlockBehaviour.Properties.ofFullCopy(planksObj.get()).forceSolidOn())), item);
    // logs and wood
    Supplier<RotatedPillarBlock> stripped = () -> new RotatedPillarBlock(setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(2.0f)));
    ItemObject<RotatedPillarBlock> strippedLog = register("stripped_" + name + "_log", stripped, item);
    ItemObject<RotatedPillarBlock> strippedWood = register("stripped_" + name + "_wood", stripped, item);
    ItemObject<RotatedPillarBlock> log = register(name + "_log", () -> new RotatedPillarBlock(setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.LOG).instrument(NoteBlockInstrument.BASS).strength(2.0f))), item);
    ItemObject<RotatedPillarBlock> wood = register(name + "_wood", () -> new RotatedPillarBlock(setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0f))), item);

    // doors
    ItemObject<DoorBlock> door = register(name + "_door", () -> new DoorBlock(setType, setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED))), item);
    ItemObject<TrapDoorBlock> trapdoor = register(name + "_trapdoor", () -> new TrapDoorBlock(setType, setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().isValidSpawn(Blocks::never))), item);
    ItemObject<FenceGateBlock> fenceGate = register(name + "_fence_gate", () -> new FenceGateBlock(woodType, setIdFromCurrentKey(BlockBehaviour.Properties.ofFullCopy(fence.get()))), item);
    // redstone
    Supplier<Properties> redstone = () -> setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollision().pushReaction(PushReaction.POPPED).strength(0.5F));
    ItemObject<PressurePlateBlock> plate = register(name + "_pressure_plate", () -> new PressurePlateBlock(setType, redstone.get()), item);
    ItemObject<ButtonBlock> button = register(name + "_button", () -> new ButtonBlock(setType, 30, redstone.get()), item);
    // signs use the vanilla classes, the sign block entity types are patched to accept them
    Supplier<Properties> signProps = () -> setIdFromCurrentKey(behaviorCreator.apply(WoodVariant.PLANKS).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollision().strength(1.0F));
    DeferredHolder standing = registerNoItem(name + "_sign", () -> new StandingSignBlock(woodType, signProps.get()));
    DeferredHolder wall = registerNoItem(name + "_wall_sign", () -> new WallSignBlock(woodType, signProps.get()));
    DeferredHolder hanging = registerNoItem(name + "_hanging_sign", () -> new CeilingHangingSignBlock(woodType, signProps.get()));
    DeferredHolder wallHanging = registerNoItem(name + "_wall_hanging_sign", () -> new WallHangingSignBlock(woodType, signProps.get()));
    BlockEntityTypeHelper.addSignBlocks(standing, wall, hanging, wallHanging);
    itemRegister.register(name + "_sign", () -> ItemDeferredRegister.withCurrentItemKey(ResourceKey.create(Registries.ITEM, resource(name + "_sign")),
      () -> new StandingAndWallBlockItem((Block) standing.get(), (Block) wall.get(), Direction.DOWN, ItemDeferredRegister.setIdFromCurrentKey(new Item.Properties().stacksTo(16)))));
    itemRegister.register(name + "_hanging_sign", () -> ItemDeferredRegister.withCurrentItemKey(ResourceKey.create(Registries.ITEM, resource(name + "_hanging_sign")),
      () -> new HangingSignItem((Block) hanging.get(), (Block) wallHanging.get(), ItemDeferredRegister.setIdFromCurrentKey(new Item.Properties().stacksTo(16)))));
    return new WoodBlockObject(TConstruct.getResource(name), woodType, planksObj,
      log, strippedLog, wood, strippedWood, fence, fenceGate, door, trapdoor, plate, button, standing, wall, hanging, wallHanging);
  }

  /**
   * Registers a geode block
   * @param name         Geode name
   * @param color        Color of the geode
   * @param blockSound   Sound of the block and budding block
   * @param props        Item props
   * @return The geode block
   */
  public GeodeItemObject registerGeode(String name, net.minecraft.world.level.material.MapColor color, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> blockSound, net.minecraft.sounds.SoundEvent chimeSound,
                                       java.util.Map<GeodeItemObject.BudSize,net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet>> clusterSounds, int baseLight, Item.Properties props) {
    ResourceKey<Item> shardKey = ResourceKey.create(Registries.ITEM, resource(name));
    DeferredHolder<Item, Item> shard = itemRegister.register(name, () -> ItemDeferredRegister.withCurrentItemKey(shardKey, () -> new Item(ItemDeferredRegister.setIdFromCurrentKey(props))));
    return new GeodeItemObject(shard, this, color, blockSound, chimeSound, clusterSounds, baseLight, props);
  }
}
