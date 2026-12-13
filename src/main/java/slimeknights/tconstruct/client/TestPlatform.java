package slimeknights.tconstruct.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.DevPlatform;
import static slimeknights.tconstruct.common.DevPlatform.*;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dev test platform. A flat stone plate high above the test world with every station at a FIXED position,
 * so scenarios never have to search for blocks. Layout is documented in TESTPLATFORM.md (keep both in sync).
 * <p>
 * Select what runs with the file run/scenario.txt (one word). No file = the old full DevAutoTest run.
 * Scenarios: platform, fuelgui, smeltgui, melter, tanks, tables.
 * Screenshots land in run/screenshots (timestamp names); the log line 'screenshot #n scenario_name' gives the order, newest n files in time order
 */
final class TestPlatform {
  private static void build(Level level) {
    DevPlatform.build(level);
  }

  private TestPlatform() {}

  private static String scenario;
  private static boolean built;
  private static int shots;
  private static int t;
  /** Scheduled steps, tick (counted from the moment the player is in the world) -> action */
  private static final Map<Integer,Runnable> STEPS = new TreeMap<>();

  /** Returns the scenario from run/scenario.txt or null for the legacy full run */
  static String scenario() {
    if (scenario == null) {
      scenario = "";
      try {
        Path file = Path.of("scenario.txt");
        if (Files.exists(file)) {
          scenario = Files.readString(file).trim();
        }
      } catch (Exception e) {
        TConstruct.LOG.warn("AUTOTEST: could not read scenario.txt {}", e.toString());
      }
    }
    return scenario.isEmpty() ? null : scenario;
  }

