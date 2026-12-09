package slimeknights.tconstruct.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.DevPlatform;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tables.menu.PartBuilderContainerMenu;
import slimeknights.tconstruct.tables.menu.slot.LazyResultSlot;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Client side of the multiplayer dev test (-Dtconstruct.mp=alice|bob, run tasks runMpAlice / runMpBob).
 * Waits for the server's READY file, connects to 127.0.0.1:25570, then runs a role script and quits.
 * Bob does a REAL crafting chain through container clicks (part builder -> parts -> tinker station -> tool), so the client->server packets are tested.
 * All checks are logged with the MPTEST prefix, screenshots go to run-c1 (Alice) / run-c2 (Bob) /screenshots.
 */
final class MpTest {
  private MpTest() {}

  private static final String ADDRESS = "127.0.0.1:25570";
  private static final Path READY = Path.of("..", "run-mp", "READY");

  private static String role;
  private static int tick;
  private static int inWorld;
  private static boolean connecting;
  private static boolean rejoining;
  private static boolean scripted;
  private static final Map<Integer,Runnable> STEPS = new TreeMap<>();

  static void init(String roleName) {
    role = roleName;
    ClientTickEvents.END_CLIENT_TICK.register(MpTest::onTick);
    TConstruct.LOG.info("MPTEST[{}]: client test driver active", role);
  }

  private static void onTick(Minecraft mc) {
    tick++;
    if (mc.level == null || mc.player == null) {
      if (!connecting && tick > 150 && mc.isGameLoadFinished() && (mc.gui.screen() != null || rejoining) && Files.exists(READY)) {
        connecting = true;
        TConstruct.LOG.info("MPTEST[{}]: connecting to {}", role, ADDRESS);
        ConnectScreen.startConnecting(mc.gui.screen() != null ? mc.gui.screen() : new net.minecraft.client.gui.screens.TitleScreen(), mc, ServerAddress.parseString(ADDRESS), new ServerData("mptest", ADDRESS, ServerData.Type.OTHER), false, null);
      }
      if (tick > 6000) {
        TConstruct.LOG.error("MPTEST[{}]: could not join, giving up (screen {})", role, mc.gui.screen());
        mc.stop();
      }
      return;
    }
    inWorld++;
    if (rejoining) {
      rejoining = false;
      TConstruct.LOG.info("MPTEST[{}]: rejoined as {}", role, mc.player.getName().getString());
    }
    if (!scripted) {
      scripted = true;
      TConstruct.LOG.info("MPTEST[{}]: joined as {}", role, mc.player.getName().getString());
      if (role.equals("alice")) {
        alice();
      } else {
        bob();
      }
    }
    if (role.equals("alice") && inWorld >= 300 && inWorld % 20 == 0
      && mc.level.getBlockEntity(DevPlatform.SMELTERY_CONTROLLER) instanceof SmelteryBlockEntity sm) {
      int ores = 0;
      for (int i = 0; i < sm.getMeltingInventory().getSlots(); i++) {
        if (!sm.getMeltingInventory().getStackInSlot(i).isEmpty()) {
          ores++;
        }
      }
      log("ORETEST t={} client ores in slots {} of {} tank {}", inWorld, ores, sm.getMeltingInventory().getSlots(), sm.getTank().getContained());
    }
    Runnable step = STEPS.remove(inWorld);
    if (step != null) {
      try {
        step.run();
      } catch (Throwable e) {
        TConstruct.LOG.error("MPTEST[{}]: step at {} failed", role, inWorld, e);
      }
    }
  }

  private static void at(int tick, Runnable step) {
    STEPS.put(tick, step);
  }

  private static Minecraft mc() {
    return Minecraft.getInstance();
  }

