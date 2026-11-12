package slimeknights.tconstruct.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;

/**
 * Dev test platform layout and builder, SERVER SAFE (no client classes) so the dedicated test server can build it too.
 * Layout is documented in test/TESTPLATFORM.md.
 */
public final class DevPlatform {
  private DevPlatform() {}

  /** Floor level (top surface of the plate is y == ORIGIN.y). Stations stand at ORIGIN.y + 1 */
  public static final BlockPos ORIGIN = new BlockPos(2000, 150, 2000);

  /* Station anchors, offsets from ORIGIN */
  /** Smeltery: build base, controller at base+(1,0,-1) = ORIGIN+(5,2,3) facing north, player stands north of it at z-1 */
  public static final BlockPos SMELTERY_BASE = ORIGIN.offset(4, 2, 4);
  public static final BlockPos SMELTERY_CONTROLLER = SMELTERY_BASE.offset(1, 0, -1);
  /** Melter: fuel tank at ORIGIN+(20,1,4), melter on top at ORIGIN+(20,2,4); player stands at z=0 */
  public static final BlockPos MELTER_TANK = ORIGIN.offset(20, 1, 4);
  public static final BlockPos MELTER = MELTER_TANK.above();
  /** Casting table at ORIGIN+(28,1,4), basin at ORIGIN+(31,1,4) */
  public static final BlockPos CAST_TABLE = ORIGIN.offset(28, 1, 4);
  public static final BlockPos CAST_BASIN = ORIGIN.offset(31, 1, 4);
  /** Tank row along z=16: x = 4 fuel tank(lava), 7 ingot tank(iron), 10 fuel gauge(water), 13 ingot gauge(gold), 16 lantern(lava), 19 casting tank(copper); player at z=21 */
  public static final int TANK_ROW_Z = 16;
  /** Table row along z=30: x = 4 tinker station, 7 part builder, 10 crafting station; player at z=34 */
  public static final int TABLE_ROW_Z = 30;