  /** Called every client tick once the player is in the world. Returns after running the scenario step for this tick. */
  static void tick(Minecraft mc) {
    String name = scenario();
    t++;
    if (t == 1) {
      TConstruct.LOG.info("AUTOTEST: scenario '{}' started", name);
      // always start in the overworld, earlier scenarios may have left the player in another dimension
      if (!name.equals("tour") && !name.equals("blood") && !name.equals("islands") && !name.equals("tour3")) {
        at(1, m1 -> server(m1, (srv, p) -> {
          if (p.level() != srv.overworld()) {
            p.teleportTo(srv.overworld(), 2000.5, 152, 2005.5, java.util.Set.of(), 0, 0, true);
          }
        }));
      }
      if (Minecraft.getInstance().level != null) {
        java.util.Map<String,Integer> counts = new java.util.TreeMap<>();
        for (var entity : Minecraft.getInstance().level.entitiesForRendering()) {
          counts.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), 1, Integer::sum);
        }
        TConstruct.LOG.info("AUTOTEST: entities {}", counts);
      }
      server(mc, (srv, player) -> {
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        srv.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
        // hover on the platform spot first so the chunks load before anything is built
        player.teleportTo(ORIGIN.getX() + 24.5, ORIGIN.getY() + 1, ORIGIN.getZ() + 18.5);
      });
    }
    if (t == 50 && !built) {
      built = true;
      server(mc, (srv, player) -> build(player.level()));
    }
    if (t == 60) {
      schedule(name);
    }
    if (t > 60) {
      Runnable step = STEPS.remove(t - 60);
      if (step != null) {
        try {
          step.run();
        } catch (Throwable e) {
          TConstruct.LOG.error("AUTOTEST: step failed", e);
        }
      }
      if (STEPS.isEmpty()) {
        TConstruct.LOG.info("AUTOTEST: scenario done");
        mc.stop();
      }
    }
  }

  /* ---------------------------------------------------------------- build */

  /* ------------------------------------------------------------ scenarios */

  /** Fills STEPS with (tick after setup -> action) for the scenario */
  private static void schedule(String name) {
    switch (name) {
      case "promo" -> {
        // pictures for the mod page: GUI hidden (like F1), daylight, smeltery full of metal, slime islands with slimes
        at(1, mc -> {
          mc.getWindow().setFullscreen(true);
          if (!mc.gui.hud.isHidden()) {
            mc.gui.hud.toggle();
          }
          server(mc, (srv, p) -> {
            srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "time set day");
            srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "weather clear");
          });
        });
        // a smithy on natural ground (first dry land found around the world spawn), NOT on the test platform
        at(5, mc -> server(mc, (srv, p) -> {
          var level = srv.overworld();
          BlockPos found = null;
          // nearest plains biome, then the flattest dry grass spot in it (height difference over the whole footprint <= 1)
          BlockPos[] origins = {BlockPos.ZERO, new BlockPos(1500, 0, 0), new BlockPos(-1500, 0, 0), new BlockPos(0, 0, 1500), new BlockPos(0, 0, -1500), new BlockPos(1500, 0, 1500)};
          for (BlockPos origin : origins) {
          if (found != null) {
            break;
          }
          var plains = level.findClosestBiome3d(h -> h.is(net.minecraft.world.level.biome.Biomes.PLAINS), origin, 4000, 32, 64);
          TConstruct.LOG.info("AUTOTEST: promo plains search from {} -> {}", origin, plains == null ? "none" : plains.getFirst());
          if (plains != null) {
            BlockPos start = plains.getFirst();
            for (int r = 0; r <= 240 && found == null; r += 6) {
              for (int a = 0; a < 12 && found == null; a++) {
                int x = start.getX() + (int) Math.round(Math.cos(a * Math.PI / 6) * r);
                int z = start.getZ() + (int) Math.round(Math.sin(a * Math.PI / 6) * r);
                for (int cx = -1; cx <= 2; cx++) {
                  for (int cz = -1; cz <= 2; cz++) {
                    level.getChunk(((x >> 4) + cx), ((z >> 4) + cz), net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                  }
                }
                int min = Integer.MAX_VALUE;
                int max = Integer.MIN_VALUE;
                boolean ok = true;
                for (int dx = -4; dx <= 9 && ok; dx++) {
                  for (int dz = -4; dz <= 10 && ok; dz++) {
                    int hy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                    BlockPos g = new BlockPos(x + dx, hy - 1, z + dz);
                    if (!level.getBlockState(g).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || !level.getFluidState(g.above()).isEmpty()) {
                      ok = false;
                    }
                    min = Math.min(min, hy);
                    max = Math.max(max, hy);
                  }
                }
                if (ok && max - min <= 1 && max >= 60 && max <= 85 && level.getBiome(new BlockPos(x + 2, max, z + 2)).is(net.minecraft.world.level.biome.Biomes.PLAINS)) {
                  found = new BlockPos(x, max, z);
                }
              }
            }
          }
          }
          if (found == null) {
            found = new BlockPos(0, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, 0, 0), 0);
          }
          promoBase = found;
          buildPromoSmithy(level, found);
          p.getAbilities().flying = true;
          p.setNoGravity(true);
          p.teleportTo(level, found.getX() + 1.5, found.getY() + 6, found.getZ() - 4, java.util.Set.of(), 0, 0, true);
          promoFilled = false;
          TConstruct.LOG.info("AUTOTEST: promo smithy at {}", found);
        }));
        for (int k = 0; k < 14; k++) at(120 + k * 20, mc -> server(mc, (srv, p) -> {
          if (promoFilled) {
            return;
          }
          var level = srv.overworld();
          if (level.getBlockEntity(promoBase.offset(1, 0, -1)) instanceof slimeknights.tconstruct.smeltery.block.entity.tank.ISmelteryTankHandler h) {
            var tank = h.getTank();
            var exec = slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
            int a = tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenIron.get(), 9000), exec);
            int b = tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenGold.get(), 5000), exec);
            int c = tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenCopper.get(), 5000), exec);
            if (a > 0) {
              promoFilled = true;
            }
            TConstruct.LOG.info("AUTOTEST: promo filled iron {} gold {} copper {} capacity {} structure {}", a, b, c, tank.getCapacity(),
              level.getBlockEntity(promoBase.offset(1, 0, -1)) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity sbe ? (sbe.getStructureResult() == null ? "null" : sbe.getStructureResult().isSuccess() + " at " + sbe.getStructureResult().getPos() + " " + sbe.getStructureResult().getMessage().getString()) : "?");
          }
          DevPlatform.fill(level, promoBase.offset(2, 0, 4), TinkerFluids.moltenIron.get(), 90);
        }));
        at(360, mc -> hoverAbs(mc, promoBase.getX() + 1.5, promoBase.getY() + 6.0, promoBase.getZ() - 4.0, promoBase.offset(1, 0, 1)));
        at(430, mc -> shot(mc, "smithy_front"));
        at(440, mc -> hoverAbs(mc, promoBase.getX() + 6.0, promoBase.getY() + 2.6, promoBase.getZ() + 8.0, promoBase.offset(1, 0, 3)));
        at(480, mc -> shot(mc, "smithy_casting"));
        // hero shot: player with a Tinkers pickaxe in front of the smithy, camera in front of the player
        at(490, mc -> server(mc, (srv, p) -> {
          p.getAbilities().flying = false;
          p.setNoGravity(false);
          p.getInventory().setItem(0, slimeknights.tconstruct.common.MpTools.testPickaxe());
          p.getInventory().setSelectedSlot(0);
          p.teleportTo(promoBase.getX() + 1.5, promoBase.getY(), promoBase.getZ() - 2.5);
          p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(promoBase.getX() + 1.5, promoBase.getY() + 1.6, promoBase.getZ() - 30));
        }));
        at(495, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        at(530, mc -> shot(mc, "smithy_hero"));
        at(535, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        promoIsland("earth_slime_island", 560, 4.5, 2.2);
        promoIsland("sky_slime_island", 1100, 5.5, 2.2);
      }
      case "platform" -> {
        // overview of every station
        at(20, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(40, mc -> shot(mc, "smeltery"));
        at(50, mc -> stand(mc, 20.5, 0.5, MELTER));
        at(70, mc -> shot(mc, "melter"));
        at(80, mc -> stand(mc, 29.5, 0.5, CAST_TABLE));
        at(100, mc -> shot(mc, "casting"));
        at(110, mc -> stand(mc, 11.5, TANK_ROW_Z + 5.5, ORIGIN.offset(11, 1, TANK_ROW_Z)));
        at(130, mc -> shot(mc, "tanks"));
        at(140, mc -> stand(mc, 7.5, TABLE_ROW_Z + 4.5, ORIGIN.offset(7, 1, TABLE_ROW_Z)));
        at(160, mc -> shot(mc, "tables"));
      }
      case "fuelgui" -> {
        // smeltery GUI with the fuel tank refilled so the fuel column has something to show
        at(10, mc -> server(mc, (srv, p) -> refuelSmeltery(p.level())));
        at(30, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(50, mc -> use(mc, SMELTERY_CONTROLLER));
        at(70, mc -> mouseAway(mc));
        at(80, mc -> shot(mc, "gui"));
        at(85, mc -> logSmeltery(mc));
      }
      case "fluidgui" -> {
        // smeltery GUI with molten metal already inside, to check that fluids are drawn in the tank
        at(10, mc -> server(mc, (srv, p) -> {
          refuelSmeltery(p.level());
          if (p.level().getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.tank.ISmelteryTankHandler h) {
            var tank = h.getTank();
            var exec = slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
            tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenIron.get(), 3000), exec);
            tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenGold.get(), 1800), exec);
            tank.fill(new slimeknights.neo.neoforge.fluids.FluidStack(TinkerFluids.moltenCopper.get(), 1800), exec);
          }
        }));
        at(30, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(50, mc -> use(mc, SMELTERY_CONTROLLER));
        at(70, mc -> mouseAway(mc));
        at(80, mc -> shot(mc, "gui"));
      }
      case "smeltgui" -> {
        // smeltery with metals inside
        at(10, mc -> server(mc, (srv, p) -> refuelSmeltery(p.level())));
        at(20, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity h) {
            var inv = h.getMeltingInventory();
            inv.insertItem(0, new ItemStack(Items.RAW_IRON), false);
            inv.insertItem(1, new ItemStack(Items.RAW_COPPER), false);
            inv.insertItem(2, new ItemStack(Items.GOLD_ORE), false);
          }
        }));
        at(30, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(50, mc -> use(mc, SMELTERY_CONTROLLER));
        at(70, mc -> mouseAway(mc));
        at(80, mc -> shot(mc, "gui"));
        at(85, mc -> server(mc, (srv, p) -> p.getInventory().clearContent()));
        at(90, mc -> {
          var menu = mc.player.containerMenu;
          TConstruct.LOG.info("AUTOTEST: before click slot2 {} carried {}", menu.getSlot(2).getItem(), menu.getCarried());
          mc.gameMode.handleContainerInput(menu.containerId, 2, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
        });
        at(100, mc -> {
          var menu = mc.player.containerMenu;
          TConstruct.LOG.info("AUTOTEST: after click slot2 {} carried {}", menu.getSlot(2).getItem(), menu.getCarried());
          shot(mc, "picked");
          int target = -1;
          for (int i = 20; i < menu.slots.size(); i++) { if (menu.getSlot(i).getItem().isEmpty()) { target = i; break; } }
          TConstruct.LOG.info("AUTOTEST: placing into slot {}", target);
          mc.gameMode.handleContainerInput(menu.containerId, target, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
        });
        at(105, mc -> {
          var menu = mc.player.containerMenu;
          TConstruct.LOG.info("AUTOTEST: after place carried {} ; shift click slot3 {}", menu.getCarried(), menu.getSlot(3).getItem());
          mc.gameMode.handleContainerInput(menu.containerId, 3, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
        });
        at(110, mc -> {
          var menu = mc.player.containerMenu;
          int n = 0;
          for (var e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(6))) { if (e instanceof net.minecraft.world.entity.item.ItemEntity ie) { n++; TConstruct.LOG.info("AUTOTEST: dropped item entity {}", ie.getItem()); } }
          TConstruct.LOG.info("AUTOTEST: after shift slot3 {} carried {} item entities {}", menu.getSlot(3).getItem(), menu.getCarried(), n);
        });
        at(500, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity h) {
            var inv = h.getMeltingInventory();
            for (int i = 0; i < 3; i++) {
              TConstruct.LOG.info("AUTOTEST: melt slot {} stack {} heat {}", i, inv.getStackInSlot(i), inv.getModule(i).getCurrentTime() + "/" + inv.getModule(i).getRequiredTime());
            }
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, TConstruct.getResource("smeltery/melting/metal/gold/ore_singular"));
            TConstruct.LOG.info("AUTOTEST: gold ore recipe {} ; tag c:ores/gold holds gold_ore {} ; ores/iron {}", srv.getRecipeManager().byKey(key).isPresent(),
              new ItemStack(Items.GOLD_ORE).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.parse("c:ores/gold"))),
              new ItemStack(Items.IRON_ORE).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.parse("c:ores/iron"))));
            TConstruct.LOG.info("AUTOTEST: tank {} temp {}", h.getTank().getFluids(), h.getFuelModule().getTemperature());
          }
        }));
      }
      case "melter" -> {
        at(10, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(MELTER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity m) {
            m.getItemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false);
          }
        }));
        at(30, mc -> stand(mc, 20.5, 0.5, MELTER));
        at(50, mc -> use(mc, MELTER));
        at(70, mc -> mouseAway(mc));
        at(80, mc -> shot(mc, "gui"));
      }
      case "tanks" -> {
        // one close-up per tank, x = 4,7,10,13,16,19
        for (int i = 0; i < 6; i++) {
          final int x = 4 + 3 * i;
          at(10 + i * 20, mc -> stand(mc, x + 0.5, TANK_ROW_Z + 3.0, ORIGIN.offset(x, 1, TANK_ROW_Z)));
          at(18 + i * 20, mc -> shot(mc, "tank_x" + x));
        }
      }
      case "islands" -> {
        // natural slime islands of the world: locate, teleport next to them and take pictures
        String[] names = {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island"};
        for (int i = 0; i < names.length; i++) {
          final String islandName = names[i];
          final int base = 5 + i * 400;
          at(base, mc -> server(mc, (srv, p) -> {
            var level = p.level();
            var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(islandName)));
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false);
            BlockPos center = found.getFirst();
            for (int cx = -4; cx <= 4; cx++) {
              for (int cz = -4; cz <= 4; cz++) {
                level.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
              }
            }
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ());
            // sky islands float 60+ blocks above the ground: search the highest block of our blocks near the center
            int islandY = top;
            for (int y = level.getMaxY() - 1; y > top; y--) {
              boolean ours = false;
              for (int dx = -20; dx <= 20 && !ours; dx += 2) {
                for (int dz = -20; dz <= 20 && !ours; dz += 2) {
                  ours = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(center.getX() + dx, y, center.getZ() + dz)).getBlock()).getNamespace().equals("tconstruct");
                }
              }
              if (ours) {
                islandY = y;
                break;
              }
            }
            TConstruct.LOG.info("AUTOTEST: island {} at {} surface {} island top {}", islandName, center, top, islandY);
            p.setNoGravity(true);
            p.getAbilities().flying = true;
            p.teleportTo(level, center.getX() - 28, islandY + 12, center.getZ() - 28, java.util.Set.of(), 0, 0, true);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(center.getX(), islandY - 2, center.getZ()));
          }));
          at(base + 300, mc -> shot(mc, "island_" + islandName));
        }
      }
      case "tour" -> {
        // close ups of the islands and of the nether ores and geodes
        // search far away, in chunks this world never generated, so the generation is the natural one
        final int far = 40000 + (int) (System.currentTimeMillis() % 1000) * 160;
        String[] names = {"earth_slime_island", "sky_slime_island", "ocean_skyslime_island"};
        for (int i = 0; i < names.length; i++) {
          final String islandName = names[i];
          final int base = 5 + i * 400;
          at(base, mc -> server(mc, (srv, p) -> {
            var level = srv.overworld();
            var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(islandName)));
            BlockPos center = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), new BlockPos(far, 0, far), 100, false).getFirst();
            for (int cx = -4; cx <= 4; cx++) {
              for (int cz = -4; cz <= 4; cz++) {
                level.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
              }
            }
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ());
            int islandY = top;
            for (int y = level.getMaxY() - 1; y > top; y--) {
              boolean ours = false;
              for (int dx = -20; dx <= 20 && !ours; dx += 2) {
                for (int dz = -20; dz <= 20 && !ours; dz += 2) {
                  ours = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(center.getX() + dx, y, center.getZ() + dz)).getBlock()).getNamespace().equals("tconstruct");
                }
              }
              if (ours) {
                islandY = y;
                break;
              }
            }
            int ourBlocks = 0;
            for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = level.getMinY(); y < level.getMaxY(); y++) {
              if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(center.getX() + dx, y, center.getZ() + dz)).getBlock()).getNamespace().equals("tconstruct")) ourBlocks++;
            }
            TConstruct.LOG.info("AUTOTEST: natural {} at {} topY {} tconstruct blocks {}", islandName, center, islandY, ourBlocks);
            p.getAbilities().flying = true;
            p.teleportTo(level, center.getX() - 12, islandY + 6, center.getZ() - 12, java.util.Set.of(), 0, 0, true);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(center.getX(), islandY - 1, center.getZ()));
          }));
          at(base + 300, mc -> shot(mc, "close_" + islandName));
        }
        // nether: exposed cobalt ore and ichor geode
        String[] targets = {"cobalt", "ichor_geode", "ichor_cluster"};
        for (int i = 0; i < targets.length; i++) {
          final String target = targets[i];
          final int base = 1300 + i * 400;
          at(base, mc -> server(mc, (srv, p) -> {
            var nether = srv.getLevel(net.minecraft.world.level.Level.NETHER);
            net.minecraft.world.level.block.Block wanted = switch (target) {
              case "cobalt" -> slimeknights.tconstruct.world.TinkerWorld.cobaltOre.get();
              case "ichor_geode" -> slimeknights.tconstruct.world.TinkerWorld.ichorGeode.getBlock();
              default -> slimeknights.tconstruct.world.TinkerWorld.ichorGeode.getBud(slimeknights.tconstruct.common.registration.GeodeItemObject.BudSize.CLUSTER);
            };
            BlockPos hit = null;
            BlockPos stand = null;
            search:
            for (int cx = -8; cx <= 8; cx++) {
              for (int cz = -8; cz <= 8; cz++) {
                var chunk = nether.getChunk((far >> 7) + cx, (far >> 7) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                for (int x = 0; x < 16; x++) {
                  for (int z = 0; z < 16; z++) {
                    for (int y = 40; y < 120; y++) {
                      BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                      if (chunk.getBlockState(pos).getBlock() != wanted) {
                        continue;
                      }
                      for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        BlockPos a = pos.relative(d, 3);
                        if (nether.isEmptyBlock(a) && nether.isEmptyBlock(a.above()) && nether.isEmptyBlock(pos.relative(d, 1)) && nether.isEmptyBlock(pos.relative(d, 2))) {
                          hit = pos;
                          stand = a;
                          break search;
                        }
                      }
                    }
                  }
                }
              }
            }
            TConstruct.LOG.info("AUTOTEST: nether {} at {} stand {}", target, hit, stand);
            if (hit != null) {
              p.getAbilities().flying = true;
              p.teleportTo(nether, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
              p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(hit));
            }
          }));
          at(base + 200, mc -> shot(mc, "nether_" + target));
        }
      }
      case "tour3" -> {
        // geodes (placed with the feature), nether blood island, end slime island, then the armor with wings
        String[] geodes = {"earth_geode", "sky_geode"};
        for (int i = 0; i < geodes.length; i++) {
          final String geode = geodes[i];
          final int base = 5 + i * 300;
          at(base, mc -> server(mc, (srv, p) -> visitGeode(srv, p, srv.overworld(), geode)));
          at(base + 200, mc -> shot(mc, "overworld_" + geode));
        }
        String[] dims = {"blood_island", "end_slime_island"};
        for (int i = 0; i < dims.length; i++) {
          final String island = dims[i];
          final boolean end = island.startsWith("end");
          final int base = 700 + i * 500;
          at(base, mc -> server(mc, (srv, p) -> {
            var level = srv.getLevel(end ? net.minecraft.world.level.Level.END : net.minecraft.world.level.Level.NETHER);
            var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island)));
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false);
            BlockPos center = found != null ? found.getFirst() : new BlockPos(0, 80, 0);
            for (int cx = -5; cx <= 5; cx++) {
              for (int cz = -5; cz <= 5; cz++) {
                level.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
              }
            }
            if (found == null) {
              srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "execute in " + (end ? "minecraft:the_end" : "minecraft:the_nether") + " run place structure tconstruct:" + island + " 0 " + (end ? 70 : 100) + " 0");
            }
            int top = 0;
            for (int y = level.getMaxY() - 1; y > level.getMinY(); y--) {
              boolean ours = false;
              for (int dx = -20; dx <= 20 && !ours; dx += 2) {
                for (int dz = -20; dz <= 20 && !ours; dz += 2) {
                  ours = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(center.getX() + dx, y, center.getZ() + dz)).getBlock()).getNamespace().equals("tconstruct");
                }
              }
              if (ours) {
                top = y;
                break;
              }
            }
            TConstruct.LOG.info("AUTOTEST: {} found {} center {} top {}", island, found != null, center, top);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 100000, 0, false, false));
            p.getAbilities().flying = true;
            p.teleportTo(level, center.getX() - 25, top + 12, center.getZ() - 25, java.util.Set.of(), 0, 0, true);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(center.getX(), 28, center.getZ()));
          }));
          at(base + 300, mc -> shot(mc, island));
          at(base + 450, mc -> { TConstruct.LOG.info("AUTOTEST: {} client dimension {} pos {} chunk loaded {}", island, mc.level.dimension().identifier(), mc.player.blockPosition(), mc.level.hasChunkAt(mc.player.blockPosition())); shot(mc, island + "_later"); });
        }
        at(1700, mc -> server(mc, (srv, p) -> {
          p.teleportTo(srv.overworld(), 2000.5, 152, 2005.5, java.util.Set.of(), 180, 0, true);
          var bone = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.bone);
          var slime = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.skyslime);
          var mats = slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(bone, slime);
          var build = (java.util.function.Function<net.minecraft.world.item.Item, ItemStack>) item -> slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials((slimeknights.tconstruct.library.tools.item.IModifiable) item, mats);
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, build.apply(slimeknights.tconstruct.tools.TinkerTools.slimesuit.get(net.minecraft.world.item.equipment.ArmorType.HELMET)));
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, build.apply(slimeknights.tconstruct.tools.TinkerTools.slimesuit.get(net.minecraft.world.item.equipment.ArmorType.LEGGINGS)));
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, build.apply(slimeknights.tconstruct.tools.TinkerTools.slimesuit.get(net.minecraft.world.item.equipment.ArmorType.BOOTS)));
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, build.apply(slimeknights.tconstruct.tools.TinkerTools.slimeWings.get()));
        }));
        at(1720, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        at(1760, mc -> shot(mc, "slime_wings_back"));
        at(1765, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        at(1800, mc -> shot(mc, "slime_wings_front"));
      }
      case "blood" -> {
        String[] dims = {"blood_island"};
        for (int i = 0; i < dims.length; i++) {
          final String island = dims[i];
          final boolean end = island.startsWith("end");
          final int base = 5;
          at(base, mc -> server(mc, (srv, p) -> {
            var level = srv.getLevel(end ? net.minecraft.world.level.Level.END : net.minecraft.world.level.Level.NETHER);
            var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(island)));
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), new BlockPos(2500, 0, 2500), 100, false);
            BlockPos center = found != null ? found.getFirst() : new BlockPos(0, 80, 0);
            for (int cx = -5; cx <= 5; cx++) {
              for (int cz = -5; cz <= 5; cz++) {
                level.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
              }
            }
            if (found == null) {
              srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "execute in " + (end ? "minecraft:the_end" : "minecraft:the_nether") + " run place structure tconstruct:" + island + " 0 " + (end ? 70 : 100) + " 0");
            }
            int top = 0;
            for (int y = level.getMaxY() - 1; y > level.getMinY(); y--) {
              boolean ours = false;
              for (int dx = -20; dx <= 20 && !ours; dx += 2) {
                for (int dz = -20; dz <= 20 && !ours; dz += 2) {
                  ours = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(center.getX() + dx, y, center.getZ() + dz)).getBlock()).getNamespace().equals("tconstruct");
                }
              }
              if (ours) {
                top = y;
                break;
              }
            }
            TConstruct.LOG.info("AUTOTEST: {} found {} center {} top {}", island, found != null, center, top);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 100000, 0, false, false));
            p.getAbilities().flying = true;
            BlockPos cam = null;
            outer:
            for (int r = 14; r <= 40 && cam == null; r += 4) {
              for (int dy = 6; dy <= 24; dy += 3) {
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                  BlockPos c2 = new BlockPos(center.getX() + d.getStepX() * r, 30 + dy, center.getZ() + d.getStepZ() * r);
                  boolean free = true;
                  for (int a = -1; a <= 1 && free; a++) {
                    for (int b = -1; b <= 1 && free; b++) {
                      for (int h = 0; h <= 2 && free; h++) {
                        free = level.isEmptyBlock(c2.offset(a, h, b));
                      }
                    }
                  }
                  if (free) {
                    cam = c2;
                    break outer;
                  }
                }
              }
            }
            TConstruct.LOG.info("AUTOTEST: blood camera {} island {}", cam, center);
            if (cam != null) {
              p.teleportTo(level, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
              p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(center.getX(), 30, center.getZ()));
            }
          }));
          at(base + 300, mc -> shot(mc, island));
        }
      }
      case "bookpages" -> {
        // a few pages of every book, spread over the book
        var types = slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.values();
        int[][] pages = {{3, 15, 25, 34}, {2, 6, 10, 14}, {2, 8, 14, 22}, {2, 8, 16, 24}, {2, 10, 20, 30}, {20, 100, 150, 200}};
        int tick = 10;
        for (int b = 0; b < types.length; b++) {
          final var type = types[b];
          final int tOpen = tick;
          at(tOpen, mc -> {
            ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get());
            mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
            slimeknights.tconstruct.library.client.book.TinkerBook.getBook(type).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          });
          tick += 60;
          for (int page : pages[b]) {
            final int pg = page;
            final String label = type.name().toLowerCase() + "_p" + pg;
            at(tick, mc -> {
              if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
                int count = bs.book.getFullPageCount(bs.advancementCache);
                bs.openPage(Math.min(pg, count - 1));
              }
            });
            at(tick + 25, mc -> shot(mc, label));
            tick += 35;
          }
        }
      }
      case "structurepage" -> {
        at(10, mc -> {
          ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.mightySmelting.get());
          mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          slimeknights.tconstruct.library.client.book.TinkerBook.getBook(slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.MIGHTY_SMELTING).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
        });
        for (int i = 0; i < 5; i++) {
          final int page = 7 + i;
          at(60 + i * 40, mc -> {
            if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
              bs.openPage(page);
            }
          });
          at(80 + i * 40, mc -> shot(mc, "struct_p" + page));
        }
      }
      case "bookclick" -> {
        // real mouse position over the Tools tile of the index, tooltip + click
        at(10, mc -> {
          ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get());
          mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          slimeknights.tconstruct.library.client.book.TinkerBook.getBook(slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.MATERIALS_AND_YOU).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
        });
        at(120, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            bs.nextPage();
          }
        });
        at(140, mc -> warpTo(mc, 106, 1));
        at(160, mc -> shot(mc, "hover"));
        at(165, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            double x = (mc.mouseHandler.getScaledXPos(mc.getWindow()) * mc.getWindow().getGuiScale()), y = (mc.mouseHandler.getScaledYPos(mc.getWindow()) * mc.getWindow().getGuiScale());
            long h = mc.getWindow().handle();
            mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
            mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 0);
            TConstruct.LOG.info("AUTOTEST: real click sent mouse {} {} screen {}", x, y, mc.gui.screen());
          }
        });
        at(190, mc -> shot(mc, "after"));
      }
      case "casttest" -> {
        at(10, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
            c.setItem(0, new ItemStack(slimeknights.tconstruct.tools.TinkerToolParts.pickHead.get()));
          }
        }));
        at(10, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
            c.setItem(1, ItemStack.EMPTY);
            c.setItem(0, new ItemStack(slimeknights.tconstruct.smeltery.TinkerSmeltery.ingotCast.get()));
            p.level().sendBlockUpdated(CAST_TABLE, p.level().getBlockState(CAST_TABLE), p.level().getBlockState(CAST_TABLE), 3);
          }
        }));
        // the server fills the table bit by bit like a faucet and tells the clients through the normal update
        for (int i = 1; i <= 9; i++) {
          final int amount = i * 10;
          at(14 + i, mc -> server(mc, (srv, p) -> {
            if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
              c.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 10), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
              c.onContentsChanged();
            }
          }));
        }
        for (int t = 25; t < 100; t += 3) {
          final int tt = t;
          at(t, mc -> {
            if (mc.level.getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
              TConstruct.LOG.info("AUTOTEST: client t={} fluid {} cooling {} timer {} output {} input {}", tt, c.getTank().getFluid().getAmount(), c.getCoolingTime(), c.getTimer(), c.getRecipeOutput(), c.getItem(0));
            }
          });
        }
        at(5, mc -> server(mc, (srv, p) -> {
          p.getAbilities().flying = true;
          p.teleportTo(CAST_TABLE.getX() + 0.5, CAST_TABLE.getY() + 2.6, CAST_TABLE.getZ() + 0.5);
          p.setYRot(180);
          p.setXRot(90);
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.setYRot(180); mc.player.setXRot(90); } });
        for (int t = 26; t < 110; t += 4) {
          final int tt = t;
          at(t, mc -> {
            if (mc.level.getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
              TConstruct.LOG.info("AUTOTEST: client casting t={} timer {} cooling {} fluid {} out {}", tt, c.getTimer(), c.getCoolingTime(), c.getTank().getFluid().getAmount(), c.getRecipeOutput());
            }
          });
        }
        at(28, mc -> shot(mc, "cast1"));
        at(46, mc -> shot(mc, "cast2"));
        at(64, mc -> shot(mc, "cast3"));
      }
      case "slimetest" -> {
        // swimming in slime fluid and bouncing on sky slime
        at(10, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(40, 0, 40);
          for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (int dy = 1; dy <= 3; dy++) {
              lvl.setBlockAndUpdate(base.offset(dx, dy, dz), slimeknights.tconstruct.fluids.TinkerFluids.earthSlime.get().defaultFluidState().createLegacyBlock());
            }
            lvl.setBlockAndUpdate(base.offset(dx + 8, 0, dz), slimeknights.tconstruct.world.TinkerWorld.slime.get(slimeknights.tconstruct.shared.block.SlimeType.SKY).defaultBlockState());
            lvl.setBlockAndUpdate(base.offset(dx + 16, 0, dz), net.minecraft.world.level.block.Blocks.SLIME_BLOCK.defaultBlockState());
          }
          p.teleportTo(base.getX() + 0.5, base.getY() + 2, base.getZ() + 0.5);
        }));
        at(30, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: in slime: inWater {} swimming {} eyeInWater {} y {}", p.isInWater(), p.isSwimming(), p.isUnderWater(), p.getY())));
        at(40, mc -> server(mc, (srv, p) -> {
          BlockPos b = ORIGIN.offset(48, 8, 40);
          p.getAbilities().flying = false;
          p.setNoGravity(false);
          p.onUpdateAbilities();
          p.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        }));
        for (int t = 50; t < 130; t += 4) {
          final int tt = t;
          at(t, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: fall t={} y={} vy={}", tt, p.getY(), p.getDeltaMovement().y)));
        }
      }
      case "tabclick" -> {
        at(10, mc -> stand(mc, 7.5, TABLE_ROW_Z + 2.5, ORIGIN.offset(7, 1, TABLE_ROW_Z)));
        at(30, mc -> use(mc, ORIGIN.offset(7, 1, TABLE_ROW_Z)));
        at(60, mc -> {
          TConstruct.LOG.info("AUTOTEST: tab screen {}", mc.gui.screen());
          if (mc.gui.screen() instanceof slimeknights.tconstruct.tables.client.inventory.BaseTabbedScreen<?, ?> bs) {
            var w = mc.getWindow();
            float sc = w.getGuiScale();
            // second tab: strip starts at cornerX + 4, each tab is about 26 wide
            double gx = bs.cornerX + 4 + 26 + 10, gy = bs.cornerY - 12;
            org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(w.handle(), (float) (gx * sc), (float) (gy * sc));
            TConstruct.LOG.info("AUTOTEST: warp to gui {} {}", gx, gy);
          }
        });
        at(80, mc -> {
          long h = mc.getWindow().handle();
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 0);
        });
        at(110, mc -> { TConstruct.LOG.info("AUTOTEST: tab screen after {}", mc.gui.screen()); shot(mc, "tab"); });
      }
      case "bookflow" -> {
        // the way a player does it: open, click the next arrow, click the Tools icon, all with real mouse input
        at(10, mc -> {
          ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get());
          mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        at(100, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            try {
              var f = slimeknights.mantle.client.screen.book.BookScreen.class.getDeclaredField("nextArrow");
              f.setAccessible(true);
              var arrow = (net.minecraft.client.gui.components.AbstractWidget) f.get(bs);
              var w = mc.getWindow();
              float sc = w.getGuiScale();
              org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(w.handle(), (arrow.getX() + arrow.getWidth() / 2f) * sc, (arrow.getY() + arrow.getHeight() / 2f) * sc);
              TConstruct.LOG.info("AUTOTEST: warp to arrow {} {} visible {}", arrow.getX(), arrow.getY(), arrow.isVisible());
            } catch (Exception e) { TConstruct.LOG.error("AUTOTEST: reflect failed", e); }
          } else {
            TConstruct.LOG.info("AUTOTEST: no book screen {}", mc.gui.screen());
          }
        });
        at(115, mc -> {
          long h = mc.getWindow().handle();
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 0);
        });
        at(130, mc -> { TConstruct.LOG.info("AUTOTEST: page after arrow {}", ((slimeknights.mantle.client.screen.book.BookScreen) mc.gui.screen()).getPage_()); warpTo(mc, 106, 1); });
        at(145, mc -> shot(mc, "flow_hover"));
        at(150, mc -> {
          long h = mc.getWindow().handle();
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 0);
        });
        at(170, mc -> { TConstruct.LOG.info("AUTOTEST: page after icon {}", ((slimeknights.mantle.client.screen.book.BookScreen) mc.gui.screen()).getPage_()); shot(mc, "flow_after"); });
      }
      case "creativelag" -> {
        at(10, mc -> {
          final Thread render = Thread.currentThread();
          final java.util.Map<String, Integer> counts = new java.util.HashMap<>();
          final long[] start = {System.nanoTime()};
          Thread sampler = new Thread(() -> {
            try {
              for (int i = 0; i < 400; i++) {
                Thread.sleep(10);
                StackTraceElement[] st = render.getStackTrace();
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (StackTraceElement e : st) {
                  String c = e.getClassName();
                  if (c.startsWith("slimeknights") || c.contains("CreativeModeTab") || c.contains("CreativeModeInventory")) {
                    String key = c + "." + e.getMethodName() + ":" + e.getLineNumber();
                    if (seen.add(key)) counts.merge(key, 1, Integer::sum);
                  }
                }
              }
            } catch (InterruptedException ignored) {}
            counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25).forEach(en -> TConstruct.LOG.info("AUTOTEST: sample {} {}", en.getValue(), en.getKey()));
          });
          sampler.setDaemon(true);
          sampler.start();
          long t0 = System.nanoTime();
          mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true));
          TConstruct.LOG.info("AUTOTEST: creative setScreen took {} ms", (System.nanoTime() - t0) / 1000000);
        });
        for (int t = 11; t < 40; t += 2) {
          final int tt = t;
          at(t, mc -> TConstruct.LOG.info("AUTOTEST: creative tick {} at {} ms", tt, System.currentTimeMillis() % 100000));
        }
        at(60, mc -> shot(mc, "creative"));
      }
      case "castitems" -> {
        net.minecraft.world.item.Item[] casts = {
          slimeknights.tconstruct.smeltery.TinkerSmeltery.pickHeadCast.get(),
          slimeknights.tconstruct.smeltery.TinkerSmeltery.smallBladeCast.get(),
          slimeknights.tconstruct.smeltery.TinkerSmeltery.toolHandleCast.get(),
          slimeknights.tconstruct.smeltery.TinkerSmeltery.ingotCast.get(),
          slimeknights.tconstruct.smeltery.TinkerSmeltery.gearCast.get(),
          slimeknights.tconstruct.smeltery.TinkerSmeltery.broadAxeHeadCast.get(),
        };
        at(5, mc -> server(mc, (srv, p) -> {
          p.getAbilities().flying = true;
          p.teleportTo(CAST_TABLE.getX() + 0.5, CAST_TABLE.getY() + 2.6, CAST_TABLE.getZ() + 0.5);
          p.setYRot(180);
          p.setXRot(90);
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.setYRot(180); mc.player.setXRot(90); } });
        for (int i = 0; i < casts.length; i++) {
          final net.minecraft.world.item.Item cast = casts[i];
          final int idx = i;
          at(15 + i * 25, mc -> server(mc, (srv, p) -> {
            if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
              c.setItem(0, new ItemStack(cast));
              p.level().sendBlockUpdated(CAST_TABLE, p.level().getBlockState(CAST_TABLE), p.level().getBlockState(CAST_TABLE), 3);
            }
          }));
          at(30 + i * 25, mc -> shot(mc, "cast_" + idx));
        }
      }
      case "partorient" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          p.getAbilities().flying = true;
          p.teleportTo(CAST_TABLE.getX() + 0.5, CAST_TABLE.getY() + 2.6, CAST_TABLE.getZ() + 0.5);
          p.setYRot(180);
          p.setXRot(90);
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.setYRot(180); mc.player.setXRot(90); } });
        // cast only, then the finished part in the output slot
        at(15, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
            c.setItem(0, new ItemStack(slimeknights.tconstruct.smeltery.TinkerSmeltery.toolHandleCast.get()));
            c.setItem(1, ItemStack.EMPTY);
            p.level().sendBlockUpdated(CAST_TABLE, p.level().getBlockState(CAST_TABLE), p.level().getBlockState(CAST_TABLE), 3);
          }
        }));
        at(30, mc -> shot(mc, "handle_cast"));
        at(40, mc -> server(mc, (srv, p) -> {
          if (p.level().getBlockEntity(CAST_TABLE) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
            c.setItem(0, ItemStack.EMPTY);
            c.setItem(1, slimeknights.tconstruct.tools.TinkerToolParts.toolHandle.get().withMaterialForDisplay(slimeknights.tconstruct.tools.data.material.MaterialIds.iron));
            p.level().sendBlockUpdated(CAST_TABLE, p.level().getBlockState(CAST_TABLE), p.level().getBlockState(CAST_TABLE), 3);
          }
        }));
        at(55, mc -> shot(mc, "handle_part"));
      }
      case "gadgets" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          p.getInventory().clearContent();
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.slimeBoots.get(slimeknights.tconstruct.shared.block.SlimeType.SKY)));
          p.getInventory().setItem(0, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.slimeSling.get(slimeknights.tconstruct.shared.block.SlimeType.EARTH)));
          p.getInventory().setItem(1, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.slimeBoots.get(slimeknights.tconstruct.shared.block.SlimeType.ICHOR)));
          p.getInventory().setItem(2, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.slimeSling.get(slimeknights.tconstruct.shared.block.SlimeType.ENDER)));
          p.getAbilities().flying = false;
          p.setNoGravity(false);
          p.onUpdateAbilities();
          p.teleportTo(ORIGIN.getX() + 40.5, ORIGIN.getY() + 14, ORIGIN.getZ() + 20.5);
          p.setYRot(0);
          p.setXRot(25);
        }));
        for (int t = 8; t < 120; t += 4) {
          final int tt = t;
          at(t, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: boots t={} y={} vy={} onGround {}", tt, p.getY(), p.getDeltaMovement().y, p.onGround())));
        }
        at(100, mc -> shot(mc, "gadgets"));
      }
      case "gadgetsfull" -> {
        // builds every gadget in a row on a stone strip and takes pictures
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 60);
          // floor and back wall
          for (int dx = -2; dx <= 22; dx++) for (int dz = -4; dz <= 4; dz++) lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
          for (int dx = -2; dx <= 22; dx++) for (int dy = 1; dy <= 4; dy++) {
            lvl.setBlockAndUpdate(base.offset(dx, dy, -4), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
            for (int dz = -3; dz <= 4; dz++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          }
          int x = 0;
          // punji and cakes
          lvl.setBlockAndUpdate(base.offset(x++, 1, 0), slimeknights.tconstruct.gadgets.TinkerGadgets.punji.get().defaultBlockState());
          for (var cakeBlock : slimeknights.tconstruct.gadgets.TinkerGadgets.cake.values()) {
            lvl.setBlockAndUpdate(base.offset(x++, 1, 0), cakeBlock.defaultBlockState());
          }
          lvl.setBlockAndUpdate(base.offset(x++, 1, 0), slimeknights.tconstruct.gadgets.TinkerGadgets.magmaCake.get().defaultBlockState());
          // armor stands
          for (var type : slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType.values()) {
            var stand = slimeknights.tconstruct.gadgets.TinkerGadgets.armorStandEntity.get().create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            stand.setPos(base.getX() + x++ + 0.5, base.getY() + 1, base.getZ() + 0.5);
            type.onPlace(stand);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            lvl.addFreshEntity(stand);
          }
          // item frames on the back wall
          int fx = 0;
          for (var type : slimeknights.tconstruct.gadgets.entity.FrameType.values()) {
            BlockPos at = base.offset(fx, 2, -3);
            var frame = new slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity(lvl, at, net.minecraft.core.Direction.SOUTH, type);
            frame.setItem(new ItemStack(Items.DIAMOND_SWORD), false);
            lvl.addFreshEntity(frame);
            TConstruct.LOG.info("AUTOTEST: frame {} added at {}", type, at);
            fx += 2;
          }
          p.getAbilities().flying = true;
          p.getInventory().clearContent();
          p.getInventory().setItem(0, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.glowBall.get(), 8));
          p.getInventory().setItem(1, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.efln.get(), 2));
          p.getInventory().setItem(2, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.quartzShuriken.get(), 8));
          p.getInventory().setItem(3, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.flintShuriken.get(), 8));
          p.teleportTo(base.getX() + 6.5, base.getY() + 2, base.getZ() + 6.5);
          p.setYRot(180);
          p.setXRot(10);
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.setYRot(180); mc.player.setXRot(10); } });
        at(40, mc -> shot(mc, "row"));
        at(45, mc -> server(mc, (srv, p) -> {
          // use the throwables
          for (int slot = 0; slot < 4; slot++) {
            p.getInventory().setSelectedSlot(slot);
            var stack = p.getInventory().getItem(slot);
            var res = stack.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            TConstruct.LOG.info("AUTOTEST: used {} -> {}", stack.getItem(), res);
          }
          TConstruct.LOG.info("AUTOTEST: projectiles near {}", p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, p.getBoundingBox().inflate(10)).size());
        }));
        at(60, mc -> shot(mc, "throw"));
        at(100, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: projectiles later {}", p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, p.getBoundingBox().inflate(40)).size())));
      }
      case "fuels" -> {
        at(10, mc -> {
          for (var fuel : slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.getAll()) {
            TConstruct.LOG.info("AUTOTEST: fuel {} duration {} temp {} rate {}", fuel.getId(), fuel.getDuration(), fuel.getTemperature(), fuel.getRate());
          }
          var lava = slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.findFuel(net.minecraft.world.level.material.Fluids.LAVA);
          TConstruct.LOG.info("AUTOTEST: lava fuel duration {} temp {}", lava.getDuration(), lava.getTemperature());
        });
      }
      case "dispensers" -> {
        // 26.4 data driven dispense behaviors: fire a dispenser per item with a redstone block and log what appears
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 130);
          net.minecraft.world.item.Item[] items = {
            slimeknights.tconstruct.tools.TinkerTools.arrow.get(), slimeknights.tconstruct.tools.TinkerTools.shuriken.get(), slimeknights.tconstruct.tools.TinkerTools.throwingAxe.get(),
            slimeknights.tconstruct.gadgets.TinkerGadgets.armorStand.get(slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType.BONE),
            slimeknights.tconstruct.gadgets.TinkerGadgets.glowBall.get(), slimeknights.tconstruct.gadgets.TinkerGadgets.efln.get(),
            slimeknights.tconstruct.gadgets.TinkerGadgets.quartzShuriken.get(), slimeknights.tconstruct.gadgets.TinkerGadgets.flintShuriken.get(),
            slimeknights.tconstruct.smeltery.TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).asItem(),
            slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.asItem()
          };
          for (int i = 0; i < items.length; i++) {
            BlockPos d = base.offset(0, 1, i * 4);
            for (int dx = -1; dx <= 6; dx++) for (int dz = -1; dz <= 1; dz++) {
              lvl.setBlockAndUpdate(d.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
              for (int dy = 0; dy <= 3; dy++) lvl.setBlockAndUpdate(d.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            lvl.setBlockAndUpdate(d, net.minecraft.world.level.block.Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.EAST));
            if (lvl.getBlockEntity(d) instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity be) {
              ItemStack st = items[i] instanceof slimeknights.tconstruct.library.tools.item.IModifiable mod
                ? slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemRandomMaterials(mod, net.minecraft.util.RandomSource.create(1))
                : new ItemStack(items[i]);
              st.setCount(4);
              be.setItem(0, st);
            }
            lvl.setBlockAndUpdate(d.north(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
          }
          TConstruct.LOG.info("AUTOTEST: dispensers built, {} items", items.length);
          p.getAbilities().flying = true;
          p.teleportTo(base.getX() - 6.5, base.getY() + 8, base.getZ() + 18.5);
          p.setYRot(-90);
          p.setXRot(35);
        }));
        for (int chk : new int[] {11, 40}) at(chk, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 1, 130);
          for (int i = 0; i < 10; i++) {
            BlockPos d = base.offset(0, 0, i * 4);
            int left = lvl.getBlockEntity(d) instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity be ? be.getItem(0).getCount() : -1;
            var box = new net.minecraft.world.phys.AABB(d).inflate(12, 6, 2);
            var ents = lvl.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box, e -> !(e instanceof net.minecraft.world.entity.player.Player) && !(e instanceof net.minecraft.world.entity.animal.cow.Cow));
            StringBuilder sb = new StringBuilder();
            for (var e : ents) sb.append(e instanceof net.minecraft.world.entity.item.ItemEntity ie ? "item(" + ie.getItem().getItem().builtInRegistryHolder().key().identifier() + "@" + (int) (ie.getX() - d.getX()) + "," + (int) (ie.getZ() - d.getZ()) + ")" : e.getType().builtInRegistryHolder().key().identifier().toString()).append(" ");
            StringBuilder bl = new StringBuilder();
            for (int dx = 1; dx <= 6; dx++) { var st = lvl.getBlockState(d.offset(dx, 0, 0)); if (!st.isAir()) bl.append(dx).append(':').append(st.getBlock().builtInRegistryHolder().key().identifier()).append(' '); }
            TConstruct.LOG.info("AUTOTEST: dispenser #{} stack left {} entities [{}] blocks [{}]", i, left, sb, bl);
          }
        }));
        at(50, mc -> shot(mc, "dispensers"));
      }
      case "impact" -> {
        // throw each projectile at a cow and log what the hit did
        net.minecraft.world.item.Item[] items = {
          slimeknights.tconstruct.gadgets.TinkerGadgets.glowBall.get(), slimeknights.tconstruct.gadgets.TinkerGadgets.efln.get(),
          slimeknights.tconstruct.gadgets.TinkerGadgets.quartzShuriken.get(), slimeknights.tconstruct.gadgets.TinkerGadgets.flintShuriken.get(),
          slimeknights.tconstruct.tools.TinkerTools.shuriken.get(), slimeknights.tconstruct.tools.TinkerTools.throwingAxe.get()
        };
        for (int i = 0; i < items.length; i++) {
          final int idx = i;
          final int start = 5 + i * 60;
          at(start, mc -> server(mc, (srv, p) -> {
            var lvl = (net.minecraft.server.level.ServerLevel) p.level();
            BlockPos base = ORIGIN.offset(60, 0, 190 + idx * 12);
            for (var e : lvl.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(base).inflate(10), e -> !(e instanceof net.minecraft.world.entity.player.Player))) e.discard();
            for (int dx = -2; dx <= 9; dx++) for (int dz = -3; dz <= 3; dz++) {
              lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
              for (int dy = 1; dy <= 4; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            var cow = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            cow.setPos(base.getX() + 3.5, base.getY() + 1, base.getZ() + 0.5);
            cow.setNoAi(true);
            cow.setCustomName(net.minecraft.network.chat.Component.literal("target"));
            lvl.addFreshEntity(cow);
            p.getAbilities().flying = false;
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(lvl, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, java.util.Set.of(), -90, 14, true);
            ItemStack st = items[idx] instanceof slimeknights.tconstruct.library.tools.item.IModifiable mod
              ? slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemRandomMaterials(mod, net.minecraft.util.RandomSource.create(1))
              : new ItemStack(items[idx], 4);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st);
          }));
          at(start + 20, mc -> server(mc, (srv, p) -> {
            var st = p.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(ORIGIN.getX() + 63.5, ORIGIN.getY() + 2.1, ORIGIN.getZ() + 190.5 + idx * 12));
            TConstruct.LOG.info("AUTOTEST: holding {}", st);
            var res = st.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            // modifiable tools throw on release
            if (p.isUsingItem()) {
              st.releaseUsing(p.level(), p, st.getUseDuration(p) - 40);
              p.stopUsingItem();
            }
            TConstruct.LOG.info("AUTOTEST: threw {} -> {} held after {} cooldown {}", items[idx], res.getClass().getSimpleName(), p.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND), p.getCooldowns().isOnCooldown(st));
          }));
          at(start + 55, mc -> server(mc, (srv, p) -> {
            var lvl = p.level();
            BlockPos base = ORIGIN.offset(60, 0, 190 + idx * 12);
            var cows = lvl.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, new net.minecraft.world.phys.AABB(base).inflate(10), c -> c.hasCustomName());
            int holes = 0, glow = 0;
            for (int dx = -2; dx <= 9; dx++) for (int dz = -3; dz <= 3; dz++) {
              if (lvl.getBlockState(base.offset(dx, 0, dz)).isAir()) holes++;
              for (int dy = 1; dy <= 4; dy++) if (lvl.getBlockState(base.offset(dx, dy, dz)).is(slimeknights.tconstruct.shared.TinkerCommons.glow.get())) glow++;
            }
            TConstruct.LOG.info("AUTOTEST: impact {} cow health {} holes {} glow {}", items[idx], cows.isEmpty() ? -1 : cows.get(0).getHealth(), holes, glow);
          }));
        }
      }
      case "wings" -> {
        // slime wings: rendering and real gliding
        at(5, mc -> server(mc, (srv, p) -> {
          var bone = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.bone);
          var slime = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.skyslime);
          var mats = slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(slime, bone);
          p.getInventory().clearContent();
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, ItemStack.EMPTY);
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, ItemStack.EMPTY);
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(slimeknights.tconstruct.tools.TinkerTools.slimeWings.get(), mats));
          p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
          p.teleportTo(srv.overworld(), ORIGIN.getX() + 10.5, ORIGIN.getY() + 4, ORIGIN.getZ() + 8.5, java.util.Set.of(), 180, 0, true);
        }));
        at(30, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        at(60, mc -> shot(mc, "wings_standing"));
        at(70, mc -> server(mc, (srv, p) -> p.teleportTo(srv.overworld(), ORIGIN.getX() + 10.5, ORIGIN.getY() + 80, ORIGIN.getZ() + 8.5, java.util.Set.of(), 180, 20, true)));
        at(80, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: start gliding {}", p.tryToStartFallFlying())));
        at(100, mc -> {
          TConstruct.LOG.info("AUTOTEST: client gliding {} vy {}", mc.player.isFallFlying(), mc.player.getDeltaMovement().y);
          shot(mc, "wings_gliding");
        });
        at(110, mc -> server(mc, (srv, p) -> {
          TConstruct.LOG.info("AUTOTEST: server gliding {} y {}", p.isFallFlying(), p.getY());
          p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
          p.getAbilities().flying = true;
          p.onUpdateAbilities();
        }));
      }
      case "gadgetlogic" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 80);
          for (int dx = -3; dx <= 8; dx++) for (int dz = -3; dz <= 3; dz++) {
            lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (int dy = 1; dy <= 3; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          }
          p.getAbilities().flying = false;
          p.getAbilities().invulnerable = false;
          p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
          p.setHealth(20);
          p.getInventory().clearContent();
          // cake
          lvl.setBlockAndUpdate(base.offset(0, 1, 0), slimeknights.tconstruct.gadgets.TinkerGadgets.cake.get(slimeknights.tconstruct.world.block.FoliageType.EARTH).defaultBlockState());
          p.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 2.5);
          var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base.offset(0, 1, 0)), net.minecraft.core.Direction.UP, base.offset(0, 1, 0), false);
          var res = lvl.getBlockState(base.offset(0, 1, 0)).useWithoutItem(lvl, p, hit);
          TConstruct.LOG.info("AUTOTEST: ate cake {} effects {} server has bouncy attribute {} value {}", res, p.getActiveEffects(), p.getAttributes().hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY), p.getAttributes().hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY) ? p.getAttributeValue(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY) : -1);
          mc.execute(() -> TConstruct.LOG.info("AUTOTEST: client player has bouncy {}", mc.player.getAttributes().hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY)));
          // piggyback pack on a cow
          p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.piggyBackpack.get(), 2));
          var cow = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          cow.setPos(base.getX() + 5.5, base.getY() + 1, base.getZ() + 0.5);
          lvl.addFreshEntity(cow);
          var cow2 = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          cow2.setPos(base.getX() + 5.5, base.getY() + 1, base.getZ() + 1.5);
          lvl.addFreshEntity(cow2);
          var cow3 = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          cow3.setPos(base.getX() + 5.5, base.getY() + 1, base.getZ() + 2.5);
          lvl.addFreshEntity(cow3);
          slimeknights.tconstruct.gadgets.item.PiggyBackPackItem.useWornBackpack(p, cow2);
          slimeknights.tconstruct.gadgets.item.PiggyBackPackItem.useWornBackpack(p, cow3);
          var carry = slimeknights.tconstruct.gadgets.item.PiggyBackPackItem.useWornBackpack(p, cow);
          TConstruct.LOG.info("AUTOTEST: piggyback {} passengers {} cow vehicle {}", carry, p.getPassengers().size(), cow.getVehicle());
          // punji
          lvl.setBlockAndUpdate(base.offset(3, 1, 0), slimeknights.tconstruct.gadgets.TinkerGadgets.punji.get().defaultBlockState());
        }));
        at(30, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 80);
          int chain = 0; net.minecraft.world.entity.Entity top = p; while (top.isVehicle()) { top = top.getPassengers().get(0); chain++; }
          TConstruct.LOG.info("AUTOTEST: piggyback chain length after 30 ticks {} (pack stack {})", chain, p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getCount());
          p.stopRiding();
          p.ejectPassengers();
          p.setHealth(20);
          var cowless = p.getPassengers().size();
          // stand in the punji
          p.teleportTo(base.getX() + 3.5, base.getY() + 1, base.getZ() + 0.5);
          TConstruct.LOG.info("AUTOTEST: before punji health {} passengers {}", p.getHealth(), cowless);
        }));
        for (int t = 40; t < 70; t += 5) {
          at(t, mc -> server(mc, (srv, p) -> p.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(0.05, 0, 0.0))));
        }
        at(75, mc -> server(mc, (srv, p) -> { p.invulnerableTime = 0; p.hurt(p.damageSources().cactus(), 2f); TConstruct.LOG.info("AUTOTEST: direct hurt health {} invulnerable {} mode {}", p.getHealth(), p.isInvulnerable(), p.gameMode()); }));
        at(85, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 80);
          // armor stand and item frame placed through the items like a player does
          for (var item : new net.minecraft.world.item.Item[] {slimeknights.tconstruct.gadgets.TinkerGadgets.armorStand.get(slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType.BONE), slimeknights.tconstruct.gadgets.TinkerGadgets.itemFrame.get(slimeknights.tconstruct.gadgets.entity.FrameType.GOLD)}) {
            ItemStack st = new ItemStack(item);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st);
            BlockPos target = item instanceof slimeknights.tconstruct.gadgets.item.FancyItemFrameItem ? base.offset(-3, 1, 1) : base.offset(6, 0, 2);
            if (item instanceof slimeknights.tconstruct.gadgets.item.FancyItemFrameItem) {
              lvl.setBlockAndUpdate(target, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(target), item instanceof slimeknights.tconstruct.gadgets.item.FancyItemFrameItem ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.UP, target, false);
            var res = st.useOn(new net.minecraft.world.item.context.UseOnContext(lvl, p, net.minecraft.world.InteractionHand.MAIN_HAND, st, hit));
            TConstruct.LOG.info("AUTOTEST: placed {} -> {}", item, res);
          }
          TConstruct.LOG.info("AUTOTEST: stands {} frames {}", lvl.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.class, p.getBoundingBox().inflate(20)).size(), lvl.getEntitiesOfClass(slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity.class, p.getBoundingBox().inflate(20)).size());
        }));
        at(90, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: after punji health {} state {}", p.getHealth(), p.level().getBlockState(ORIGIN.offset(63, 1, 80)))));
      }
      case "tabswitch" -> {
        // three adjacent tables, real mouse click on the second tab, the mouse must stay where it is
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          lvl.setBlock(ORIGIN.offset(20, 1, TABLE_ROW_Z), slimeknights.tconstruct.tables.TinkerTables.craftingStation.get().defaultBlockState(), 3);
          lvl.setBlock(ORIGIN.offset(21, 1, TABLE_ROW_Z), slimeknights.tconstruct.tables.TinkerTables.tinkerStation.get().defaultBlockState(), 3);
          lvl.setBlock(ORIGIN.offset(22, 1, TABLE_ROW_Z), slimeknights.tconstruct.tables.TinkerTables.partBuilder.get().defaultBlockState(), 3);
        }));
        at(10, mc -> stand(mc, 20.5, TABLE_ROW_Z + 2.5, ORIGIN.offset(20, 1, TABLE_ROW_Z)));
        at(30, mc -> use(mc, ORIGIN.offset(20, 1, TABLE_ROW_Z)));
        at(60, mc -> {
          TConstruct.LOG.info("AUTOTEST: tab screen {}", mc.gui.screen());
          shot(mc, "crafting_station");
          if (mc.gui.screen() instanceof slimeknights.tconstruct.tables.client.inventory.BaseTabbedScreen<?, ?> bs) {
            var w = mc.getWindow();
            float sc = w.getGuiScale();
            double gx = bs.cornerX + 4 + 26 + 10, gy = bs.cornerY - 12;
            org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(w.handle(), (float) (gx * sc), (float) (gy * sc));
            TConstruct.LOG.info("AUTOTEST: warp to tab {} {} gui, pixels {} {}", gx, gy, gx * sc, gy * sc);
          }
        });
        at(80, mc -> {
          TConstruct.LOG.info("AUTOTEST: mouse before click {} {}", (mc.mouseHandler.getScaledXPos(mc.getWindow()) * mc.getWindow().getGuiScale()), (mc.mouseHandler.getScaledYPos(mc.getWindow()) * mc.getWindow().getGuiScale()));
          long h = mc.getWindow().handle();
          mc.mouseHandler.onButton(h, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
        });
        at(84, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
        at(130, mc -> {
          TConstruct.LOG.info("AUTOTEST: tab screen after {} mouse {} {}", mc.gui.screen(), (mc.mouseHandler.getScaledXPos(mc.getWindow()) * mc.getWindow().getGuiScale()), (mc.mouseHandler.getScaledYPos(mc.getWindow()) * mc.getWindow().getGuiScale()));
          shot(mc, "after_tab");
        });
      }
      case "armorparts" -> {
        // one armor piece at a time, third person front view, to find which one draws the magenta boxes
        at(5, mc -> {
          mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
          stand(mc, 10.0, 10.0, ORIGIN.offset(10, 4, 8));
        });
        net.minecraft.world.item.equipment.ArmorType[] types = {net.minecraft.world.item.equipment.ArmorType.HELMET, net.minecraft.world.item.equipment.ArmorType.CHESTPLATE, net.minecraft.world.item.equipment.ArmorType.LEGGINGS, net.minecraft.world.item.equipment.ArmorType.BOOTS};
        net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
          final int idx = i;
          at(10 + i * 20, mc -> server(mc, (srv, p) -> {
            var bone = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.bone);
            var slime = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.earthslime);
            var mats = slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(bone, slime);
            for (var slot : slots) {
              p.setItemSlot(slot, ItemStack.EMPTY);
            }
            p.setItemSlot(slots[idx], slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(slimeknights.tconstruct.tools.TinkerTools.slimesuit.get(types[idx]), mats));
          }));
          at(20 + i * 20, mc -> shot(mc, "part_" + idx));
        }
      }
      case "cannon" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 100);
          for (int dx = -3; dx <= 3; dx++) for (int dz = -8; dz <= 3; dz++) {
            lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (int dy = 1; dy <= 3; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          }
          BlockPos cannonPos = base.offset(0, 1, 0);
          lvl.setBlockAndUpdate(cannonPos, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedFluidCannon.get().defaultBlockState());
          net.minecraft.core.Direction face = lvl.getBlockState(cannonPos).getValue(net.minecraft.world.level.block.DirectionalBlock.FACING);
          TConstruct.LOG.info("AUTOTEST: cannon faces {}", face);
          var cow = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          cow.setPos(cannonPos.getX() + 0.5 + face.getStepX() * 4, cannonPos.getY(), cannonPos.getZ() + 0.5 + face.getStepZ() * 4);
          cow.setNoAi(true);
          cow.setCustomName(net.minecraft.network.chat.Component.literal("target"));
          lvl.addFreshEntity(cow);
          if (lvl.getBlockEntity(cannonPos) instanceof slimeknights.tconstruct.smeltery.block.entity.FluidCannonBlockEntity c) {
            c.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            TConstruct.LOG.info("AUTOTEST: cannon tank {} state {}", c.getTank().getFluid(), lvl.getBlockState(cannonPos));
          } else {
            TConstruct.LOG.info("AUTOTEST: no cannon BE {}", lvl.getBlockEntity(cannonPos));
          }
          p.getAbilities().flying = true;
          p.teleportTo(base.getX() + 4.5, base.getY() + 2, base.getZ() - 2.5);
          p.setYRot(90);
          p.setXRot(10);
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.setYRot(90); mc.player.setXRot(10); } });
        at(20, mc -> server(mc, (srv, p) -> {
          var lvl = (net.minecraft.server.level.ServerLevel) p.level();
          BlockPos cannonPos = ORIGIN.offset(60, 1, 100);
          if (lvl.getBlockEntity(cannonPos) instanceof slimeknights.tconstruct.smeltery.block.entity.FluidCannonBlockEntity c) {
            c.shoot(lvl.getBlockState(cannonPos), lvl, lvl.getRandom());
            TConstruct.LOG.info("AUTOTEST: shot, tank now {}", c.getTank().getFluid());
          }
        }));
        at(26, mc -> shot(mc, "cannon_fire"));
        for (int t = 21; t <= 30; t++) {
          at(t, mc -> server(mc, (srv, p) -> {
            for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(60), x -> x instanceof net.minecraft.world.entity.projectile.Projectile)) {
              TConstruct.LOG.info("AUTOTEST: projectile {} at {} motion {} removed {}", e.getType(), e.position(), e.getDeltaMovement(), e.isRemoved());
            }
          }));
        }
        for (int t = 32; t <= 60; t += 6) {
          at(t, mc -> server(mc, (srv, p) -> {
            var cows = p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, p.getBoundingBox().inflate(60), c -> c.hasCustomName());
            var shots = p.level().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(60), e -> e instanceof net.minecraft.world.entity.projectile.Projectile);
            for (var c : cows) { TConstruct.LOG.info("AUTOTEST: cow at {} health {} fire {} projectiles {}", c.blockPosition(), c.getHealth(), c.isOnFire(), shots.size()); }
          }));
        }
      }
      case "spawntest" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 120);
          lvl.setBlockAndUpdate(base, slimeknights.tconstruct.world.TinkerWorld.slimeGrass.get(slimeknights.tconstruct.world.block.DirtType.SKY).get(slimeknights.tconstruct.world.block.FoliageType.SKY).defaultBlockState());
          lvl.setBlockAndUpdate(base.offset(3, 0, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
          srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
          var sky = slimeknights.tconstruct.world.TinkerWorld.skySlimeEntity.get();
          var ender = slimeknights.tconstruct.world.TinkerWorld.enderSlimeEntity.get();
          var rnd = lvl.getRandom();
          TConstruct.LOG.info("AUTOTEST: sky slime may spawn on sky grass {} on stone {}", net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(sky, (net.minecraft.server.level.ServerLevel) lvl, net.minecraft.world.entity.EntitySpawnReason.NATURAL, base.above(), rnd), net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(sky, (net.minecraft.server.level.ServerLevel) lvl, net.minecraft.world.entity.EntitySpawnReason.NATURAL, base.offset(3, 1, 0), rnd));
          TConstruct.LOG.info("AUTOTEST: spawn tag has grass {}", lvl.getBlockState(base).is(slimeknights.tconstruct.common.TinkerTags.Blocks.SKY_SLIME_SPAWN));
        }));
      }
      case "basintest" -> {
        BlockPos basin = slimeknights.tconstruct.common.DevPlatform.CAST_BASIN;
        at(5, mc -> server(mc, (srv, p) -> {
          p.getAbilities().flying = true;
          p.teleportTo(basin.getX() + 1.6, basin.getY() + 2.2, basin.getZ() + 1.8);
          p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(basin).add(0, 0.2, 0));
          p.level().setBlockAndUpdate(basin, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          p.level().setBlockAndUpdate(basin, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedBasin.get().defaultBlockState());
        }));
        at(8, mc -> { if (mc.player != null) { mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(basin).add(0, 0.2, 0)); } });
        for (int i = 1; i <= 9; i++) {
          at(14 + i, mc -> server(mc, (srv, p) -> {
            if (p.level().getBlockEntity(basin) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) {
              c.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 90), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
              c.onContentsChanged();
            }
          }));
        }
        for (int t = 26; t < 140; t += 12) {
          final int tt = t;
          at(t, mc -> { if (mc.level.getBlockEntity(basin) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity c) { TConstruct.LOG.info("AUTOTEST: basin t={} fluid {}/{} cooling {} timer {} recipeOut {} slot0 {} slot1 {}", tt, c.getTank().getFluid().getAmount(), c.getTank().getCapacity(), c.getCoolingTime(), c.getTimer(), c.getRecipeOutput(), c.getItem(0), c.getItem(1)); } });
        }
        at(30, mc -> shot(mc, "basin1"));
        at(70, mc -> shot(mc, "basin2"));
        at(110, mc -> shot(mc, "basin3"));
        at(135, mc -> shot(mc, "basin4"));
      }
      case "endertree" -> {
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = (net.minecraft.server.level.ServerLevel) p.level();
          BlockPos at = new BlockPos(2300, 220, 2300);
          for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) {
            lvl.getChunk((at.getX() + dx) >> 4, (at.getZ() + dz) >> 4);
            for (int dy = 0; dy <= 60; dy++) lvl.setBlock(at.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            lvl.setBlock(at.offset(dx, -1, dz), slimeknights.tconstruct.world.TinkerWorld.slimeDirt.get(slimeknights.tconstruct.world.block.DirtType.ENDER).defaultBlockState(), 2);
          }
          var types = slimeknights.tconstruct.world.block.FoliageType.values();
          for (var type : new slimeknights.tconstruct.world.block.FoliageType[] {slimeknights.tconstruct.world.block.FoliageType.EARTH, slimeknights.tconstruct.world.block.FoliageType.SKY, slimeknights.tconstruct.world.block.FoliageType.ENDER}) {
            var grower = new slimeknights.tconstruct.world.worldgen.trees.SlimeTree(type).getTreeGrower();
            var state = slimeknights.tconstruct.world.TinkerWorld.slimeSapling.get(type).defaultBlockState();
            boolean grown = false;
            for (int attempt = 0; attempt < 8 && !grown; attempt++) {
              lvl.setBlock(at, state, 3);
              grown = grower.growTree(lvl, lvl.getChunkSource().getGenerator(), at, state, lvl.getRandom());
            }
            int logs = 0, leaves = 0, maxY = 0;
            for (int dy = 0; dy < 60; dy++) for (int dx = -15; dx <= 15; dx++) for (int dz = -15; dz <= 15; dz++) {
              var st = lvl.getBlockState(at.offset(dx, dy, dz));
              if (st.is(slimeknights.tconstruct.common.TinkerTags.Blocks.SLIMY_LOGS)) { logs++; maxY = Math.max(maxY, dy); }
              else if (st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) { leaves++; maxY = Math.max(maxY, dy); }
            }
            TConstruct.LOG.info("AUTOTEST: tree {} grown {} logs {} leaves {} height {}", type, grown, logs, leaves, maxY);
            // clear for the next
            for (int dy = 0; dy <= 60; dy++) for (int dx = -15; dx <= 15; dx++) for (int dz = -15; dz <= 15; dz++) lvl.setBlock(at.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
          }
          // the feature itself on ender soil
          var feature = lvl.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.FEATURE, TConstruct.getResource("ender_slime_tree")));
          boolean placed = feature.value().place(lvl, lvl.getChunkSource().getGenerator(), lvl.getRandom(), at);
          int logs = 0;
          for (int dy = 0; dy < 60; dy++) for (int dx = -15; dx <= 15; dx++) for (int dz = -15; dz <= 15; dz++) if (lvl.getBlockState(at.offset(dx, dy, dz)).is(slimeknights.tconstruct.common.TinkerTags.Blocks.SLIMY_LOGS)) logs++;
          TConstruct.LOG.info("AUTOTEST: ender_slime_tree feature on ender soil placed {} logs {}", placed, logs);
        }));
      }
      case "vanillaclick" -> {
        // synthetic click check: a dirt block in hotbar slot 1, clicked in the vanilla inventory screen and in the smeltery screen
        at(10, mc -> server(mc, (srv, p) -> {
          p.getInventory().clearContent();
          p.getInventory().setItem(0, new ItemStack(Items.DIRT));
        }));
        at(30, mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        at(40, mc -> clickSlot(mc, -1));
        at(43, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 1));
        at(45, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
        at(48, mc -> TConstruct.LOG.info("AUTOTEST: vanilla inventory click -> carried {}", mc.player.containerMenu.getCarried()));
        at(52, mc -> clickSlot(mc, -1));
        at(55, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 1));
        at(57, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
        at(60, mc -> TConstruct.LOG.info("AUTOTEST: vanilla inventory put back -> carried {}", mc.player.containerMenu.getCarried()));
        at(66, mc -> mc.gui.setScreen(null));
        at(75, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(90, mc -> use(mc, SMELTERY_CONTROLLER));
        at(108, mc -> clickSlot(mc, -1));
        at(111, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 1));
        at(113, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
        at(116, mc -> TConstruct.LOG.info("AUTOTEST: smeltery screen hotbar click -> carried {}", mc.player.containerMenu.getCarried()));
        at(120, mc -> clickSlot(mc, -1));
        at(123, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 1));
        at(125, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
        at(128, mc -> TConstruct.LOG.info("AUTOTEST: smeltery screen put back -> carried {}", mc.player.containerMenu.getCarried()));
      }
      case "sidechest" -> {
        // crafting station with a filled vanilla chest next to it, and a part builder with a barrel: both have to show up as side inventory
        BlockPos station = ORIGIN.offset(2, 1, -3);
        BlockPos builder = ORIGIN.offset(-2, 1, -3);
        at(10, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          lvl.setBlockAndUpdate(station, slimeknights.tconstruct.tables.TinkerTables.craftingStation.get().defaultBlockState());
          lvl.setBlockAndUpdate(station.east(), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
          if (lvl.getBlockEntity(station.east()) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            for (int i = 0; i < 27; i++) chest.setItem(i, new ItemStack(i % 3 == 0 ? Items.RAW_IRON : i % 3 == 1 ? Items.COBBLESTONE : Items.OAK_LOG, 1 + i));
          }
          lvl.setBlockAndUpdate(builder, slimeknights.tconstruct.tables.TinkerTables.partBuilder.get().defaultBlockState());
          lvl.setBlockAndUpdate(builder.west(), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState());
          if (lvl.getBlockEntity(builder.west()) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.OAK_PLANKS, 32));
            barrel.setItem(4, new ItemStack(Items.FLINT, 5));
          }
        }));
        at(30, mc -> stand(mc, 2.5, -0.5, station));
        at(50, mc -> use(mc, station));
        at(70, mc -> { shot(mc, "sidechest"); sideCheck(mc, "chest"); });
        at(80, mc -> {
          // scroll the side inventory down, the slots have to follow
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.MultiModuleScreen<?> multi) {
            multi.mouseScrolled(multi.cornerX - 40, multi.cornerY + 40, 0, -3);
          }
        });
        at(90, mc -> { shot(mc, "sidechest_scrolled"); sideCheck(mc, "chest scrolled"); mc.gui.setScreen(null); });
        at(100, mc -> stand(mc, -1.5, -0.5, builder));
        at(115, mc -> use(mc, builder));
        at(135, mc -> { shot(mc, "sidebarrel"); sideCheck(mc, "barrel"); mc.gui.setScreen(null); });
      }
      case "smeltclick" -> {
        // real mouse: take a raw ore out of the smeltery slot, hold it, put it into the inventory, then put it back into the smeltery
        at(10, mc -> server(mc, (srv, p) -> {
          p.getInventory().clearContent();
          if (p.level().getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity h) {
            var inv = h.getMeltingInventory();
            for (int i = 0; i < 4; i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            inv.insertItem(0, new ItemStack(Items.RAW_IRON), false);
            inv.insertItem(1, new ItemStack(Items.RAW_COPPER), false);
          }
        }));
        at(30, mc -> stand(mc, 5.5, -0.5, SMELTERY_CONTROLLER.offset(0, 0, 3)));
        at(50, mc -> use(mc, SMELTERY_CONTROLLER));
        at(70, mc -> {
          shot(mc, "smeltclick_open");
          // every slot widget has to sit on its slot, otherwise items are drawn off their slots and clicks miss
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.MultiModuleScreen<?> multi) {
            int total = 0, wrong = 0;
            for (var widget : slimeknights.mantle.client.screen.MultiModuleScreen.slotWidgets(multi)) {
              total++;
              if (widget.getX() != multi.cornerX + widget.slot().x - 1 || widget.getY() != multi.cornerY + widget.slot().y - 1) {
                wrong++;
                if (wrong <= 5) TConstruct.LOG.info("AUTOTEST: widget off its slot: slot {} widget ({},{}) slot drawn at ({},{})", widget.slot().index, widget.getX(), widget.getY(), multi.cornerX + widget.slot().x - 1, multi.cornerY + widget.slot().y - 1);
              }
            }
            TConstruct.LOG.info("AUTOTEST: slot widgets {} off their slot {}", total, wrong);
          }
        });
        // clicks go straight to the screen at the slot's drawn position: take ore from melting slot 0, put it in hotbar slot 1, take it again, put it in melting slot 2
        String[] names = {"take the ore from the smeltery slot", "put it in hotbar slot 1", "take it again", "put it in melting slot 2"};
        int[] targets = {0, -1, -1, 2};
        for (int c = 0; c < names.length; c++) {
          final String stepName = names[c];
          final int target = targets[c];
          final String[] where = new String[1];
          // real mouse: move the cursor onto the slot, press the left button (SDL button 1), release it two ticks later
          at(74 + c * 12, mc -> where[0] = clickSlot(mc, target));
          at(77 + c * 12, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 1));
          at(79 + c * 12, mc -> mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), 0));
          at(83 + c * 12, mc -> TConstruct.LOG.info("AUTOTEST: {} at {} -> carried {} inventory {}", stepName, where[0], mc.player.containerMenu.getCarried(),
              mc.player.getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty()).toList()));
        }
        at(126, mc -> {
          // same take, but straight through the menu without the screen: tells apart a screen problem from a menu problem
          var slots = mc.player.containerMenu.slots;
          var iron = slots.stream().filter(s -> !(s.container instanceof net.minecraft.world.entity.player.Inventory) && s.getItem().is(Items.RAW_IRON)).findFirst().orElse(null);
          if (iron != null) {
            TConstruct.LOG.info("AUTOTEST: ore slot {} class {} mayPickup {}", iron.index, iron.getClass().getSimpleName(), iron.mayPickup(mc.player));
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, iron.index, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
            TConstruct.LOG.info("AUTOTEST: direct menu pickup -> carried {}", mc.player.containerMenu.getCarried());
          } else {
            TConstruct.LOG.info("AUTOTEST: direct menu pickup: no raw iron slot on the client");
          }
        });
        at(132, mc -> {
          TConstruct.LOG.info("AUTOTEST: after putting it back carried {}", mc.player.containerMenu.getCarried());
          server(mc, (srv, p) -> {
            if (p.level().getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity h) {
              for (int i = 0; i < 4; i++) TConstruct.LOG.info("AUTOTEST: server melting slot {} {}", i, h.getMeltingInventory().getStackInSlot(i));
            }
          });
          shot(mc, "smeltclick_done");
        });
      }
      case "slingtest" -> {
        // the slime sling the way a player uses it: hold the use key, release it
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 140);
          for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (int dy = 1; dy <= 4; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          }
          // a wall in front (south) of the player
          for (int dx = -2; dx <= 2; dx++) for (int dy = 1; dy <= 3; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, 3), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
          p.getAbilities().flying = false;
          p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
          p.getInventory().clearContent();
          p.getInventory().setItem(0, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.slimeSling.get(slimeknights.tconstruct.shared.block.SlimeType.SKY)));
          p.getInventory().setSelectedSlot(0);
          p.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
          p.setYRot(0);
          p.setXRot(0);
        }));
        at(10, mc -> { if (mc.player != null) { mc.player.setYRot(0); mc.player.setXRot(0); } });
        at(30, mc -> {
          TConstruct.LOG.info("AUTOTEST: sling start pos {} onGround {}", mc.player.position(), mc.player.onGround());
          mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        at(32, mc -> TConstruct.LOG.info("AUTOTEST: using sling {} item {}", mc.player.isUsingItem(), mc.player.getUseItem()));
        at(60, mc -> {
          mc.gameMode.releaseUsingItem(mc.player);
          TConstruct.LOG.info("AUTOTEST: sling released");
        });
        for (int t = 62; t <= 100; t += 6) {
          final int tt = t;
          at(t, mc -> TConstruct.LOG.info("AUTOTEST: sling t={} pos {} vel {}", tt, mc.player.position(), mc.player.getDeltaMovement()));
        }
      }
      case "ttlreal" -> {
        // bow and shield used the way a player does it, the xp is read from the tool data of the leveling mod
        at(5, mc -> server(mc, (srv, p) -> {
          var lvl = p.level();
          BlockPos base = ORIGIN.offset(60, 0, 160);
          for (int dx = -12; dx <= 12; dx++) for (int dz = -4; dz <= 14; dz++) {
            lvl.setBlockAndUpdate(base.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (int dy = 1; dy <= 4; dy++) lvl.setBlockAndUpdate(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
          }
          p.getAbilities().flying = false;
          p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
          p.getInventory().clearContent();
          var wood = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.wood);
          var iron = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.iron);
          p.getInventory().setItem(0, slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(slimeknights.tconstruct.tools.TinkerTools.longbow.get(), slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(wood, wood)));
          p.getInventory().setItem(1, slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(slimeknights.tconstruct.tools.TinkerTools.plateShield.get(), slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(iron, wood)));
          p.getInventory().setItem(2, new ItemStack(net.minecraft.world.item.Items.ARROW, 16));
          p.getInventory().setSelectedSlot(0);
          p.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
          p.setYRot(0);
          p.setXRot(0);
          var cow = net.minecraft.world.entity.EntityTypes.COW.create(lvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          cow.setPos(base.getX() + 0.5, base.getY() + 1, base.getZ() + 8.5);
          cow.setNoAi(true);
          lvl.addFreshEntity(cow);
        }));
        at(10, mc -> { if (mc.player != null) { mc.player.setYRot(0); mc.player.setXRot(4); mc.player.getInventory().setSelectedSlot(0); } });
        at(20, mc -> TConstruct.LOG.info("AUTOTEST: bow before {}", toolXp(mc.player.getInventory().getItem(0))));
        at(21, mc -> mc.options.keyUse.setDown(true));
        at(23, mc -> TConstruct.LOG.info("AUTOTEST: bow using {} hand {} ticks {}", mc.player.isUsingItem(), mc.player.getMainHandItem().getItem(), mc.player.getTicksUsingItem()));
        at(45, mc -> { TConstruct.LOG.info("AUTOTEST: bow still using {} ticks {}", mc.player.isUsingItem(), mc.player.getTicksUsingItem()); mc.options.keyUse.setDown(false); });
        for (int t = 50; t <= 80; t += 10) {
          final int tt = t;
          at(t, mc -> TConstruct.LOG.info("AUTOTEST: bow t={} {} arrows left {} cows {} arrows in world {}", tt, toolXp(mc.player.getInventory().getItem(0)), mc.player.getInventory().getItem(2).getCount(), mc.level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, mc.player.getBoundingBox().inflate(12)).stream().filter(c -> c.hasCustomName() || c.isNoAi()).map(c -> c.getHealth()).toList(), mc.level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, mc.player.getBoundingBox().inflate(14)).size()));
        }
        // shield: hold it, then something hits the player from the front
        at(85, mc -> { mc.player.getInventory().setSelectedSlot(1); mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(1)); TConstruct.LOG.info("AUTOTEST: shield before {}", toolXp(mc.player.getInventory().getItem(1))); });
        at(86, mc -> mc.options.keyUse.setDown(true));
        at(100, mc -> server(mc, (srv, p) -> {
          var look = p.getLookAngle();
          var from = new net.minecraft.world.phys.Vec3(p.getX() + look.x * 3, p.getY() + 1, p.getZ() + look.z * 3);
          srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
          p.setHealth(20);
          TConstruct.LOG.info("AUTOTEST: player blocking {} using {}", p.isBlocking(), p.getUseItem());
          var zombie = net.minecraft.world.entity.EntityTypes.COW.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          zombie.setPos(from.x, p.getY(), from.z);
          zombie.setNoAi(true);
          p.level().addFreshEntity(zombie);
          p.hurt(p.damageSources().mobAttack(zombie), 2f);
          TConstruct.LOG.info("AUTOTEST: health after the hit {}", p.getHealth());
        }));
        at(120, mc -> server(mc, (srv, p) -> TConstruct.LOG.info("AUTOTEST: SERVER view bow {} shield {}", toolXp(p.getInventory().getItem(0)), toolXp(p.getInventory().getItem(1)))));
        at(110, mc -> { TConstruct.LOG.info("AUTOTEST: shield after {}", toolXp(mc.player.getInventory().getItem(1))); mc.options.keyUse.setDown(false); });
      }
      case "slimespawn" -> {
        // a big field of sky slime grass, normal difficulty: do sky slimes show up on their own?
        at(5, mc -> server(mc, (srv, p) -> {
          srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
          var lvl = (net.minecraft.server.level.ServerLevel) p.level();
          BlockPos center = new BlockPos(3000, 150, 3000);
          var grass = slimeknights.tconstruct.world.TinkerWorld.slimeGrass.get(slimeknights.tconstruct.world.block.DirtType.SKY).get(slimeknights.tconstruct.world.block.FoliageType.SKY).defaultBlockState();
          int r = 80;
          for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            lvl.getChunk((center.getX() + dx) >> 4, (center.getZ() + dz) >> 4);
            for (int dy = 1; dy <= 6; dy++) lvl.setBlock(center.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            lvl.setBlock(center.offset(dx, 0, dz), grass, 2);
          }
          p.getAbilities().flying = false;
          p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
          p.teleportTo(center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
          TConstruct.LOG.info("AUTOTEST: slime field built, difficulty {}", srv.getWorldData().getDifficulty());
        }));
        for (int t = 200; t <= 2400; t += 200) {
          final int tt = t;
          at(t, mc -> server(mc, (srv, p) -> {
            var slimes = p.level().getEntitiesOfClass(slimeknights.tconstruct.world.entity.SkySlimeEntity.class, p.getBoundingBox().inflate(150));
            var all = p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(150)).size();
            TConstruct.LOG.info("AUTOTEST: slime spawn t={} sky slimes {} monsters {} game time {}", tt, slimes.size(), all, p.level().getGameTime());
          }));
        }
      }
      case "battest" -> {
        // every living entity type should know the bouncy attribute, bats had been reported as missing it
        at(10, mc -> server(mc, (srv, p) -> {
          var bat = net.minecraft.world.entity.EntityTypes.BAT.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
          bat.setPos(p.getX() + 2, p.getY() + 3, p.getZ());
          p.level().addFreshEntity(bat);
          int missing = 0;
          for (var type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            if (net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type)) {
              var sup = net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier((net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) type);
              if (!sup.hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY)) { missing++; TConstruct.LOG.info("AUTOTEST: type without bouncy {}", type); }
            }
          }
          TConstruct.LOG.info("AUTOTEST: bat has bouncy {} types missing {}", bat.getAttributes().hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY), missing);
        }));
        at(40, mc -> {
          for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.ambient.Bat b) TConstruct.LOG.info("AUTOTEST: client bat has bouncy {}", b.getAttributes().hasAttribute(slimeknights.tconstruct.shared.TinkerAttributes.BOUNCY));
        });
      }
      case "book" -> {
        // opens the materials book, flips a few pages
        at(10, mc -> {
          ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get());
          mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          slimeknights.tconstruct.library.client.book.TinkerBook.getBook(slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.MATERIALS_AND_YOU).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
        });
        at(120, mc -> shot(mc, "book_cover"));
        at(124, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            TConstruct.LOG.info("AUTOTEST: book pages {} sections {}", bs.book.getFullPageCount(bs.advancementCache), bs.book.sections.size());
          } else {
            TConstruct.LOG.info("AUTOTEST: screen {}", mc.gui.screen());
          }
        });
        at(125, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            bs.nextPage();
          }
        });
        at(160, mc -> shot(mc, "book_page1"));
        at(165, mc -> {
          if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
            bs.openPage(12);
          }
        });
        at(200, mc -> shot(mc, "book_page7"));
      }
      case "bookpages45" -> {
        // flips through book pages 55..67 (page numbers as shown) and takes a screenshot of each
        at(10, mc -> {
          ItemStack book = new ItemStack(slimeknights.tconstruct.shared.TinkerCommons.materialsAndYou.get());
          mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, book);
          slimeknights.tconstruct.library.client.book.TinkerBook.getBook(slimeknights.tconstruct.shared.item.TinkerBookItem.BookType.MATERIALS_AND_YOU).openGui(net.minecraft.world.InteractionHand.MAIN_HAND, book);
        });
        for (int i = 0; i < 15; i++) {
          final int page = 55 + i;
          at(120 + i * 20, mc -> {
            if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.book.BookScreen bs) {
              bs.openPage(page);
            }
          });
          at(130 + i * 20, mc -> shot(mc, "bookpage_" + page));
        }
      }
      case "armor" -> {
        // slime armor: helmet (slimeskull), chest, legs, boots and wings on the player, third person front view
        at(5, mc -> server(mc, (srv, p) -> {
          var bone = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.bone);
          var slime = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.earthslime);
          var mats = slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(bone, slime);
          net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
          net.minecraft.world.item.equipment.ArmorType[] types = {net.minecraft.world.item.equipment.ArmorType.HELMET, net.minecraft.world.item.equipment.ArmorType.CHESTPLATE, net.minecraft.world.item.equipment.ArmorType.LEGGINGS, net.minecraft.world.item.equipment.ArmorType.BOOTS};
          for (int i = 0; i < slots.length; i++) {
            ItemStack stack = slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(slimeknights.tconstruct.tools.TinkerTools.slimesuit.get(types[i]), mats);
            // the trim as the Tinkers trim modifier stores it, in the persistent data: the client has to turn it into the vanilla trim layer
            boolean noTrim = java.nio.file.Files.exists(java.nio.file.Path.of("run/notrim.txt"));
            var tool = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(stack);
            var trimId = slimeknights.tconstruct.tools.TinkerModifiers.trim.getId();
            if (!noTrim) tool.getPersistentData().putString(slimeknights.tconstruct.tools.modules.cosmetic.TrimModule.materialKey(trimId), "minecraft:gold");
            if (!noTrim) tool.getPersistentData().putString(slimeknights.tconstruct.tools.modules.cosmetic.TrimModule.patternKey(trimId), "minecraft:sentry");
            tool.updateStack(stack);
            p.setItemSlot(slots[i], stack);
          }
        }));
        at(15, mc -> {
          mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
          stand(mc, 10.0, 10.0, ORIGIN.offset(10, 4, 8));
        });
        at(40, mc -> shot(mc, "armor_front"));
        at(45, mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        at(70, mc -> shot(mc, "armor_back"));
      }
      case "worldblocks" -> {
        // rows of the world blocks at platform z=40: slime blocks, dirt, grass, plants, wood, geodes, heads; mobs behind
        at(5, mc -> server(mc, (srv, p) -> {
          var level = p.level();
          BlockPos base = ORIGIN.offset(4, 1, 40);
          for (int px = -3; px < 24; px++) {
            for (int pz = -6; pz < 34; pz++) {
              level.setBlock(base.offset(px, -1, pz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            }
          }
          for (var e : new java.util.ArrayList<>(java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(), false).toList())) {
            if (!(e instanceof net.minecraft.world.entity.player.Player)) {
              e.discard();
            }
          }
          java.util.List<net.minecraft.world.level.block.Block> row1 = new java.util.ArrayList<>();
          for (slimeknights.tconstruct.shared.block.SlimeType type : slimeknights.tconstruct.shared.block.SlimeType.values()) {
            if (slimeknights.tconstruct.world.TinkerWorld.slime.contains(slimeknights.tconstruct.world.TinkerWorld.slime.get(type))) {
              row1.add(slimeknights.tconstruct.world.TinkerWorld.slime.get(type));
            }
            row1.add(slimeknights.tconstruct.world.TinkerWorld.congealedSlime.get(type));
          }
          for (slimeknights.tconstruct.world.block.DirtType type : slimeknights.tconstruct.world.block.DirtType.values()) {
            row1.add(slimeknights.tconstruct.world.TinkerWorld.allDirt.get(type));
          }
          for (int i = 0; i < row1.size(); i++) {
            level.setBlock(base.offset(i, 0, 0), row1.get(i).defaultBlockState(), 3);
          }
          // grass row with plants on top
          for (slimeknights.tconstruct.world.block.FoliageType type : slimeknights.tconstruct.world.block.FoliageType.values()) {
            int x = type.ordinal();
            level.setBlock(base.offset(x, 0, 3), slimeknights.tconstruct.world.TinkerWorld.earthSlimeGrass.get(type).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 1, 3), slimeknights.tconstruct.world.TinkerWorld.slimeTallGrass.get(type).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 0, 5), slimeknights.tconstruct.world.TinkerWorld.skySlimeGrass.get(type).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 1, 5), slimeknights.tconstruct.world.TinkerWorld.slimeFern.get(type).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 0, 7), slimeknights.tconstruct.world.TinkerWorld.slimeDirt.get(slimeknights.tconstruct.world.block.DirtType.EARTH).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 1, 7), slimeknights.tconstruct.world.TinkerWorld.slimeSapling.get(type).defaultBlockState(), 3);
            level.setBlock(base.offset(x, 0, 9), slimeknights.tconstruct.world.TinkerWorld.slimeLeaves.get(type).defaultBlockState(), 3);
          }
          // wood row
          var woods = new slimeknights.mantle.registration.object.WoodBlockObject[] {slimeknights.tconstruct.world.TinkerWorld.greenheart, slimeknights.tconstruct.world.TinkerWorld.skyroot,
            slimeknights.tconstruct.world.TinkerWorld.bloodshroom, slimeknights.tconstruct.world.TinkerWorld.enderbark};
          for (int i = 0; i < woods.length; i++) {
            level.setBlock(base.offset(i * 2, 0, 12), woods[i].get().defaultBlockState(), 3);
            level.setBlock(base.offset(i * 2, 0, 13), woods[i].getLog().defaultBlockState(), 3);
            level.setBlock(base.offset(i * 2 + 1, 0, 12), woods[i].getDoor().defaultBlockState(), 3);
          }
          // geodes
          var geodes = new slimeknights.tconstruct.common.registration.GeodeItemObject[] {slimeknights.tconstruct.world.TinkerWorld.earthGeode, slimeknights.tconstruct.world.TinkerWorld.skyGeode,
            slimeknights.tconstruct.world.TinkerWorld.ichorGeode, slimeknights.tconstruct.world.TinkerWorld.enderGeode};
          for (int i = 0; i < geodes.length; i++) {
            level.setBlock(base.offset(i * 2, 0, 16), geodes[i].getBlock().defaultBlockState(), 3);
            level.setBlock(base.offset(i * 2 + 1, 0, 16), geodes[i].getBudding().defaultBlockState(), 3);
            level.setBlock(base.offset(i * 2, 1, 16), geodes[i].getBud(slimeknights.tconstruct.common.registration.GeodeItemObject.BudSize.CLUSTER).defaultBlockState(), 3);
          }
          // heads
          int h = 0;
          for (slimeknights.tconstruct.world.TinkerHeadType type : slimeknights.tconstruct.world.TinkerHeadType.values()) {
            level.setBlock(base.offset(h, 1, 19), slimeknights.tconstruct.world.TinkerWorld.heads.get(type).defaultBlockState(), 3);
            h++;
          }
          // fluid cannons, filled
          var cannons = new net.minecraft.world.level.block.Block[] {slimeknights.tconstruct.smeltery.TinkerSmeltery.searedFluidCannon.get(), slimeknights.tconstruct.smeltery.TinkerSmeltery.scorchedFluidCannon.get(), slimeknights.tconstruct.smeltery.TinkerSmeltery.endFluidCannon.get()};
          for (int i = 0; i < cannons.length; i++) {
            BlockPos cp = base.offset(i * 2, 1, 22);
            level.setBlock(cp, cannons[i].defaultBlockState(), 3);
            if (level.getBlockEntity(cp) instanceof slimeknights.tconstruct.smeltery.block.entity.FluidCannonBlockEntity be) {
              be.getTank().fill(new FluidStack(Fluids.LAVA, 1000), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            }
          }
          // mobs
          var mobs = new net.minecraft.world.entity.EntityType<?>[] {slimeknights.tconstruct.world.TinkerWorld.skySlimeEntity.get(), slimeknights.tconstruct.world.TinkerWorld.enderSlimeEntity.get(),
            slimeknights.tconstruct.world.TinkerWorld.terracubeEntity.get()};
          for (int i = 0; i < mobs.length; i++) {
            var mob = mobs[i].create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (mob != null) {
              mob.setPos(base.getX() + 2 + i * 3, base.getY() + 1, base.getZ() + 22);
              mob.setNoGravity(false);
              level.addFreshEntity(mob);
            }
          }
        }));
        at(10, mc -> stand(mc, 10.0, 37.0, ORIGIN.offset(10, 1, 40)));
        at(30, mc -> shot(mc, "world_row1_slime"));
        at(35, mc -> stand(mc, 12.0, 46.0, ORIGIN.offset(6, 1, 46)));
        at(55, mc -> shot(mc, "world_row2_grass"));
        at(60, mc -> stand(mc, 13.0, 53.0, ORIGIN.offset(8, 1, 52)));
        at(80, mc -> shot(mc, "world_row3_wood"));
        at(85, mc -> stand(mc, 8.0, 59.0, ORIGIN.offset(8, 1, 56)));
        at(105, mc -> shot(mc, "world_row4_geodes"));
        at(106, mc -> stand(mc, 10.0, 62.0, ORIGIN.offset(10, 2, 59)));
        at(108, mc -> shot(mc, "world_row4b_heads"));
        at(110, mc -> stand(mc, 10.0, 67.0, ORIGIN.offset(10, 1, 62)));
        at(140, mc -> shot(mc, "world_row5_mobs"));
        at(145, mc -> stand(mc, 8.0, 66.0, ORIGIN.offset(8, 2, 62)));
        at(170, mc -> shot(mc, "world_row6_cannons"));
      }
      case "extras" -> {
        // fake storage block (platform + (24,1,20)) and three fluid projectiles hanging in the air next to it
        at(5, mc -> server(mc, (srv, p) -> {
          var level = p.level();
          level.setBlock(ORIGIN.offset(24, 1, 20), slimeknights.tconstruct.tools.TinkerToolParts.fakeStorageBlock.get().defaultBlockState(), 3);
          Fluid[] fluids = {Fluids.LAVA, Fluids.WATER, TinkerFluids.moltenGold.get()};
          for (int i = 0; i < fluids.length; i++) {
            var proj = new slimeknights.tconstruct.tools.entity.FluidEffectProjectile(level);
            proj.setFluid(new FluidStack(fluids[i], 100));
            proj.setNoGravity(true);
            proj.setPos(ORIGIN.getX() + 26.5 + i * 1.5, ORIGIN.getY() + 2.0, ORIGIN.getZ() + 20.5);
            level.addFreshEntity(proj);
          }
        }));
        at(10, mc -> stand(mc, 26.5, 24.5, ORIGIN.offset(26, 2, 20)));
        at(30, mc -> shot(mc, "block_and_projectiles"));
      }
      case "cans" -> {
        // hotbar: lava, water, molten iron, empty
        at(5, mc -> server(mc, (srv, p) -> {
          p.getInventory().setItem(5, slimeknights.tconstruct.smeltery.item.CopperCanItem.setFluid(new ItemStack(TinkerSmeltery.copperCan), Fluids.LAVA, null));
          p.getInventory().setItem(6, slimeknights.tconstruct.smeltery.item.CopperCanItem.setFluid(new ItemStack(TinkerSmeltery.copperCan), Fluids.WATER, null));
          p.getInventory().setItem(7, slimeknights.tconstruct.smeltery.item.CopperCanItem.setFluid(new ItemStack(TinkerSmeltery.copperCan), TinkerFluids.moltenIron.get(), null));
          p.getInventory().setItem(8, new ItemStack(TinkerSmeltery.copperCan));
        }));
        at(25, mc -> shot(mc, "hotbar"));
      }
      case "tables" -> {
        at(10, mc -> stand(mc, 7.5, TABLE_ROW_Z + 4.5, ORIGIN.offset(7, 1, TABLE_ROW_Z)));
        at(30, mc -> shot(mc, "row"));
      }
      default -> {
        TConstruct.LOG.error("AUTOTEST: unknown scenario '{}'", name);
        at(1, mc -> {});
      }
    }
  }

  /** Places the geode feature in the stone below the surface, teleports next to an exposed crystal block and looks at it */
  private static void visitGeode(net.minecraft.server.MinecraftServer srv, net.minecraft.server.level.ServerPlayer p, net.minecraft.server.level.ServerLevel level, String name) {
    BlockPos at = new BlockPos(300, 30, 300);
    for (int cx = -4; cx <= 12; cx++) {
      for (int cz = -4; cz <= 12; cz++) {
        level.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
      }
    }
    var feature = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.FEATURE, TConstruct.getResource(name)));
    boolean placed = false;
    for (int i = 0; i < 60 && !placed; i++) {
      placed = feature.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), at.offset((i % 8) * 16, (i % 5) * 3 - 10, (i / 8) * 16));
    }
    BlockPos hit = null;
    BlockPos stand = null;
    net.minecraft.world.level.block.Block wanted = name.startsWith("earth") ? slimeknights.tconstruct.world.TinkerWorld.earthGeode.getBlock() : slimeknights.tconstruct.world.TinkerWorld.skyGeode.getBlock();
    search:
    for (int x = at.getX() - 16; x < at.getX() + 160; x++) {
      for (int z = at.getZ() - 16; z < at.getZ() + 160; z++) {
        for (int y = -50; y < 70; y++) {
          BlockPos pos = new BlockPos(x, y, z);
          if (level.getBlockState(pos).getBlock() != wanted) {
            continue;
          }
          for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos a = pos.relative(d, 2);
            if (level.isEmptyBlock(a) && level.isEmptyBlock(a.above()) && level.isEmptyBlock(pos.relative(d, 1))) {
              hit = pos;
              stand = a;
              break search;
            }
          }
        }
      }
    }
    TConstruct.LOG.info("AUTOTEST: geode {} placed {} hit {} stand {}", name, placed, hit, stand);
    if (hit != null) {
      p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 100000, 0, false, false));
      p.getAbilities().flying = true;
      p.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(hit));
    }
  }

  private static void click(Minecraft mc, double x, double y) {
    if (mc.gui.screen() != null) {
      mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false);
    }
  }

  /** Floats the player above the platform at (dx, dy over the floor, dz) and looks at the target */
  private static void hover(Minecraft mc, double dx, double dz, double dy, BlockPos lookAt) {
    server(mc, (srv, p) -> {
      p.getAbilities().flying = true;
      p.setNoGravity(true);
      p.teleportTo(ORIGIN.getX() + dx, ORIGIN.getY() + 1 + dy, ORIGIN.getZ() + dz);
      p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    });
    if (mc.player != null) {
      mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    }
  }

  private static BlockPos promoBase = BlockPos.ZERO;
  private static boolean promoFilled;
  private static BlockPos promoIslandCenter = BlockPos.ZERO;
  private static int promoIslandY;

  /**
   * Full smeltery, 3x3 inside / 5x5 with the walls (3 rows high, corners filled) standing ON the terrain: the ground around is leveled, nothing is dug out.
   * Interior x/z 0..2, walls at -1 and 3, floor at y=-1. Controller (1,0,-1) facing north, fuel tanks in the east/west wall,
   * drains + faucets in the south wall pouring into a casting table (2,-1,4) and a basin (0,-1,4).
   */
  private static void buildPromoSmithy(Level level, BlockPos base) {
    var grass = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
    var dirt = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
    var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    // the test world is saved: smithies of earlier runs would show up next to the new one, remove them (only loaded chunks around the site)
    int cleaned = 0;
    for (int dx = -64; dx <= 64; dx++) {
      for (int dz = -64; dz <= 64; dz++) {
        BlockPos column = base.offset(dx, 0, dz);
        if (!level.hasChunkAt(column)) {
          continue;
        }
        for (int dy = -4; dy <= 10; dy++) {
          BlockPos bp = base.offset(dx, dy, dz);
          var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(bp).getBlock());
          if (id.getNamespace().equals("tconstruct") && (id.getPath().contains("seared") || id.getPath().contains("smeltery"))) {
            level.setBlock(bp, air, 2);
            cleaned++;
          }
        }
      }
    }
    TConstruct.LOG.info("AUTOTEST: promo removed {} old smithy blocks", cleaned);
    // level the ground: dirt below, grass on top (y=-1), everything above (tall grass, flowers, trees) removed
    for (int dx = -4; dx <= 9; dx++) {
      for (int dz = -4; dz <= 10; dz++) {
        for (int dy = -2; dy >= -8; dy--) {
          BlockPos bp = base.offset(dx, dy, dz);
          if (!level.getBlockState(bp).isSolid()) {
            level.setBlock(bp, dirt, 2);
          }
        }
        level.setBlock(base.offset(dx, -1, dz), grass, 2);
        for (int dy = 0; dy <= 8; dy++) {
          BlockPos bp = base.offset(dx, dy, dz);
          if (!level.getBlockState(bp).isAir()) {
            level.setBlock(bp, air, 2);
          }
        }
      }
    }
    var bricks = TinkerSmeltery.searedBricks.get().defaultBlockState();
    for (int x = -1; x <= 3; x++) {
      for (int z = -1; z <= 3; z++) {
        level.setBlock(base.offset(x, -1, z), bricks, 3);
        boolean wall = x == -1 || x == 3 || z == -1 || z == 3;
        if (wall) {
          for (int y = 0; y <= 2; y++) {
            level.setBlock(base.offset(x, y, z), bricks, 3);
          }
        }
      }
    }
    level.setBlock(base.offset(1, 0, -1), TinkerSmeltery.smelteryController.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.NORTH), 3);
    for (BlockPos tp : new BlockPos[] {base.offset(3, 1, 1), base.offset(-1, 1, 1)}) {
      level.setBlock(tp, TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
      DevPlatform.fill(level, tp, net.minecraft.world.level.material.Fluids.LAVA, 4000);
    }
    // drains in the south wall, faucets outside
    level.setBlock(base.offset(2, 1, 3), TinkerSmeltery.searedDrain.get().defaultBlockState(), 3);
    level.setBlock(base.offset(2, 1, 4), TinkerSmeltery.searedFaucet.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
    level.setBlock(base.offset(2, 0, 4), TinkerSmeltery.searedTable.get().defaultBlockState(), 3);
    if (level.getBlockEntity(base.offset(2, 0, 4)) instanceof slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity table) {
      table.setItem(slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity.INPUT, new net.minecraft.world.item.ItemStack(TinkerSmeltery.ingotCast.get()));
    }
    level.setBlock(base.offset(0, 1, 3), TinkerSmeltery.searedDrain.get().defaultBlockState(), 3);
    level.setBlock(base.offset(0, 1, 4), TinkerSmeltery.searedFaucet.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
    level.setBlock(base.offset(0, 0, 4), TinkerSmeltery.searedBasin.get().defaultBlockState(), 3);
    TConstruct.LOG.info("AUTOTEST: promo 5x5 smithy built at {}", base);
  }

  /** Floats the player at an absolute position and looks at the target */
  private static void hoverAbs(Minecraft mc, double x, double y, double z, BlockPos lookAt) {
    server(mc, (srv, p) -> {
      p.getAbilities().flying = true;
      p.setNoGravity(true);
      p.teleportTo(x, y, z);
      p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    });
    if (mc.player != null) {
      mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    }
  }

  /** Flies next to a natural slime island, puts some slimes on it (no AI, so they stay) and takes a picture */
  private static void promoIsland(String islandName, int base, double dist, double height) {
    at(base, mc -> server(mc, (srv, p) -> {
      var level = srv.overworld();
      var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
      var holder = structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, TConstruct.getResource(islandName)));
      BlockPos center = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false).getFirst();
      for (int cx = -4; cx <= 4; cx++) {
        for (int cz = -4; cz <= 4; cz++) {
          level.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
        }
      }
      // the structure center is not the island: find the real island by scanning the column tops for our blocks
      java.util.Map<Integer,Integer> yCount = new java.util.HashMap<>();
      long sumX = 0, sumZ = 0;
      int hits = 0;
      for (int dx = -64; dx <= 64; dx += 2) {
        for (int dz = -64; dz <= 64; dz += 2) {
          int hx = center.getX() + dx;
          int hz = center.getZ() + dz;
          int hy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, hx, hz) - 1;
          var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(hx, hy, hz)).getBlock());
          if (id.getNamespace().equals("tconstruct")) {
            yCount.merge(hy, 1, Integer::sum);
            sumX += hx;
            sumZ += hz;
            hits++;
          }
        }
      }
      int islandY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ());
      int bestCount = 0;
      for (var e : yCount.entrySet()) {
        if (e.getValue() > bestCount) {
          bestCount = e.getValue();
          islandY = e.getKey();
        }
      }
      if (hits > 0) {
        center = new BlockPos((int) (sumX / hits), islandY, (int) (sumZ / hits));
      }
      TConstruct.LOG.info("AUTOTEST: promo island {} real center {} surface y {} hits {}", islandName, center, islandY, hits);
      srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
      promoIslandCenter = center;
      promoIslandY = islandY;
      p.setNoGravity(true);
      p.getAbilities().flying = true;
      p.teleportTo(level, center.getX() - dist, islandY + height, center.getZ() - dist, java.util.Set.of(), 0, 0, true);
      p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(center.getX(), islandY + 1.5, center.getZ()));
    }));
    // slimes saved in the test world by older test runs (no AI, stacked) are removed once the island chunks have loaded their entities
    for (int delay : new int[] {40, 100}) {
      at(base + delay, mc -> server(mc, (srv, p) -> {
        int removed = 0;
        for (var old : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.cubemob.Slime.class, new net.minecraft.world.phys.AABB(promoIslandCenter).inflate(100, 150, 100))) {
          if (old.isNoAi()) {
            old.discard();
            removed++;
          }
        }
        TConstruct.LOG.info("AUTOTEST: promo island {} removed {} old slimes without AI", islandName, removed);
      }));
    }
    // fresh slimes with normal AI, spread out (at least 3 blocks apart), different sizes; they hop around on their own until the picture
    at(base + 120, mc -> server(mc, (srv, p) -> {
      var level = srv.overworld();
      BlockPos c = promoIslandCenter;
      var random = level.getRandom();
      java.util.List<BlockPos> used = new java.util.ArrayList<>();
      int spawned = 0;
      for (int attempt = 0; attempt < 60 && spawned < 7; attempt++) {
        int x = c.getX() + random.nextInt(11) - 5;
        int z = c.getZ() + random.nextInt(11) - 5;
        boolean far = true;
        for (BlockPos u : used) {
          if (Math.abs(u.getX() - x) < 3 && Math.abs(u.getZ() - z) < 3) {
            far = false;
          }
        }
        if (!far) {
          continue;
        }
        for (int y = promoIslandY + 6; y > promoIslandY - 10; y--) {
          BlockPos pos = new BlockPos(x, y, z);
          if (!level.getBlockState(pos).isAir() && level.getFluidState(pos).isEmpty() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.above(2)).isAir()) {
            net.minecraft.world.entity.Mob mob = (spawned % 3 == 1)
              ? net.minecraft.world.entity.EntityTypes.SLIME.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL)
              : slimeknights.tconstruct.world.TinkerWorld.skySlimeEntity.get().create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
            if (mob != null) {
              mob.setPos(x + 0.5, y + 1, z + 0.5);
              if (mob instanceof net.minecraft.world.entity.monster.cubemob.Slime slime) {
                slime.setSize(2 + random.nextInt(2), true);
              }
              level.addFreshEntity(mob);
              used.add(pos);
              spawned++;
            }
            break;
          }
        }
      }
      TConstruct.LOG.info("AUTOTEST: promo island {} spawned {} slimes with AI", islandName, spawned);
    }));
    at(base + 420, mc -> server(mc, (srv, p) -> {
      var near = srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.cubemob.Slime.class, new net.minecraft.world.phys.AABB(promoIslandCenter).inflate(30));
      TConstruct.LOG.info("AUTOTEST: promo island {} slimes nearby before picture: {}", islandName, near.size());
    }));
    at(base + 430, mc -> shot(mc, "island_" + islandName));
  }

  private static void at(int tick, java.util.function.Consumer<Minecraft> action) {
    STEPS.put(tick, () -> action.accept(Minecraft.getInstance()));
  }

  /** Server thread helper */
  private static void server(Minecraft mc, java.util.function.BiConsumer<net.minecraft.server.MinecraftServer, net.minecraft.server.level.ServerPlayer> action) {
    var srv = mc.getSingleplayerServer();
    if (srv == null) {
      return;
    }
    srv.execute(() -> {
      try {
        action.accept(srv, srv.getPlayerList().getPlayers().get(0));
      } catch (Throwable e) {
        TConstruct.LOG.error("AUTOTEST: server step failed", e);
      }
    });
  }

  /** Puts the player on the platform at (ORIGIN.x + dx, ORIGIN.z + dz) looking at the target */
  private static void stand(Minecraft mc, double dx, double dz, BlockPos lookAt) {
    server(mc, (srv, p) -> {
      p.teleportTo(ORIGIN.getX() + dx, ORIGIN.getY() + 1, ORIGIN.getZ() + dz);
      p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    });
    // the client rotation follows the server one, but set it directly too so the screenshot is right at once
    if (mc.player != null) {
      mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lookAt));
    }
  }

  private static void use(Minecraft mc, BlockPos pos) {
    if (mc.player != null && mc.gameMode != null) {
      var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
      mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }
  }

  private static final boolean VANILLA_PAD = Boolean.getBoolean("tc.vanillapad");

  /** Moves the real mouse to the pixel of the window and presses or releases the left button */
  private static void clickPixel(Minecraft mc, int px, int py, boolean press) {
    try {
      long handle = mc.getWindow().handle();
      org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(handle, px, py);
      if (press) {
        mc.mouseHandler.onButton(handle, new net.minecraft.client.input.MouseButtonInfo(1, 0), 1);
      } else {
        mc.mouseHandler.onButton(handle, new net.minecraft.client.input.MouseButtonInfo(1, 0), 0);
      }
    } catch (Throwable e) {
      TConstruct.LOG.warn("AUTOTEST: click failed {}", e.toString());
    }
  }

  /** Level and experience of a tool from the data of the leveling mod */
  private static String toolXp(ItemStack stack) {
    var data = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(stack).getPersistentData();
    return "xp " + data.getInt(net.minecraft.resources.Identifier.parse("tinkertoolleveling:xp")) + " level " + data.getInt(net.minecraft.resources.Identifier.parse("tinkertoolleveling:level"));
  }

  private static void movePixel(Minecraft mc, int px, int py) {
    org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(mc.getWindow().handle(), px, py);
  }

  private static void pressPixel(Minecraft mc, boolean press) {
    mc.mouseHandler.onButton(mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(1, 0), press ? 1 : 0);
  }

  /** Logs the slots of the open station screen: how many side inventory slots and, in 26.4, whether every slot widget sits on its slot */
  private static void sideCheck(Minecraft mc, String what) {
    if (mc.gui.screen() instanceof slimeknights.mantle.client.screen.MultiModuleScreen<?> multi) {
      int total = 0, wrong = 0;
      for (var widget : slimeknights.mantle.client.screen.MultiModuleScreen.slotWidgets(multi)) {
        total++;
        if (widget.getX() != multi.cornerX + widget.slot().x - 1 || widget.getY() != multi.cornerY + widget.slot().y - 1) wrong++;
      }
      long side = multi.getMenu().slots.stream().filter(s -> s instanceof slimeknights.neo.neoforge.items.SlotItemHandler h && h.getItemHandler() instanceof slimeknights.neo.neoforge.items.wrapper.InvWrapper).count();
      TConstruct.LOG.info("AUTOTEST: side {} screen {} slots {} handler slots {} widgets {} off their slot {}", what, multi.getClass().getSimpleName(), multi.getMenu().slots.size(), side, total, wrong);
    } else {
      TConstruct.LOG.info("AUTOTEST: side {} screen is {}", what, mc.gui.screen());
    }
  }

  /** Clicks a slot of the open container screen at its drawn position. target >= 0: that slot of the block inventory, -1: first hotbar slot */
  private static String clickSlot(Minecraft mc, int target) {
    if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen)) {
      return "no container screen";
    }
    var slots = mc.player.containerMenu.slots;
    net.minecraft.world.inventory.Slot slot = null;
    if (target < 0) {
      slot = slots.stream().filter(s -> s.container instanceof net.minecraft.world.entity.player.Inventory && s.getContainerSlot() == 0).findFirst().orElse(null);
    } else {
      // the melting inventory is the container of the slot that holds the raw iron, target is the slot number inside it
      var iron = slots.stream().filter(s -> !(s.container instanceof net.minecraft.world.entity.player.Inventory) && s.getItem().is(net.minecraft.world.item.Items.RAW_IRON)).findFirst().orElse(null);
      var copper = slots.stream().filter(s -> !(s.container instanceof net.minecraft.world.entity.player.Inventory) && s.getItem().is(net.minecraft.world.item.Items.RAW_COPPER)).findFirst().orElse(null);
      var reference = iron != null ? iron : copper;
      if (reference != null) {
        int base = reference.index - (iron != null ? 0 : 1);
        slot = base + target < slots.size() ? slots.get(base + target) : null;
      }
    }
    if (slot == null) {
      return "slot not found";
    }
    double x = -1, y = -1;
    for (var widget : slimeknights.mantle.client.screen.MultiModuleScreen.slotWidgets(screen)) {
      if ((widget.slot() == slot || (widget.slot() instanceof slimeknights.mantle.inventory.WrapperSlot w && w.parent == slot))) {
        if (screen instanceof slimeknights.mantle.client.screen.MultiModuleScreen<?> multi) {
          // where the slot is drawn on screen, the spot a player clicks, not where the widget thinks it is
          x = multi.cornerX + widget.slot().x + 8;
          y = multi.cornerY + widget.slot().y + 8;
        } else {
          x = widget.getX() + widget.getWidth() / 2.0;
          y = widget.getY() + widget.getHeight() / 2.0;
        }
      }
    }
    if (x < 0) {
      return "no widget for slot " + slot.index;
    }
    // moves the real cursor onto the slot, the caller presses and releases the button in later ticks
    var window = mc.getWindow();
    org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(window.handle(), (float) (x * window.getGuiScale()), (float) (y * window.getGuiScale()));
    return "slot " + slot.index + " (" + (int) x + "," + (int) y + ")";
  }

  private static String hovered(Minecraft mc) {
    try {
      if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
        var field = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("hoveredSlot");
        field.setAccessible(true);
        var slot = (net.minecraft.world.inventory.Slot) field.get(screen);
        return slot == null ? "none" : slot.index + ":" + slot.getItem();
      }
    } catch (ReflectiveOperationException e) {
      return e.toString();
    }
    return "no container screen";
  }

  private static void warpTo(Minecraft mc, int guiDx, int guiDy) {
    try {
      var w = mc.getWindow();
      float sc = w.getGuiScale();
      org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(w.handle(), w.getScreenWidth() / 2f + guiDx * sc, w.getScreenHeight() / 2f + guiDy * sc);
    } catch (Throwable e) {
      TConstruct.LOG.warn("AUTOTEST: mouse warp failed {}", e.toString());
    }
  }

  private static void mouseAway(Minecraft mc) {
    try {
      org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(mc.getWindow().handle(), 8f, 8f);
    } catch (Throwable e) {
      TConstruct.LOG.warn("AUTOTEST: mouse warp failed {}", e.toString());
    }
  }

  private static void shot(Minecraft mc, String name) {
    Screenshot.grab(mc, false);
    TConstruct.LOG.info("AUTOTEST: screenshot #{} {}_{}", ++shots, scenario(), name);
  }

  private static void refuelSmeltery(Level level) {
    if (level.getBlockEntity(SMELTERY_CONTROLLER) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity sbe && sbe.getStructure() != null) {
      for (BlockPos tp : sbe.getStructure().getTanks()) {
        DevPlatform.fill(level, tp, Fluids.LAVA, 4000);
      }
    } else {
      TConstruct.LOG.info("AUTOTEST: smeltery not formed yet");
    }
  }

  private static void logSmeltery(Minecraft mc) {
    try {
      var menu = mc.player.containerMenu;
      int melt = 0;
      if (menu instanceof slimeknights.tconstruct.smeltery.menu.HeatingStructureContainerMenu h) {
        melt = h.getSideInventory().getSlotCount();
      }
      TConstruct.LOG.info("AUTOTEST: menu {} slots {} sideSlots {}", menu.getClass().getSimpleName(), menu.slots.size(), melt);
    } catch (Throwable e) {
      TConstruct.LOG.error("AUTOTEST: menu log failed", e);
    }
    SmelteryAutoTest.clientCheck(mc);
  }
}
