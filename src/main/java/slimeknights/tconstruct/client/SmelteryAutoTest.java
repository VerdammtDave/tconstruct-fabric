package slimeknights.tconstruct.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity;

/** Dev harness: builds a real smeltery next to the player and checks that it forms and melts */
final class SmelteryAutoTest {
  private SmelteryAutoTest() {}

  static BlockPos controllerPos;
  private static BlockPos castPos;
  private static BlockPos faucetPos;

  static void build(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      try {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = player.level();
        BlockPos base = player.blockPosition().offset(8, 0, 8);
        buildAt(level, base);
        player.teleportTo(base.getX() + 1.5, base.getY(), base.getZ() - 4.5);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(base.offset(1, 1, 1)));
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: smeltery build failed", t);
      }
    });
  }

  /** Builds the 3x3 smeltery, see DevPlatform.buildSmeltery */
  static void buildAt(net.minecraft.world.level.Level level, BlockPos base) {
    controllerPos = slimeknights.tconstruct.common.DevPlatform.buildSmeltery(level, base);
    castPos = base.offset(1, -1, 4);
  }

  static void check(Minecraft mc, boolean insert) {
    var server = mc.getSingleplayerServer();
    if (server == null || controllerPos == null) {
      return;
    }
    server.execute(() -> {
      try {
        var level = server.getPlayerList().getPlayers().get(0).level();
        BlockState state = level.getBlockState(controllerPos);
        if (!(level.getBlockEntity(controllerPos) instanceof SmelteryBlockEntity smeltery)) {
          TConstruct.LOG.info("AUTOTEST: smeltery no block entity, state {}", state);
          return;
        }
        TConstruct.LOG.info("AUTOTEST: smeltery state {} result {}", state, smeltery.getStructureResult());
        if (!insert && level.getBlockEntity(castPos) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity table) {
          TConstruct.LOG.info("AUTOTEST: smeltery table input {} output {} tank {}", table.getItem(0), table.getItem(1), table.getTank().getFluid());
        }
        if (insert && state.getValue(slimeknights.tconstruct.smeltery.block.controller.ControllerBlock.IN_STRUCTURE)) {
          ItemStack left = smeltery.getItemCapability().insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false);
          int c = smeltery.getTank().fill(new FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenCopper.get(), 270), IFluidHandler.FluidAction.EXECUTE);
          int t = smeltery.getTank().fill(new FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenGold.get(), 90), IFluidHandler.FluidAction.EXECUTE);
          TConstruct.LOG.info("AUTOTEST: smeltery filled copper {} tin {}", c, t);
          TConstruct.LOG.info("AUTOTEST: smeltery inserted iron, remainder {}", left);
        } else {
          TConstruct.LOG.info("AUTOTEST: smeltery tank {} slot0 {}", smeltery.getTank().getFluids(), smeltery.getItemCapability().getStackInSlot(0));
        }
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: smeltery check failed", t);
      }
    });
  }

  static void lookAtSmeltery(Minecraft mc) {
    if (mc.player != null && controllerPos != null) {
      mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(controllerPos.offset(0, 0, 2)));
    }
  }

  static void openScreen(Minecraft mc) {
    if (mc.player != null && mc.gameMode != null && controllerPos != null) {
      var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(controllerPos), Direction.NORTH, controllerPos, false);
      mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }
  }

  static void clientCheck(Minecraft mc) {
    if (mc.level != null && controllerPos != null && mc.level.getBlockEntity(controllerPos) instanceof SmelteryBlockEntity be) {
      TConstruct.LOG.info("AUTOTEST: client smeltery tank {} capacity {} structure {}", be.getTank().getFluids(), be.getTank().getCapacity(), be.getStructure());
      var st = be.getStructure();
      if (st != null) {
        for (var tp : st.getTanks()) {
          var tbe = mc.level.getBlockEntity(tp);
          TConstruct.LOG.info("AUTOTEST: client structure tank {} be {} fluid {}", tp, tbe == null ? null : tbe.getClass().getSimpleName(), tbe instanceof slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity tb ? tb.getTank().getFluid() : null);
        }
      } else {
        TConstruct.LOG.info("AUTOTEST: client structure null");
      }
      var fi = be.getFuelModule().getFuelInfo();
      TConstruct.LOG.info("AUTOTEST: client fuel info empty {} fluid {} total {} capacity {} fuel {} quality {}", fi.isEmpty(), fi.getFluid(), fi.getTotalAmount(), fi.getCapacity(), be.getFuelModule().getFuel(), be.getFuelModule().getFuelQuality());
    } else {
      TConstruct.LOG.info("AUTOTEST: client smeltery BE missing {}", mc.level == null ? null : mc.level.getBlockEntity(controllerPos));
    }
  }

  static void transfer(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null || controllerPos == null) {
      return;
    }
    server.execute(() -> {
      try {
        var level = server.getPlayerList().getPlayers().get(0).level();
        var items = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, controllerPos, null);
        long inserted = 0;
        if (items != null) {
          try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            inserted = items.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.GOLD_INGOT), 2, tx);
            tx.commit();
          }
        }
        TConstruct.LOG.info("AUTOTEST: fabric item storage {} inserted {} gold, slot0 now {}", items != null, inserted, level.getBlockEntity(controllerPos) instanceof SmelteryBlockEntity sm ? sm.getItemCapability().getStackInSlot(1) : null);
        BlockPos tankPos = controllerPos.offset(2, 0, 2);
        var fluids = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, tankPos, null);
        long filled = 0;
        long aborted = 0;
        if (fluids != null) {
          try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            aborted = fluids.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.LAVA), 81 * 100, tx);
          }
          try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            filled = fluids.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.LAVA), 81 * 100, tx);
            tx.commit();
          }
        }
        TConstruct.LOG.info("AUTOTEST: fabric fluid storage {} aborted-sim {} committed {} droplets, tank {}", fluids != null, aborted, filled, level.getBlockEntity(tankPos) instanceof TankBlockEntity tb ? tb.getTank().getFluid() : null);
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: transfer test failed", t);
      }
    });
  }

  static void pour(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null || faucetPos == null) {
      return;
    }
    server.execute(() -> {
      var level = server.getPlayerList().getPlayers().get(0).level();
      if (level.getBlockEntity(faucetPos) instanceof slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity faucet) {
        faucet.activate();
        TConstruct.LOG.info("AUTOTEST: faucet activated, pouring {}", faucet.isPouring());
      } else {
        TConstruct.LOG.info("AUTOTEST: no faucet block entity at {}", faucetPos);
      }
    });
  }
}
