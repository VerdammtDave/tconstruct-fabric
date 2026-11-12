package slimeknights.tconstruct.common;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectContext;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectManager;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Server side driver of the multiplayer dev test, only active with -Dtconstruct.mptest=true (run task runMpServer).
 * Builds the DevPlatform, writes the READY file the clients wait for, puts Alice at the smeltery and Bob at the part builder,
 * and runs the scripted server actions (see schedule()) at fixed ticks counted from the moment both players are connected.
 * The clients (client/MpTest) do the real player interactions (container clicks) and log what they see.
 * Everything is logged with the MPTEST prefix. SERVER SAFE: must not touch client classes.
 */
public final class MpServerTest {
  private MpServerTest() {}

  private static final int TIMEOUT_TICKS = 20 * 400;
  private static int ticks;
  private static int bothJoinedAt = -1;
  private static int everJoined;
  private static boolean builtDone;
  /** Steps keyed by ticks after both players joined */
  private static final Map<Integer,Runnable> STEPS = new TreeMap<>();

  public static void init() {
    ServerLifecycleEvents.SERVER_STARTED.register(MpServerTest::onStarted);
    ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(server, handler.getPlayer()));
    ServerTickEvents.END_SERVER_TICK.register(MpServerTest::tick);
    ServerTickEvents.END_SERVER_TICK.register(MpServerTest::bookCheck);
    TConstruct.LOG.info("MPTEST: server test driver active");
  }

  /** ticks since join per player name, book check is logged once 40 ticks after joining */
  private static final Map<String,Integer> BOOK_WAIT = new java.util.HashMap<>();

  private static void bookCheck(MinecraftServer server) {
    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
      String name = p.getGameProfile().name();
      int t = BOOK_WAIT.merge(name, 1, Integer::sum);
      if (name.equals("Alice") && builtDone && server.overworld().getBlockEntity(DevPlatform.SMELTERY_CONTROLLER) instanceof SmelteryBlockEntity sm) {
        if (t == 300) {
          for (int i = 0; i < 4; i++) {
            sm.getMeltingInventory().insertItem(i, new ItemStack(Items.IRON_ORE), false);
          }
          TConstruct.LOG.info("MPTEST: ORETEST inserted 4 iron ore, tank {}", sm.getTank().getFluids());
        }
        if (t == 420) {
          for (int i = 4; i < 7; i++) {
            sm.getMeltingInventory().insertItem(i, new ItemStack(Items.IRON_ORE), false);
          }
          TConstruct.LOG.info("MPTEST: ORETEST inserted 3 more iron ore");
        }
        if (t >= 300 && t % 20 == 0) {
          TConstruct.LOG.info("MPTEST: ORETEST t={} server tank contained {} {}", t, sm.getTank().getContained(), sm.getTank().getFluids());
        }
      }
      if (t == 40) {
        boolean has = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
          if (p.getInventory().getItem(i).is(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get())) {
            has = true;
          }
        }
        var adv = server.getAdvancements().get(Identifier.parse("tconstruct:internal/starting_book"));
        TConstruct.LOG.info("MPTEST: BOOKCHECK {} has materials_and_you={} advancementLoaded={} done={}", name, has, adv != null,
          adv != null && p.getAdvancements().getOrStartProgress(adv).isDone());
      }
    }
  }

  private static void onStarted(MinecraftServer server) {
    server.execute(() -> {
      try {
        ServerLevel level = server.overworld();
        DevPlatform.build(level);
        // keep the platform chunks loaded so block entities tick even while nobody is close
        for (int cx = (DevPlatform.ORIGIN.getX() - 8) >> 4; cx <= (DevPlatform.ORIGIN.getX() + 54) >> 4; cx++) {
          for (int cz = (DevPlatform.ORIGIN.getZ() - 8) >> 4; cz <= (DevPlatform.ORIGIN.getZ() + 42) >> 4; cz++) {
            level.setChunkForced(cx, cz, true);
          }
        }
        // part builder with a pattern and wood ready, Bob only has to open it (iron is not craftable in the part builder, it comes from the smeltery)
        BlockPos pb = DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TABLE_ROW_Z);
        if (level.getBlockEntity(pb) instanceof PartBuilderBlockEntity be) {
          be.setItem(PartBuilderBlockEntity.MATERIAL_SLOT, new ItemStack(Items.OAK_LOG, 16));
          be.setItem(PartBuilderBlockEntity.PATTERN_SLOT, new ItemStack(TinkerTables.pattern.get()));
        }
        builtDone = true;
        Files.writeString(Path.of("READY"), "ready");
        TConstruct.LOG.info("MPTEST: platform built, READY written");
      } catch (Throwable t) {
        TConstruct.LOG.error("MPTEST: build failed", t);
      }
    });
  }

  private static void onJoin(MinecraftServer server, ServerPlayer player) {
    everJoined++;
    String name = player.getGameProfile().name();
    TConstruct.LOG.info("MPTEST: {} joined ({} online, ever {})", name, server.getPlayerList().getPlayerCount(), everJoined);
    BlockPos look;
    double dx, dz;
    if (name.equals("Alice")) {
      dx = 5.5; dz = -0.5;
      look = DevPlatform.SMELTERY_CONTROLLER;
    } else {
      dx = 7.5; dz = DevPlatform.TABLE_ROW_Z + 3.5;
      look = DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TABLE_ROW_Z);
    }
    if (name.equals("Bob")) {
      // the blank pattern is consumed by every part, Bob puts a fresh one into the part builder for each
      player.getInventory().add(new ItemStack(TinkerTables.pattern.get(), 4));
      player.getInventory().add(new ItemStack(Items.REDSTONE, 4));
    }
    player.teleportTo(DevPlatform.ORIGIN.getX() + dx, DevPlatform.ORIGIN.getY() + 1, DevPlatform.ORIGIN.getZ() + dz);
    player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(look));
  }

  private static ServerPlayer player(MinecraftServer server, String name) {
    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
      if (p.getGameProfile().name().equals(name)) {
        return p;
      }
    }
    return null;
  }

  private static void at(int tick, Runnable step) {
    STEPS.put(tick, step);
  }

  /** Fills STEPS, tick numbers are counted from both players being connected (clients log their own inWorld ticks, which are about the same for Alice and 60 higher for Bob) */
  private static void schedule(MinecraftServer server) {
    ServerLevel level = server.overworld();

    // ---- smeltery: alloy + faucet casting table (Alice looks at it)
    at(100, () -> {
      if (level.getBlockEntity(DevPlatform.SMELTERY_CONTROLLER) instanceof SmelteryBlockEntity smeltery) {
        int c = smeltery.getTank().fill(new FluidStack(TinkerFluids.moltenCopper.get(), 270), IFluidHandler.FluidAction.EXECUTE);
        int g = smeltery.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), 90), IFluidHandler.FluidAction.EXECUTE);
        TConstruct.LOG.info("MPTEST: smeltery filled copper {} gold {}, structure {}", c, g, smeltery.getStructureResult());
      } else {
        TConstruct.LOG.error("MPTEST: smeltery controller block entity missing");
      }
    });
    at(190, () -> {
      if (level.getBlockEntity(DevPlatform.SMELTERY_CONTROLLER) instanceof SmelteryBlockEntity smeltery) {
        int i = smeltery.getTank().fill(new FluidStack(TinkerFluids.moltenIron.get(), 180), IFluidHandler.FluidAction.EXECUTE);
        TConstruct.LOG.info("MPTEST: smeltery iron added {}, tank {}", i, smeltery.getTank().getFluids());
      }
    });
    at(215, () -> {
      BlockPos faucet = DevPlatform.SMELTERY_BASE.offset(1, 0, 4);
      if (level.getBlockEntity(faucet) instanceof FaucetBlockEntity f) {
        f.activate();
        TConstruct.LOG.info("MPTEST: faucet activated, pouring {}", f.isPouring());
      } else {
        TConstruct.LOG.error("MPTEST: no faucet block entity");
      }
    });

    // ---- casting basin: a full iron block worth of metal poured directly into the tank
    at(216, () -> {
      if (level.getBlockEntity(DevPlatform.CAST_BASIN) instanceof CastingBlockEntity basin) {
        int filled = basin.getTank().fill(new FluidStack(TinkerFluids.moltenIron.get(), 810), IFluidHandler.FluidAction.EXECUTE);
        TConstruct.LOG.info("MPTEST: basin filled {} tank {}", filled, basin.getTank().getFluid());
      } else {
        TConstruct.LOG.error("MPTEST: no basin block entity");
      }
    });

    // ---- melter: four iron ingots on top of the lava tank
    at(210, () -> {
      if (level.getBlockEntity(DevPlatform.MELTER) instanceof MelterBlockEntity m) {
        ItemStack left = m.getItemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false);
        TConstruct.LOG.info("MPTEST: melter loaded, remainder {}", left);
      } else {
        TConstruct.LOG.error("MPTEST: no melter block entity");
      }
    });

    // ---- worldgen: place the slime trees on slime soil and locate the islands
    at(640, () -> {
      var src = server.createCommandSourceStack().withSuppressedOutput();
      BlockPos base = DevPlatform.ORIGIN.offset(60, 1, 60);
      String[] trees = {"earth_slime_tree", "sky_slime_tree", "ender_slime_tree", "blood_slime_fungus"};
      // compost component and axe stripping
      {
        var leaf = new ItemStack(slimeknights.tconstruct.world.TinkerWorld.slimeLeaves.get(slimeknights.tconstruct.world.block.FoliageType.EARTH));
        TConstruct.LOG.info("MPTEST: compostable leaves {} fern {}", leaf.get(net.minecraft.core.component.DataComponents.COMPOSTABLE) != null,
          new ItemStack(slimeknights.tconstruct.world.TinkerWorld.slimeFern.get(slimeknights.tconstruct.world.block.FoliageType.SKY)).get(net.minecraft.core.component.DataComponents.COMPOSTABLE) != null);
        ServerPlayer alice = player(server, "Alice");
        if (alice != null) {
          BlockPos logPos = base.offset(0, 8, 20);
          level.setBlock(logPos, slimeknights.tconstruct.world.TinkerWorld.greenheart.getLog().defaultBlockState(), 3);
          alice.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
          var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(logPos), net.minecraft.core.Direction.UP, logPos, false);
          var result = net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(alice, level, InteractionHand.MAIN_HAND, hit);
          TConstruct.LOG.info("MPTEST: strip greenheart log result {} now {}", result, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(logPos).getBlock()));
        }
      }
      // ender tree through its tree grower, the way a planted propagule grows
      {
        BlockPos at = base.offset(60, 0, 0);
        for (int dx = -3; dx <= 3; dx++) {
          for (int dz = -3; dz <= 3; dz++) {
            level.setBlock(at.offset(dx, -1, dz), slimeknights.tconstruct.world.TinkerWorld.slimeDirt.get(slimeknights.tconstruct.world.block.DirtType.ENDER).defaultBlockState(), 3);
          }
        }
        var grower = new slimeknights.tconstruct.world.worldgen.trees.SlimeTree(slimeknights.tconstruct.world.block.FoliageType.ENDER).getTreeGrower();
        var state = slimeknights.tconstruct.world.TinkerWorld.slimeSapling.get(slimeknights.tconstruct.world.block.FoliageType.ENDER).defaultBlockState();
        level.setBlock(at, state, 3);
        boolean grown = false;
        for (int attempt = 0; attempt < 5 && !grown; attempt++) {
          level.setBlock(at, state, 3);
          grown = grower.growTree(level, level.getChunkSource().getGenerator(), at, state, level.getRandom());
        }
        int logs = 0;
        int leaves = 0;
        for (int y = 0; y < 40; y++) {
          for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
              var st = level.getBlockState(at.offset(dx, y, dz));
              if (st.is(slimeknights.tconstruct.common.TinkerTags.Blocks.SLIMY_LOGS)) {
                logs++;
              } else if (st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
                leaves++;
              }
            }
          }
        }
        TConstruct.LOG.info("MPTEST: ender tree via grower grown {} logs {} leaves {}", grown, logs, leaves);
      }
      for (int i = 0; i < trees.length; i++) {
        BlockPos at = base.offset(i * 12, 0, 0);
        for (int dx = -2; dx <= 2; dx++) {
          for (int dz = -2; dz <= 2; dz++) {
            level.setBlock(at.offset(dx, -1, dz), slimeknights.tconstruct.world.TinkerWorld.slimeDirt.get(slimeknights.tconstruct.world.block.DirtType.EARTH).defaultBlockState(), 3);
          }
        }
        try {
          var feature = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.FEATURE, TConstruct.getResource(trees[i])));
          boolean placed = feature.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), at);
          int logs = 0;
          int leaves = 0;
          for (int y = 0; y < 30; y++) {
            for (int dx = -6; dx <= 6; dx++) {
              for (int dz = -6; dz <= 6; dz++) {
                var state = level.getBlockState(at.offset(dx, y, dz));
                if (state.is(slimeknights.tconstruct.common.TinkerTags.Blocks.SLIMY_LOGS)) {
                  logs++;
                } else if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
                  leaves++;
                }
              }
            }
          }
          TConstruct.LOG.info("MPTEST: tree {} placed {} logs {} leaves {}", trees[i], placed, logs, leaves);
        } catch (RuntimeException e) {
          TConstruct.LOG.error("MPTEST: tree {} failed", trees[i], e);
        }
      }
      for (String island : new String[] {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island", "blood_island", "end_slime_island"}) {
        var structure = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island)));
        TConstruct.LOG.info("MPTEST: structure {} loaded {}", island, structure.isPresent());
      }
    });

    // ---- worldgen: generate the islands with /place structure and count the blocks
    at(650, () -> {
      var src = server.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER);
      String[] islands = {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island", "blood_island"};
      for (int i = 0; i < islands.length; i++) {
        int x = 2400 + i * 200;
        int z = 2400;
        for (int cx = -4; cx <= 4; cx++) {
          for (int cz = -4; cz <= 4; cz++) {
            level.getChunk((x >> 4) + cx, (z >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
          }
        }
        String cmd = "place structure tconstruct:" + islands[i] + " " + x + " 120 " + z;
        try {
          server.getCommands().performPrefixedCommand(src, cmd);
        } catch (RuntimeException e) {
          TConstruct.LOG.error("MPTEST: island command {} failed", cmd, e);
        }
        int solid = 0;
        int plants = 0;
        for (int dx = -40; dx <= 40; dx++) {
          for (int dz = -40; dz <= 40; dz++) {
            for (int y = 50; y < 200; y++) {
              var state = level.getBlockState(new BlockPos(x + dx, y, z + dz));
              String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
              if (id.equals("tconstruct")) {
                solid++;
              }
            }
          }
        }
        TConstruct.LOG.info("MPTEST: island {} tconstruct blocks {}", islands[i], solid);
      }
    });

    // ---- natural generation: locate the islands in a fresh world, count cobalt ore and geodes in generated nether chunks, check the spawn lists
    at(660, () -> {
      var registries = level.registryAccess();
      var structures = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
      for (String island : new String[] {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island", "blood_island", "end_slime_island"}) {
        var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island)));
        if (holder.isEmpty()) {
          continue;
        }
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false);
        TConstruct.LOG.info("MPTEST: natural {} nearest {}", island, found == null ? "none within 100 chunks" : found.getFirst());
      }
      var nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
      if (nether != null) {
        var bloodHolder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource("blood_island")));
        var bloodFound = nether.getChunkSource().getGenerator().findNearestMapStructure(nether, net.minecraft.core.HolderSet.direct(bloodHolder.get()), BlockPos.ZERO, 100, false);
        if (bloodFound != null) {
          BlockPos c = bloodFound.getFirst();
          for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
              nether.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
            }
          }
          java.util.TreeMap<Integer,Integer> ours = new java.util.TreeMap<>();
          java.util.TreeMap<Integer,String> around = new java.util.TreeMap<>();
          for (int y = 0; y < 128; y++) {
            int count = 0;
            int solid = 0;
            int air = 0;
            int lava = 0;
            for (int dx = -24; dx <= 24; dx++) {
              for (int dz = -24; dz <= 24; dz++) {
                var state = nether.getBlockState(new BlockPos(c.getX() + dx, y, c.getZ() + dz));
                if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("tconstruct")) {
                  count++;
                } else if (state.isAir()) {
                  air++;
                } else if (state.getFluidState().isEmpty()) {
                  solid++;
                } else {
                  lava++;
                }
              }
            }
            if (count > 0) {
              ours.put(y, count);
            }
            if (y % 8 == 0 || count > 0) {
              around.put(y, "solid " + solid + " air " + air + " fluid " + lava);
            }
          }
          TConstruct.LOG.info("MPTEST: blood island at {} tconstruct blocks per y {}", c, ours);
          TConstruct.LOG.info("MPTEST: blood island surroundings per y {}", around);
        }
        int cobalt = 0;
        int geode = 0;
        for (int cx = -6; cx <= 6; cx++) {
          for (int cz = -6; cz <= 6; cz++) {
            var chunk = nether.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
            for (int x = 0; x < 16; x++) {
              for (int z = 0; z < 16; z++) {
                for (int y = nether.getMinY(); y < nether.getMaxY(); y++) {
                  var block = chunk.getBlockState(new BlockPos(cx * 16 + x, y, cz * 16 + z)).getBlock();
                  if (block == slimeknights.tconstruct.world.TinkerWorld.cobaltOre.get()) {
                    cobalt++;
                  } else if (block == slimeknights.tconstruct.world.TinkerWorld.ichorGeode.getBlock() || block == slimeknights.tconstruct.world.TinkerWorld.ichorGeode.getBudding()) {
                    geode++;
                  }
                }
              }
            }
          }
        }
        TConstruct.LOG.info("MPTEST: nether 13x13 chunks cobalt ore {} ichor geode blocks {}", cobalt, geode);
      }
    });

    // ---- loot hook: a pickaxe with autosmelt must turn raw iron ore drops into iron ingots (modifier loot processing through the LootTable mixin)
    at(225, () -> {
      ServerPlayer alice = player(server, "Alice");
      if (alice == null) {
        return;
      }
      ItemStack held = MpTools.testPickaxe();
      ToolStack ts = ToolStack.from(held);
      ts.addModifier(slimeknights.tconstruct.tools.data.ModifierIds.autosmelt, 1);
      ts.updateStack(held);
      var state = Blocks.IRON_ORE.defaultBlockState();
      var plain = net.minecraft.world.level.block.Block.getDrops(state, level, DevPlatform.ORIGIN, null, alice, new ItemStack(Items.IRON_PICKAXE));
      var smelted = net.minecraft.world.level.block.Block.getDrops(state, level, DevPlatform.ORIGIN, null, alice, held);
      TConstruct.LOG.info("MPTEST: loot plain pickaxe {} autosmelt tool {}", plain, smelted);
      ItemStack lustrous = MpTools.testPickaxe();
      ToolStack lt = ToolStack.from(lustrous);
      lt.addModifier(slimeknights.tconstruct.tools.data.ModifierIds.lustrous, 1);
      lt.updateStack(lustrous);
      TConstruct.LOG.info("MPTEST: loot lustrous iron ore {} gold ore {} stone {}",
        net.minecraft.world.level.block.Block.getDrops(state, level, DevPlatform.ORIGIN, null, alice, lustrous),
        net.minecraft.world.level.block.Block.getDrops(Blocks.GOLD_ORE.defaultBlockState(), level, DevPlatform.ORIGIN, null, alice, lustrous),
        net.minecraft.world.level.block.Block.getDrops(Blocks.STONE.defaultBlockState(), level, DevPlatform.ORIGIN, null, alice, lustrous));
    });

    // ---- block xp event: 40 coal ores broken with a plain and an experienced pickaxe, the experienced one must give clearly more xp
    at(227, () -> {
      ServerPlayer alice = player(server, "Alice");
      if (alice == null) {
        return;
      }
      alice.setGameMode(GameType.SURVIVAL);
      BlockPos base = DevPlatform.ORIGIN.offset(40, 1, 40);
      int[] totals = new int[2];
      for (int run = 0; run < 2; run++) {
        ItemStack tool = MpTools.testPickaxe();
        if (run == 1) {
          ToolStack ts = ToolStack.from(tool);
          ts.addModifier(slimeknights.tconstruct.tools.data.ModifierIds.experienced, 2);
          ts.updateStack(tool);
        }
        alice.setItemInHand(InteractionHand.MAIN_HAND, tool);
        for (int i = 0; i < 40; i++) {
          BlockPos p = base.offset(i % 20, 0, run * 3 + i / 20);
          level.setBlock(p, Blocks.COAL_ORE.defaultBlockState(), 3);
          alice.gameMode.destroyBlock(p);
        }
        int sum = 0;
        for (var orb : level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new net.minecraft.world.phys.AABB(base).inflate(60))) {
          sum += orb.getValue();
          orb.discard();
        }
        totals[run] = sum;
      }
      TConstruct.LOG.info("MPTEST: block xp plain {} experienced {}", totals[0], totals[1]);
    });

    // ---- tool leveling and block breaking with a real tool on the server player (Alice, survival)
    at(230, () -> {
      ServerPlayer alice = player(server, "Alice");
      if (alice == null) {
        TConstruct.LOG.error("MPTEST: Alice is gone");
        return;
      }
      alice.setGameMode(GameType.SURVIVAL);
      alice.setItemInHand(InteractionHand.MAIN_HAND, MpTools.testPickaxe());
      BlockPos wall = DevPlatform.ORIGIN.offset(24, 1, 10);
      for (int x = 0; x < 4; x++) {
        for (int y = 0; y < 3; y++) {
          level.setBlock(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState(), 3);
        }
      }
      ItemStack tool = alice.getMainHandItem();
      TConstruct.LOG.info("MPTEST: Alice tool {} damage {}", tool.getItem(), ToolStack.from(tool).getDamage());
      int broken = 0;
      for (int x = 0; x < 4; x++) {
        for (int y = 0; y < 3; y++) {
          if (alice.gameMode.destroyBlock(wall.offset(x, y, 0))) {
            broken++;
          }
        }
      }
      tool = alice.getMainHandItem();
      ToolStack ts = ToolStack.from(tool);
      TConstruct.LOG.info("MPTEST: Alice broke {} stone blocks: damage {} free upgrade slots {}", broken, ts.getDamage(), ts.getFreeSlots(SlotType.UPGRADE));
      alice.setGameMode(GameType.CREATIVE);
    });

    // ---- tool tank: add the tank modifier to the held tool of Alice and fill it, the client has to see the fluid on its copy of the stack
    at(235, () -> {
      ServerPlayer alice = player(server, "Alice");
      if (alice == null) {
        return;
      }
      ItemStack held = alice.getMainHandItem();
      ToolStack ts = ToolStack.from(held);
      ts.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct:tank"), 2);
      slimeknights.tconstruct.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER.setFluid(ts, new FluidStack(Fluids.WATER, 1500));
      ts.updateStack(held);
      ToolStack again = ToolStack.from(alice.getMainHandItem());
      TConstruct.LOG.info("MPTEST: Alice tool tank capacity {} fluid {} modifiers {}", slimeknights.tconstruct.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER.getCapacity(again),
        slimeknights.tconstruct.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER.getFluid(again), again.getModifierList());
    });

    // ---- fluid effects on a cow
    at(240, () -> {
      ServerPlayer alice = player(server, "Alice");
      if (alice == null) {
        return;
      }
      try {
        LivingEntity cow = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("cow")).create(level, EntitySpawnReason.COMMAND);
        cow.setPos(DevPlatform.ORIGIN.getX() + 30, DevPlatform.ORIGIN.getY() + 1, DevPlatform.ORIGIN.getZ() + 10);
        level.addFreshEntity(cow);
        var lava = FluidEffectManager.INSTANCE.find(Fluids.LAVA);
        float before = cow.getHealth();
        int used = lava == null ? -1 : lava.applyToEntity(new FluidStack(Fluids.LAVA, 1000), 1f, new FluidEffectContext.Entity(level, alice, alice, null, cow, cow), IFluidHandler.FluidAction.EXECUTE);
        TConstruct.LOG.info("MPTEST: lava on cow used {} health {} -> {} onFire {}", used, before, cow.getHealth(), cow.isOnFire());
        var water = FluidEffectManager.INSTANCE.find(Fluids.WATER);
        cow.setRemainingFireTicks(100);
        int wused = water == null ? -1 : water.applyToEntity(new FluidStack(Fluids.WATER, 1000), 1f, new FluidEffectContext.Entity(level, alice, alice, null, cow, cow), IFluidHandler.FluidAction.EXECUTE);
        TConstruct.LOG.info("MPTEST: water on burning cow used {} onFire {}", wused, cow.isOnFire());
      } catch (Throwable t) {
        TConstruct.LOG.error("MPTEST: fluid effect test failed", t);
      }
    });

    // ---- results after the slow processes had time (melting 4 ingots, casting an ingot, Bob's crafting)
    at(620, () -> {
      if (level.getBlockEntity(DevPlatform.MELTER) instanceof MelterBlockEntity m) {
        TConstruct.LOG.info("MPTEST: RESULT melter tank {} items {}", m.getTank().getFluid(), m.getItemHandler().getStackInSlot(0));
      }
      if (level.getBlockEntity(DevPlatform.CAST_BASIN) instanceof CastingBlockEntity basin) {
        TConstruct.LOG.info("MPTEST: RESULT basin input {} output {} tank {}", basin.getItem(0), basin.getItem(1), basin.getTank().getFluid());
      }
      if (level.getBlockEntity(DevPlatform.SMELTERY_BASE.offset(1, -1, 4)) instanceof CastingBlockEntity table) {
        TConstruct.LOG.info("MPTEST: RESULT casting table input {} output {} tank {}", table.getItem(0), table.getItem(1), table.getTank().getFluid());
      }
    });
    // ---- how many places of the world allow each island: sample biomes and compare with the biomes the structure accepts (shows what a biome mod like Terralith changes)
    at(670, () -> {
      var registries = level.registryAccess();
      var structures = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
      var generator = level.getChunkSource().getGenerator();
      var random = new java.util.Random(12345);
      for (String island : new String[] {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island"}) {
        var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island)));
        if (holder.isEmpty()) {
          continue;
        }
        var accepted = holder.get().value().biomes();
        int samples = 4000;
        int hits = 0;
        java.util.Map<String, Integer> biomeCounts = new java.util.TreeMap<>();
        for (int i = 0; i < samples; i++) {
          int x = random.nextInt(16000) - 8000;
          int z = random.nextInt(16000) - 8000;
          var biome = level.getBiome(new net.minecraft.core.BlockPos(x, 64, z));
          boolean ok = accepted.contains(biome);
          if (ok) {
            hits++;
          }
          if (biome.unwrapKey().isPresent()) {
            String ns = biome.unwrapKey().get().identifier().getNamespace();
            biomeCounts.merge(ns + (ok ? " accepted" : " rejected"), 1, Integer::sum);
            if (!ok && ns.equals("terralith")) {
              biomeCounts.merge("rejected " + biome.unwrapKey().get().identifier(), 1, Integer::sum);
            }
          }
        }
        TConstruct.LOG.info("MPTEST: island {} biome coverage {}/{} ({}%) accepted biome set {} namespaces seen {}", island, hits, samples, hits * 100 / samples, accepted.unwrap().left().map(k -> k.location().toString()).orElse("direct list of " + accepted.size()), biomeCounts);
      }
      var end = server.getLevel(net.minecraft.world.level.Level.END);
      var endHolder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource("end_slime_island")));
      if (end != null && endHolder.isPresent()) {
        var endFound = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(endHolder.get()), BlockPos.ZERO, 100, false);
        TConstruct.LOG.info("MPTEST: natural end_slime_island in the End nearest {}", endFound == null ? "none within 100 chunks" : endFound.getFirst());
      }
    });

    // ---- how many island structures really start in a region (61 x 61 chunks around the spawn)
    at(675, () -> {
      var registries = level.registryAccess();
      var structures = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
      java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
      var holders = new java.util.LinkedHashMap<String, net.minecraft.world.level.levelgen.structure.Structure>();
      for (String island : new String[] {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island"}) {
        structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island))).ifPresent(h -> holders.put(island, h.value()));
        counts.put(island, 0);
      }
      long started = System.currentTimeMillis();
      for (int cx = -30; cx <= 30; cx++) {
        for (int cz = -30; cz <= 30; cz++) {
          var chunk = level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS, true);
          for (var entry : holders.entrySet()) {
            var start = chunk.getStartForStructure(entry.getValue());
            if (start != null) {
              counts.merge(entry.getKey(), 1, Integer::sum);
            }
          }
        }
      }
      TConstruct.LOG.info("MPTEST: island structure starts in 61x61 chunks {} took {} ms", counts, System.currentTimeMillis() - started);
    });

    // ---- the /locate command, the way a player would look for an island
    at(677, () -> {
      var src = server.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER);
      for (String island : new String[] {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island"}) {
        try {
          server.getCommands().performPrefixedCommand(src, "locate structure tconstruct:" + island);
        } catch (RuntimeException e) {
          TConstruct.LOG.error("MPTEST: locate {} failed", island, e);
        }
      }
    });

    // ---- gadgets: fancy armor stand and item frame near the platform, the clients must see them
    at(630, () -> {
      BlockPos at = DevPlatform.ORIGIN.offset(36, 1, 14);
      var stand = slimeknights.tconstruct.gadgets.TinkerGadgets.armorStandEntity.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      stand.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
      slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType.BONE.onPlace(stand);
      boolean standAdded = level.addFreshEntity(stand);
      level.setBlockAndUpdate(at.offset(3, 0, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
      var frame = new slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity(level, at.offset(2, 0, 0), net.minecraft.core.Direction.WEST, slimeknights.tconstruct.gadgets.entity.FrameType.GOLD);
      frame.setItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND), false);
      boolean frameAdded = level.addFreshEntity(frame);
      TConstruct.LOG.info("MPTEST: gadgets spawned stand {} (added {}) frame {} (added {}) at {} chunk loaded {}", stand.getStandType(), standAdded, frame.getFrameType(), frameAdded, at, level.hasChunkAt(at));
    });
    at(690, () -> TConstruct.LOG.info("MPTEST: server gadget entities now: stand removed={} alive={} frame removed={} alive={}", gadgetsDbg(level, true), 0, gadgetsDbg(level, false), 0));
    at(215 + 30, () -> logInventory(server, "Bob inventory before the tinker station"));
    at(780, () -> {
      logInventory(server, "RESULT Bob inventory");
    });
  }

  private static String gadgetsDbg(net.minecraft.server.level.ServerLevel level, boolean stands) {
    var box = new net.minecraft.world.phys.AABB(DevPlatform.ORIGIN).inflate(200);
    int n = stands ? level.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.class, box).size() : level.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity.class, box).size();
    return String.valueOf(n);
  }

  private static void logInventory(MinecraftServer server, String label) {
    ServerPlayer bob = player(server, "Bob");
    if (bob == null) {
      return;
    }
    StringBuilder sb = new StringBuilder();
    for (ItemStack stack : bob.getInventory().getNonEquipmentItems()) {
      if (!stack.isEmpty()) {
        sb.append(stack.getCount()).append("x ").append(stack.getItem()).append(stack.getItem() instanceof IModifiable ? " " + ToolStack.from(stack).getMaterials().getList() : "").append("; ");
      }
    }
    TConstruct.LOG.info("MPTEST: {}: {}", label, sb);
  }

  private static void tick(MinecraftServer server) {
    ticks++;
    int online = server.getPlayerList().getPlayerCount();
    if (online >= 2 && bothJoinedAt < 0) {
      bothJoinedAt = ticks;
      TConstruct.LOG.info("MPTEST: both players connected");
      schedule(server);
    }
    if (bothJoinedAt >= 0) {
      int t = ticks - bothJoinedAt;
      if (t == 120) {
        ServerLevel level = server.overworld();
        BlockPos pb = DevPlatform.ORIGIN.offset(7, 1, DevPlatform.TABLE_ROW_Z);
        if (level.getBlockEntity(pb) instanceof PartBuilderBlockEntity be) {
          TConstruct.LOG.info("MPTEST: server part builder buttons {} material {}", be.getSortedButtons().size(), be.getMaterialRecipe() == null ? null : be.getMaterialRecipe().getMaterial().getId());
        }
      }
      Runnable step = STEPS.remove(t);
      if (step != null) {
        try {
          step.run();
        } catch (Throwable e) {
          TConstruct.LOG.error("MPTEST: server step at {} failed", t, e);
        }
      }
    }
    if (everJoined >= 2 && online == 0) {
      TConstruct.LOG.info("MPTEST: all players left, stopping server");
      server.halt(false);
    } else if (ticks > TIMEOUT_TICKS) {
      TConstruct.LOG.error("MPTEST: timeout (platform built {}, joined {}), stopping server", builtDone, everJoined);
      server.halt(false);
    }
  }
}