  public static void build(Level level) {
    // plate and cleared space above it
    for (int x = -6; x <= 52; x++) {
      for (int z = -6; z <= 40; z++) {
        level.setBlock(ORIGIN.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        for (int y = 1; y <= 8; y++) {
          level.setBlock(ORIGIN.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
      }
    }
    // smeltery (also sets SmelteryAutoTest.controllerPos for its checks)
    buildSmeltery(level, SMELTERY_BASE);

    // melter on a fuel tank full of lava
    level.setBlock(MELTER_TANK, TinkerSmeltery.searedTank.get(TankType.FUEL_TANK).defaultBlockState(), 3);
    fill(level, MELTER_TANK, Fluids.LAVA, 4000);
    level.setBlock(MELTER, TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);

    // casting table + basin
    level.setBlock(CAST_TABLE, TinkerSmeltery.searedTable.get().defaultBlockState(), 3);
    level.setBlock(CAST_BASIN, TinkerSmeltery.searedBasin.get().defaultBlockState(), 3);

    // tank row
    tank(level, 4, TinkerSmeltery.searedTank.get(TankType.FUEL_TANK).defaultBlockState(), Fluids.LAVA, 4000);
    tank(level, 7, TinkerSmeltery.searedTank.get(TankType.INGOT_TANK).defaultBlockState(), TinkerFluids.moltenIron.get(), 4000);
    tank(level, 10, TinkerSmeltery.searedTank.get(TankType.FUEL_GAUGE).defaultBlockState(), Fluids.WATER, 3000);
    tank(level, 13, TinkerSmeltery.searedTank.get(TankType.INGOT_GAUGE).defaultBlockState(), TinkerFluids.moltenGold.get(), 4000);
    tank(level, 16, TinkerSmeltery.searedLantern.get().defaultBlockState(), Fluids.LAVA, 1000);
    tank(level, 19, TinkerSmeltery.searedCastingTank.get().defaultBlockState(), TinkerFluids.moltenCopper.get(), 4000);

    // copper cans with fluid are put in the hotbar by the 'cans' scenario
    // table row
    level.setBlock(ORIGIN.offset(4, 1, TABLE_ROW_Z), TinkerTables.tinkerStation.get().defaultBlockState(), 3);
    level.setBlock(ORIGIN.offset(7, 1, TABLE_ROW_Z), TinkerTables.partBuilder.get().defaultBlockState(), 3);
    level.setBlock(ORIGIN.offset(10, 1, TABLE_ROW_Z), TinkerTables.craftingStation.get().defaultBlockState(), 3);
    // items lying on the tables (checks the item display transform)
    if (level.getBlockEntity(ORIGIN.offset(10, 1, TABLE_ROW_Z)) instanceof net.minecraft.world.Container c) {
      c.setItem(0, new ItemStack(Items.IRON_INGOT));
      c.setItem(1, new ItemStack(Items.STICK));
      c.setItem(2, new ItemStack(Items.DIAMOND));
    }
    // casting table input cast + casting basin content
    if (level.getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity table) {
      table.setItem(slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity.INPUT, new ItemStack(TinkerSmeltery.ingotCast.get()));
    }
    fill(level, CAST_TABLE, TinkerFluids.moltenIron.get(), 90);
    TConstruct.LOG.info("AUTOTEST: platform built at {}", ORIGIN);
  }

  private static void tank(Level level, int xOffset, BlockState state, Fluid fluid, int amount) {
    BlockPos pos = ORIGIN.offset(xOffset, 1, TANK_ROW_Z);
    level.setBlock(pos, state, 3);
    fill(level, pos, fluid, amount);
  }

  public static void fill(Level level, BlockPos pos, Fluid fluid, int amount) {
    if (level.getBlockEntity(pos) instanceof TankBlockEntity be) {
      be.getTank().fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
    }
  }


  /** Builds the 3x3 smeltery with fuel tank (1000 lava), drain, faucet and casting table; controller ends up at base+(1,0,-1) facing north */
  public static BlockPos buildSmeltery(Level level, BlockPos base) {
    BlockPos controllerPos;
    {
      {
        // clear a box, lay the floor
        for (int x = -2; x <= 5; x++) {
          for (int y = -1; y <= 5; y++) {
            for (int z = -2; z <= 5; z++) {
              level.setBlock(base.offset(x, y, z), y < -1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
          }
        }
        BlockState bricks = TinkerSmeltery.searedBricks.get().defaultBlockState();
        for (int x = -1; x <= 3; x++) {
          for (int z = -1; z <= 3; z++) {
            boolean inner = x >= 0 && x <= 2 && z >= 0 && z <= 2;
            level.setBlock(base.offset(x, -1, z), bricks, 3);
            if (!inner) {
              boolean corner = (x == -1 || x == 3) && (z == -1 || z == 3);
              if (!corner) {
                level.setBlock(base.offset(x, 0, z), bricks, 3);
                level.setBlock(base.offset(x, 1, z), bricks, 3);
              }
            }
          }
        }
        // controller in the north wall, facing out (north), interior lies behind it
        controllerPos = base.offset(1, 0, -1);
        level.setBlock(controllerPos, TinkerSmeltery.smelteryController.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);
        // fuel tank in the east wall
        BlockPos tankPos = base.offset(3, 0, 1);
        level.setBlock(tankPos, TinkerSmeltery.searedTank.get(SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
        if (level.getBlockEntity(tankPos) instanceof TankBlockEntity tank) {
          tank.getTank().fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
        }
        // drain in the south wall, faucet outside pouring into a casting table with an ingot cast
        level.setBlock(base.offset(1, 0, 3), TinkerSmeltery.searedDrain.get().defaultBlockState(), 3);
        level.setBlock(base.offset(1, 0, 4), TinkerSmeltery.searedFaucet.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, Direction.SOUTH), 3);
        BlockPos castPos = base.offset(1, -1, 4);
        level.setBlock(castPos, TinkerSmeltery.searedTable.get().defaultBlockState(), 3);
        if (level.getBlockEntity(castPos) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity table) {
          table.setItem(slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity.INPUT, new ItemStack(TinkerSmeltery.ingotCast.get()));
        }
        TConstruct.LOG.info("AUTOTEST: smeltery built at {}", controllerPos);
      }
    }
    return controllerPos;
  }

}