  private static void look(BlockPos pos) {
    mc().player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos));
  }

  private static void use(BlockPos pos) {
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND, hit);
  }

  private static void mouseAway() {
    try {
      org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(mc().getWindow().handle(), 8f, 8f);
    } catch (Throwable e) {
      TConstruct.LOG.warn("MPTEST[{}]: mouse warp failed {}", role, e.toString());
    }
  }

  private static void shot(String name) {
    Screenshot.grab(mc(), false);
    TConstruct.LOG.info("MPTEST[{}]: screenshot {}", role, name);
  }

  private static void log(String message, Object... args) {
    TConstruct.LOG.info("MPTEST[" + role + "]: " + message, args);
  }

  /* ------------------------------------------------------------ container helpers */

  private static void click(Slot slot) {
    var menu = mc().player.containerMenu;
    mc().gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc().player);
  }

  /** Puts the carried stack into the first empty main inventory slot */
  private static void stash() {
    var menu = mc().player.containerMenu;
    if (menu.getCarried().isEmpty()) {
      log("stash: nothing carried");
      return;
    }
    for (Slot slot : menu.slots) {
      if (slot.container == mc().player.getInventory() && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36 && !slot.hasItem()) {
        click(slot);
        return;
      }
    }
    log("stash: no free slot");
  }

  /** Picks up the first stack of the given item from the player inventory */
  private static void pickup(net.minecraft.world.item.Item item) {
    for (Slot slot : mc().player.containerMenu.slots) {
      if (slot.container == mc().player.getInventory() && slot.getItem().is(item)) {
        click(slot);
        return;
      }
    }
    log("pickup: {} not found in the inventory", item);
  }

  /** Picks up the first modifiable tool of the player inventory */
  private static void pickupTool() {
    for (Slot slot : mc().player.containerMenu.slots) {
      if (slot.container == mc().player.getInventory() && slot.getItem().getItem() instanceof IModifiable) {
        click(slot);
        return;
      }
    }
    log("pickupTool: no tool in the inventory");
  }

  private static Slot resultSlot() {
    for (Slot slot : mc().player.containerMenu.slots) {
      if (slot instanceof LazyResultSlot) {
        return slot;
      }
    }
    return null;
  }

  private static Slot containerSlot(net.minecraft.world.Container container, int index) {
    for (Slot slot : mc().player.containerMenu.slots) {
      if (slot.container == container && slot.getContainerSlot() == index) {
        return slot;
      }
    }
    return null;
  }

  /* ------------------------------------------------------------ Alice */

  /** Smeltery GUI over the network with live updates, then the casting table / melter results seen from far away and her tool xp */
  private static void alice() {
    BlockPos controller = DevPlatform.SMELTERY_CONTROLLER;
    BlockPos table = DevPlatform.SMELTERY_BASE.offset(1, -1, 4);
    at(100, () -> {
      look(controller);
      logSmeltery("before open");
    });
    at(110, () -> use(controller));
    at(140, () -> {
      log("screen {}", mc().gui.screen());
      mouseAway();
      logSmeltery("gui open");
    });
    at(150, () -> shot("smeltery_gui_before_update"));
    // the server adds iron at its tick 190, so the open GUI must show it later
    at(260, () -> {
      logSmeltery("gui after server update");
      shot("smeltery_gui_after_update");
    });
    at(280, () -> {
      mc().player.closeContainer();
      look(DevPlatform.ORIGIN.offset(4, 1, DevPlatform.TANK_ROW_Z));
      log("client tank row fuel tank {}", tankFluid(DevPlatform.ORIGIN.offset(4, 1, DevPlatform.TANK_ROW_Z)));
    });
    at(300, () -> look(table));
    // the held tool: Alice's server-side tool got xp from breaking blocks, the client copy must show it
    at(500, () -> {
      ItemStack held = mc().player.getMainHandItem();
      if (held.getItem() instanceof IModifiable) {
        ToolStack tool = ToolStack.from(held);
        log("held tool {}", held.getItem());
      } else {
        log("held item {} is not a tool", held);
      }
    });
    at(300, () -> {
      var snapshot = slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.getSnapshot();
      log("book recipes synced: total {} tinker station {} material {} casting basin {}", snapshot.recipes().values().size(),
        snapshot.recipes().byType(slimeknights.tconstruct.library.recipe.TinkerRecipeTypes.TINKER_STATION.get()).size(),
        snapshot.recipes().byType(slimeknights.tconstruct.library.recipe.TinkerRecipeTypes.MATERIAL.get()).size(),
        snapshot.recipes().byType(slimeknights.tconstruct.library.recipe.TinkerRecipeTypes.CASTING_BASIN.get()).size());
      log("fuel durations on the client: coal {} stick {} lava bucket {} dirt {}", slimeknights.tconstruct.library.client.recipe.RecipeDisplayMapper.solidFuelDuration(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL), mc().level), slimeknights.tconstruct.library.client.recipe.RecipeDisplayMapper.solidFuelDuration(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK), mc().level), slimeknights.tconstruct.library.client.recipe.RecipeDisplayMapper.solidFuelDuration(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET), mc().level), slimeknights.tconstruct.library.client.recipe.RecipeDisplayMapper.solidFuelDuration(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT), mc().level));
      net.minecraft.world.item.ItemStack book = new net.minecraft.world.item.ItemStack(slimeknights.tconstruct.shared.TinkerCommons.encyclopedia.get());
      mc().player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
      slimeknights.tconstruct.library.client.book.TinkerBook.getBook(slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.ENCYCLOPEDIA).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
    });
    at(330, () -> {
      if (mc().gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
        log("encyclopedia pages {}", bs.book.getFullPageCount(bs.advancementCache));
        bs.openPage(40);
      }
    });
    at(360, () -> shot("book_encyclopedia_page40"));
    at(365, () -> {
      if (mc().gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
        bs.openPage(60);
      }
    });
    at(395, () -> {
      shot("book_encyclopedia_page60");
      mc().gui.setScreen(null);
    });
    at(520, () -> {
      ItemStack held = mc().player.getMainHandItem();
      if (held.getItem() instanceof IModifiable) {
        ToolStack tool = ToolStack.from(held);
        log("held tool tank fluid {} capacity {} modifiers {}", slimeknights.tconstruct.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER.getFluid(tool),
          slimeknights.tconstruct.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER.getCapacity(tool), tool.getModifierList());
        shot("tool_tank_hand");
      }
    });
    at(740, () -> {
      if (mc().level.getBlockEntity(table) instanceof CastingBlockEntity c) {
        log("RESULT client casting table input {} output {} tank {}", c.getItem(0), c.getItem(1), c.getTank().getFluid());
      } else {
        log("RESULT no casting table BE on the client");
      }
      if (mc().level.getBlockEntity(DevPlatform.MELTER) instanceof MelterBlockEntity m) {
        log("RESULT client melter tank {} item {}", m.getTank().getFluid(), m.getItemHandler().getStackInSlot(0));
      }
      if (mc().level.getBlockEntity(DevPlatform.CAST_BASIN) instanceof CastingBlockEntity basin) {
        log("RESULT client basin input {} output {} tank {}", basin.getItem(0), basin.getItem(1), basin.getTank().getFluid());
      }
      logSmeltery("end");
      shot("casting_table");
    });
    at(700, () -> {
      int stands = mc().level.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.class, mc().player.getBoundingBox().inflate(200)).size();
      var frames = mc().level.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity.class, mc().player.getBoundingBox().inflate(200));
      log("RESULT client sees gadgets: stands {} frames {} frame type {} item {}", stands, frames.size(), frames.isEmpty() ? "-" : frames.get(0).getFrameType(), frames.isEmpty() ? "-" : frames.get(0).getItem());
    });
    at(800, () -> {
      log("done");
      mc().stop();
    });
  }

  /* ------------------------------------------------------------ Bob */

  /** Part builder (3 parts) -> tinker station -> tool, all by container clicks */
  private static void bob() {
    BlockPos partBuilder = DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TABLE_ROW_Z);
    BlockPos station = DevPlatform.ORIGIN.offset(4, 1, DevPlatform.TABLE_ROW_Z);
    at(100, () -> {
      look(partBuilder);
      if (mc().level.getBlockEntity(partBuilder) instanceof PartBuilderBlockEntity be) {
        log("client part builder items material {} pattern {}", be.getItem(PartBuilderBlockEntity.MATERIAL_SLOT), be.getItem(PartBuilderBlockEntity.PATTERN_SLOT));
      } else {
        TConstruct.LOG.error("MPTEST[bob]: no part builder block entity on the client");
      }
    });
    at(110, () -> use(partBuilder));
    at(150, () -> {
      mouseAway();
      var menu = mc().player.containerMenu;
      log("screen {} menu {}", mc().gui.screen(), menu.getClass().getSimpleName());
      if (menu instanceof PartBuilderContainerMenu && mc().level.getBlockEntity(partBuilder) instanceof PartBuilderBlockEntity be) {
        log("client part builder buttons {}", be.getSortedButtons().size());
      }
    });
    at(160, () -> shot("partbuilder_gui"));

    // three parts, each: select button, wait for the server, take the result, put it into the inventory
    String[] parts = {"pick_head", "tool_handle", "tool_binding"};
    for (int i = 0; i < parts.length; i++) {
      String part = parts[i];
      int base = 170 + i * 30;
      if (i > 0) {
        // the previous part consumed the pattern: if the slot is empty, put a fresh stack of patterns into it
        at(base - 8, () -> {
          if (mc().level.getBlockEntity(partBuilder) instanceof PartBuilderBlockEntity be) {
            Slot slot = containerSlot(be, PartBuilderBlockEntity.PATTERN_SLOT);
            if (slot != null && !slot.hasItem()) {
              pickup(slimeknights.tconstruct.tables.TinkerTables.pattern.get());
            }
          }
        });
        at(base - 6, () -> {
          if (mc().level.getBlockEntity(partBuilder) instanceof PartBuilderBlockEntity be && !mc().player.containerMenu.getCarried().isEmpty()) {
            Slot slot = containerSlot(be, PartBuilderBlockEntity.PATTERN_SLOT);
            if (slot != null) {
              click(slot);
              log("pattern slot now {}", slot.getItem());
            }
          }
        });
      }
      at(base, () -> selectPattern(partBuilder, part));
      at(base + 12, () -> {
        Slot result = resultSlot();
        log("part {} result slot {} carried {}", part, result == null ? "missing" : result.getItem(), mc().player.containerMenu.getCarried());
        if (result != null) {
          click(result);
        }
      });
      at(base + 16, () -> {
        log("part {} carried after take {}", part, mc().player.containerMenu.getCarried());
        stash();
      });
    }
    at(262, () -> {
      mc().player.closeContainer();
      look(station);
    });
    at(270, () -> use(station));
    // the parts go into the input slots 1..3 of the station, in the order head, handle, binding
    at(300, () -> {
      var tinker = mc().level.getBlockEntity(station) instanceof TinkerStationBlockEntity ts ? ts : null;
      if (tinker == null) {
        TConstruct.LOG.error("MPTEST[bob]: no tinker station block entity on the client");
        return;
      }
      log("tinker station menu {}", mc().player.containerMenu.getClass().getSimpleName());
      pickup(slimeknights.tconstruct.tools.TinkerToolParts.pickHead.get());
    });
    at(302, () -> placeStation(station, 1));
    at(304, () -> pickup(slimeknights.tconstruct.tools.TinkerToolParts.toolHandle.get()));
    at(306, () -> placeStation(station, 2));
    at(308, () -> pickup(slimeknights.tconstruct.tools.TinkerToolParts.toolBinding.get()));
    at(310, () -> placeStation(station, 3));
    at(330, () -> {
      Slot result = resultSlot();
      log("station result slot {}", result == null ? "missing" : result.getItem());
      shot("tinker_station_gui");
      if (result != null && !result.getItem().isEmpty()) {
        click(result);
      }
    });
    at(334, () -> {
      log("station carried {}", mc().player.containerMenu.getCarried());
      stash();
    });
    at(345, () -> {
      for (ItemStack stack : mc().player.getInventory().getNonEquipmentItems()) {
        if (stack.getItem() instanceof IModifiable) {
          log("client inventory tool {} materials {} durability {}", stack.getItem(), ToolStack.from(stack).getMaterials().getList(), ToolStack.from(stack).getStats().getInt(slimeknights.tconstruct.library.tools.stat.ToolStats.DURABILITY));
        }
      }
    });
    // apply a modifier: tool into the tool slot 0, redstone into slot 1, take the result
    at(350, () -> pickupTool());
    at(352, () -> placeStation(station, 0));
    at(354, () -> pickup(net.minecraft.world.item.Items.REDSTONE));
    at(356, () -> placeStation(station, 1));
    at(372, () -> {
      Slot result = resultSlot();
      log("modifier result slot {}", result == null ? "missing" : result.getItem());
      shot("tinker_station_modifier");
      if (result != null && !result.getItem().isEmpty()) {
        click(result);
      }
    });
    at(376, () -> {
      log("modifier carried {}", mc().player.containerMenu.getCarried());
      stash();
    });
    at(390, () -> {
      for (ItemStack stack : mc().player.getInventory().getNonEquipmentItems()) {
        if (stack.getItem() instanceof IModifiable) {
          log("client inventory tool after modifier {} modifiers {}", stack.getItem(), ToolStack.from(stack).getModifierList());
        }
      }
      mc().player.closeContainer();
    });
    // disconnect and join again: the saved inventory and all block entity data have to come back
    at(410, () -> {
      log("disconnecting");
      rejoining = true;
      connecting = false;
      tick = 0;
      mc().disconnectFromWorld(net.minecraft.network.chat.Component.literal("mptest rejoin"));
    });
    at(450, () -> {
      for (ItemStack stack : mc().player.getInventory().getNonEquipmentItems()) {
        if (stack.getItem() instanceof IModifiable) {
          log("after rejoin inventory tool {} modifiers {}", stack.getItem(), ToolStack.from(stack).getModifierList());
        }
      }
      logSmeltery("after rejoin");
      log("after rejoin tank row fuel tank {} iron tank {}", tankFluid(DevPlatform.ORIGIN.offset(4, 1, DevPlatform.TANK_ROW_Z)), tankFluid(DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TANK_ROW_Z)));
    });
    // far looks: tank row and the melter, and the smeltery contents as seen by a player who never opened it
    at(470, () -> look(DevPlatform.ORIGIN.offset(10, 1, DevPlatform.TANK_ROW_Z)));
    at(490, () -> {
      log("client tank row water gauge {} iron tank {}", tankFluid(DevPlatform.ORIGIN.offset(10, 1, DevPlatform.TANK_ROW_Z)), tankFluid(DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TANK_ROW_Z)));
      shot("tank_row_far");
    });
    at(760, () -> {
      look(DevPlatform.MELTER);
      if (mc().level.getBlockEntity(DevPlatform.MELTER) instanceof MelterBlockEntity m) {
        log("RESULT client melter tank {} item {}", m.getTank().getFluid(), m.getItemHandler().getStackInSlot(0));
      }
      logSmeltery("bob end");
      shot("melter_far");
    });
    at(900, () -> {
      log("done");
      mc().stop();
    });
  }

  private static void selectPattern(BlockPos partBuilder, String name) {
    if (!(mc().level.getBlockEntity(partBuilder) instanceof PartBuilderBlockEntity be)) {
      return;
    }
    var buttons = be.getSortedButtons();
    for (int i = 0; i < buttons.size(); i++) {
      if (buttons.get(i).toString().endsWith(name)) {
        log("select button {} ({}) of {}", i, buttons.get(i), buttons.size());
        mc().gameMode.handleInventoryButtonClick(mc().player.containerMenu.containerId, i);
        return;
      }
    }
    log("pattern {} not among the {} buttons", name, buttons.size());
  }

  private static void placeStation(BlockPos station, int index) {
    if (mc().level.getBlockEntity(station) instanceof TinkerStationBlockEntity ts) {
      Slot slot = containerSlot(ts, index);
      if (slot == null) {
        log("station slot {} not found", index);
      } else {
        click(slot);
        log("placed into station slot {} -> {}", index, slot.getItem());
      }
    }
  }

  private static Object tankFluid(BlockPos pos) {
    return mc().level.getBlockEntity(pos) instanceof TankBlockEntity tank ? tank.getTank().getFluid() : "no tank BE";
  }

  private static void logSmeltery(String when) {
    if (mc().level.getBlockEntity(DevPlatform.SMELTERY_CONTROLLER) instanceof SmelteryBlockEntity be) {
      log("smeltery ({}) client tank {} capacity {} structure {}", when, be.getTank().getFluids(), be.getTank().getCapacity(), be.getStructure() != null);
    } else {
      log("smeltery ({}) no controller BE on the client", when);
    }
  }
}
