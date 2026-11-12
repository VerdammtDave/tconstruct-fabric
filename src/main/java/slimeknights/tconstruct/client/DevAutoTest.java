package slimeknights.tconstruct.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tools.TinkerTools;

/**
 * Developer helper, only active with -Dtconstruct.autotest=true: opens the copied test world, gives test items, takes game-window screenshots
 * (never the desktop) and quits. Results are logged with the AUTOTEST prefix.
 */
final class DevAutoTest {
  private static int tick = 0;
  private static Object lastBackupScreen;
  private static boolean opened = false;
  private static int inWorldTicks = 0;

  private DevAutoTest() {}

  /** Places the three tables next to the player so the client knows their block entities before a menu opens */
  private static void placeTables(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      var player = server.getPlayerList().getPlayers().get(0);
      var level = player.level();
      var base = player.blockPosition().relative(player.getDirection(), 2);
      var side = player.getDirection().getClockWise();
      level.setBlock(base, TinkerTables.tinkerStation.get().defaultBlockState(), 3);
      level.setBlock(base.relative(side, 1), TinkerTables.partBuilder.get().defaultBlockState(), 3);
      level.setBlock(base.relative(side, 2), TinkerTables.craftingStation.get().defaultBlockState(), 3);
    });
  }

  private static void openTable(Minecraft mc, int index) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      var player = server.getPlayerList().getPlayers().get(0);
      var level = player.level();
      var pos = player.blockPosition().relative(player.getDirection(), 2).relative(player.getDirection().getClockWise(), index);
      var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
      var result = level.getBlockState(pos).useWithoutItem(level, player, hit);
      TConstruct.LOG.info("AUTOTEST: use {} -> {}", level.getBlockState(pos).getBlock(), result);
    });
  }

  /** Uses a Tinkers tool on the server: mines a block, attacks a zombie, logs the results */
  private static void gameplayTest(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      try {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = player.level();
        ItemStack tool = testPickaxe();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        var tinkerTool = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(tool);
        TConstruct.LOG.info("AUTOTEST: tool materials {} modifiers {} damage {}", tinkerTool.getMaterials().getList(), tinkerTool.getModifierList(), tinkerTool.getDamage());
        TConstruct.LOG.info("AUTOTEST: stats {} maxDamage {} broken {}", tinkerTool.getStats(), tool.getMaxDamage(), tinkerTool.isBroken());
        // mine stone
        var pos = player.blockPosition().relative(player.getDirection(), 4).below();
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        float speed = tool.getDestroySpeed(level.getBlockState(pos));
        TConstruct.LOG.info("AUTOTEST: destroy speed on stone {} (player {})", speed, player.getDestroySpeed(level.getBlockState(pos)));
        boolean broken = player.gameMode.destroyBlock(pos);
        TConstruct.LOG.info("AUTOTEST: destroyed stone {} -> now {}, tool damage {}", broken, level.getBlockState(pos).getBlock(), slimeknights.tconstruct.library.tools.nbt.ToolStack.from(player.getMainHandItem()).getDamage());
        // attack a zombie (26.4 does not create monsters in a peaceful world, and the test world is saved as peaceful)
        var oldDifficulty = level.getDifficulty();
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        var zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        zombie.setPos(player.getX() + 1.5, player.getY(), player.getZ());
        level.addFreshEntity(zombie);
        float before = zombie.getHealth();
        player.attack(zombie);
        TConstruct.LOG.info("AUTOTEST: zombie health {} -> {}, tool damage {}", before, zombie.getHealth(), slimeknights.tconstruct.library.tools.nbt.ToolStack.from(player.getMainHandItem()).getDamage());
        // back to the saved difficulty, otherwise monsters of later test scenarios kill the player
        zombie.discard();
        level.getServer().setDifficulty(oldDifficulty, true);
        // leveling: mine many blocks, the AFTER callback adds experience
        var held = player.getMainHandItem();
        var levelBefore = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(held);
        for (int i = 0; i < 60; i++) {
          level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
          player.gameMode.destroyBlock(pos);
        }
        slimeknights.tconstruct.library.tools.nbt.ToolStack after = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(player.getMainHandItem());
        after = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(player.getMainHandItem());
        // tool actions: strip a log with an axe, till dirt with a mattock
        var axeStack = slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemRandomMaterials(TinkerTools.handAxe.get(), level.getRandom());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axeStack);
        var logPos = player.blockPosition().relative(player.getDirection(), 4).below(2);
        level.setBlock(logPos, net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState(), 3);
        var logHit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(logPos), net.minecraft.core.Direction.UP, logPos, false);
        var axeResult = axeStack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, logHit));
        TConstruct.LOG.info("AUTOTEST: hand axe on oak log -> {} block now {}", axeResult, level.getBlockState(logPos).getBlock());
        var hoeStack = slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemRandomMaterials(TinkerTools.pickadze.get(), level.getRandom());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, hoeStack);
        var dirtPos = logPos.south();
        level.setBlock(dirtPos, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(dirtPos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        var dirtHit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(dirtPos), net.minecraft.core.Direction.UP, dirtPos, false);
        var shovelResult = hoeStack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, dirtHit));
        TConstruct.LOG.info("AUTOTEST: pickadze on grass -> {} block now {}", shovelResult, level.getBlockState(dirtPos).getBlock());
        // crafting chain data
        var recipes = server.getRecipeManager().getRecipes();
        long partRecipes = recipes.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.partbuilder.IPartBuilderRecipe).count();
        long materialRecipes = recipes.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.material.MaterialRecipe).count();
        long toolRecipes = recipes.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe).count();
        TConstruct.LOG.info("AUTOTEST: recipes total {} partbuilder {} material {} toolbuilding {}", recipes.size(), partRecipes, materialRecipes, toolRecipes);
        // craft check: every tconstruct crafting recipe gets filled with the first item of each ingredient and must match and produce a result
        int craftOk = 0;
        java.util.List<String> craftFailed = new java.util.ArrayList<>();
        for (var holder : recipes) {
          if (!holder.id().identifier().getNamespace().equals("tconstruct") || !(holder.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting)) {
            continue;
          }
          String id = holder.id().identifier().getPath();
          try {
            java.util.List<java.util.Optional<net.minecraft.world.item.crafting.Ingredient>> slots;
            int w, h;
            if (crafting instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) {
              slots = shaped.getIngredients();
              w = shaped.getWidth();
              h = shaped.getHeight();
            } else {
              slots = crafting.placementInfo().ingredients().stream().map(java.util.Optional::of).toList();
              w = slots.size();
              h = 1;
              if (w > 9) {
                craftFailed.add(id + " (more than 9 ingredients)");
                continue;
              }
            }
            java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
            boolean empty = false;
            for (var slot : slots) {
              if (slot.isEmpty()) {
                stacks.add(ItemStack.EMPTY);
                continue;
              }
              var first = slot.get().items().findFirst();
              if (first.isEmpty()) {
                empty = true;
                break;
              }
              stacks.add(new ItemStack(first.get()));
            }
            if (empty) {
              craftFailed.add(id + " (an ingredient has no items)");
              continue;
            }
            var input = net.minecraft.world.item.crafting.CraftingInput.of(w, h, stacks);
            if (!crafting.matches(input, level)) {
              craftFailed.add(id + " (does not match its own ingredients)");
              continue;
            }
            if (crafting.assemble(input).isEmpty()) {
              craftFailed.add(id + " (empty result)");
              continue;
            }
            craftOk++;
          } catch (RuntimeException e) {
            craftFailed.add(id + " (" + e + ")");
          }
        }
        // second pass for the recipes that need items with data: materials on parts, a damaged rtool with a repair kit, a rtool with a modifier
        {
          java.util.List<String> realOk = new java.util.ArrayList<>();
          java.util.List<String> realFailed = new java.util.ArrayList<>();
          var pick = slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemRandomMaterials(TinkerTools.pickaxe.get(), level.getRandom());
          for (String entry : new java.util.ArrayList<>(craftFailed)) {
            String id = entry.substring(0, entry.indexOf(' '));
            var holder = recipes.stream().filter(r -> r.id().identifier().getPath().equals(id)).findFirst().orElse(null);
            if (holder == null || !(holder.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting)) {
              continue;
            }
            try {
              java.util.List<net.minecraft.world.item.crafting.CraftingInput> candidates = new java.util.ArrayList<>();
              if (id.equals("tables/crafting_table_repair")) {
                var rtool = pick.copy();
                var repairStack = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(rtool);
                repairStack.setDamage(10);
                repairStack.updateStack(rtool, false);
                var headMaterial = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(rtool).getMaterial(0).getId();
                var kit = slimeknights.tconstruct.library.tools.part.IMaterialItem.withMaterial(new ItemStack(slimeknights.tconstruct.tools.TinkerToolParts.repairKit.get()), headMaterial);
                candidates.add(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(rtool, kit)));
              } else if (id.contains("overslime") || id.contains("tasty")) {
                var rtool = pick.copy();
                var ts = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(rtool);
                ts.addModifier(id.contains("tasty") ? slimeknights.tconstruct.tools.data.ModifierIds.tasty : slimeknights.tconstruct.tools.TinkerModifiers.overslime.getId(), 1);
                ts.setDamage(30);
                ts.rebuildStats();
                ts.updateStack(rtool, false);
                String ingredientItem = id.contains("tasty") ? "tconstruct:bacon" : "tconstruct:" + id.substring(id.lastIndexOf('/') + 1).replace("_crafting_table", "_slime_bottle").replace("bottle_slime_bottle", "slime_bottle");
                if (!id.contains("tasty")) {
                  ingredientItem = "tconstruct:" + id.substring(id.lastIndexOf('/') + 1).split("_bottle")[0] + "_slime_bottle";
                }
                var item = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(ingredientItem)));
                candidates.add(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(rtool, item)));
              } else {
                // material recipes: fill every ingredient with its first item and try every material on all material items
                java.util.List<java.util.Optional<net.minecraft.world.item.crafting.Ingredient>> slots;
                int w, h;
                if (crafting instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) {
                  slots = shaped.getIngredients();
                  w = shaped.getWidth();
                  h = shaped.getHeight();
                } else {
                  slots = crafting.placementInfo().ingredients().stream().map(java.util.Optional::of).toList();
                  w = slots.size();
                  h = 1;
                }
                for (var material : slimeknights.tconstruct.library.materials.MaterialRegistry.getMaterials()) {
                  java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
                  for (var slot : slots) {
                    if (slot.isEmpty()) {
                      stacks.add(ItemStack.EMPTY);
                      continue;
                    }
                    var first = slot.get().items().findFirst();
                    if (first.isEmpty()) {
                      stacks.add(ItemStack.EMPTY);
                      continue;
                    }
                    var st = new ItemStack(first.get());
                    if (st.getItem() instanceof slimeknights.tconstruct.library.tools.part.IMaterialItem) {
                      st = slimeknights.tconstruct.library.tools.part.IMaterialItem.withMaterial(st, material.getIdentifier());
                    }
                    stacks.add(st);
                  }
                  candidates.add(net.minecraft.world.item.crafting.CraftingInput.of(w, h, stacks));
                }
              }
              String matched = null;
              for (var input : candidates) {
                if (crafting.matches(input, level) && !crafting.assemble(input).isEmpty()) {
                  matched = crafting.assemble(input).getItem().toString();
                  break;
                }
              }
              if (matched != null) {
                realOk.add(id + " -> " + matched);
              } else {
                realFailed.add(id + " (no input with data matched, tried " + candidates.size() + ")");
                var first = candidates.isEmpty() ? null : candidates.get(0);
                if (first != null) {
                  StringBuilder sb = new StringBuilder();
                  for (int i = 0; i < first.size(); i++) {
                    var st = first.getItem(i);
                    sb.append(st.isEmpty() ? "[empty]" : st.getItem().toString()).append(' ');
                  }
                  TConstruct.LOG.info("AUTOTEST:   {} first input: {} width {} height {}", id, sb, first.width(), first.height());
                }
                if (id.contains("overslime") || id.contains("tasty") || id.equals("tables/crafting_table_repair")) {
                  var tk = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.parse("tconstruct:modifiable/durability"));
                  TConstruct.LOG.info("AUTOTEST:   pickaxe in modifiable/durability {} ; matches with swapped order {}", pick.is(tk), first != null && first.size() == 2 && crafting.matches(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(first.getItem(1), first.getItem(0))), level));
                }
                if (crafting instanceof net.minecraft.world.item.crafting.ShapedRecipe sr) {
                  StringBuilder sb2 = new StringBuilder();
                  for (var slot : sr.getIngredients()) {
                    sb2.append(slot.map(i -> i.getClass().getSimpleName() + ":" + i.items().count()).orElse("-")).append(' ');
                  }
                  TConstruct.LOG.info("AUTOTEST:   {} slots {}", id, sb2);
                }
              }
            } catch (RuntimeException e) {
              realFailed.add(id + " (" + e + ")");
            }
          }
          for (String m : new String[] {"bronze", "constantan", "invar", "electrum", "pewter", "nicrosil", "iron", "copper"}) {
            TConstruct.LOG.info("AUTOTEST: material {} registered: {}", m, slimeknights.tconstruct.library.materials.MaterialRegistry.getMaterial(new slimeknights.tconstruct.library.materials.definition.MaterialId(slimeknights.tconstruct.TConstruct.getResource(m))) != slimeknights.tconstruct.library.materials.definition.IMaterial.UNKNOWN);
          }
          TConstruct.LOG.info("AUTOTEST: real item craft check ok {} failed {}", realOk.size(), realFailed.size());
          for (String r : realOk) {
            TConstruct.LOG.info("AUTOTEST: real item craft OK {}", r);
          }
          for (String r : realFailed) {
            TConstruct.LOG.info("AUTOTEST: real item craft FAILED {}", r);
          }
        }
        TConstruct.LOG.info("AUTOTEST: craft check ok {} failed {}", craftOk, craftFailed.size());
        // fluid container ingredient: a venom bucket (1000) and a venom bottle (250) must match their own amount, not the other one
        try {
          var ops = server.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
          for (int amount : new int[] {1000, 250}) {
            var json = com.google.gson.JsonParser.parseString("{\"fluid\":{\"amount\":" + amount + ",\"fluid\":\"tconstruct:venom\"}}");
            var ingredient = slimeknights.mantle.recipe.ingredient.FluidContainerIngredient.TYPE.codec().codec().parse(ops, json).getOrThrow();
            for (String item : new String[] {"tconstruct:venom_bucket", "tconstruct:venom_bottle", "minecraft:bucket"}) {
              var stack = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(item)));
              TConstruct.LOG.info("AUTOTEST: fluid container ingredient venom {} matches {} -> {}", amount, item, ingredient.test(stack));
              var dbg = slimeknights.neo.neoforge.capabilities.FluidCapabilities.findItem(stack);
              TConstruct.LOG.info("AUTOTEST:   handler {} tank {}", dbg == null ? "none" : dbg.getClass().getSimpleName(), dbg == null ? "-" : dbg.getFluidInTank(0));
              if (dbg != null) {
                var copy = slimeknights.neo.neoforge.capabilities.FluidCapabilities.findItem(stack.copyWithCount(1));
                var drained = copy.drain(1000, slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                TConstruct.LOG.info("AUTOTEST:   drained {} container after {} remainder {}", drained, copy.getContainer(), stack.getItem().getCraftingRemainder(stack));
              }
            }
          }
        } catch (RuntimeException e) {
          TConstruct.LOG.error("AUTOTEST: fluid container check failed", e);
        }
        for (String f : craftFailed) {
          TConstruct.LOG.info("AUTOTEST: craft check FAILED {}", f);
        }
        var ironRecipe = slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache.findRecipe(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
        var ironTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.parse("c:ingots/iron"));
        TConstruct.LOG.info("AUTOTEST: iron ingot is c:ingots/iron {} ; cache recipes {}", new ItemStack(net.minecraft.world.item.Items.IRON_INGOT).is(ironTag), slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache.getAllRecipes().size());
        for (var mr : slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache.getAllRecipes()) {
          if (mr.getMaterial().getId().toString().equals("tconstruct:iron")) {
            TConstruct.LOG.info("AUTOTEST: iron recipe {} ingredient {} test ingot {}", mr.getId(), mr.getIngredient(), mr.getIngredient().test(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT)));
          }
        }
        TConstruct.LOG.info("AUTOTEST: material for iron ingot: {}", ironRecipe == null ? null : ironRecipe.getMaterial());
        // part builder: 4 iron ingots + pattern -> pickaxe head
        var pbPos = player.blockPosition().relative(player.getDirection(), 2).relative(player.getDirection().getClockWise(), 1);
        if (level.getBlockEntity(pbPos) instanceof slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity pb) {
          pb.setItem(slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity.MATERIAL_SLOT, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4));
          pb.setItem(slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity.PATTERN_SLOT, new ItemStack(slimeknights.tconstruct.tables.TinkerTables.pattern.get()));
          TConstruct.LOG.info("AUTOTEST: part builder buttons {}", pb.getSortedButtons().size());
          pb.selectRecipe(new slimeknights.tconstruct.library.recipe.partbuilder.Pattern("tconstruct", "pick_head"));
          ItemStack head = pb.calcResult(player);
          TConstruct.LOG.info("AUTOTEST: part builder result {} recipe {}", head, pb.getPartRecipe() == null ? null : pb.getPartRecipe().getPattern());
        } else {
          TConstruct.LOG.info("AUTOTEST: no part builder at {}", pbPos);
        }
        // tinker station: pick head + handle + binding -> pickaxe
        var tsPos = player.blockPosition().relative(player.getDirection(), 2);
        if (level.getBlockEntity(tsPos) instanceof slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity ts) {
          var ironId = (slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.iron;
          var woodId = (slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.wood;
          ts.setItem(1, slimeknights.tconstruct.tools.TinkerToolParts.pickHead.get().withMaterial(ironId));
          ts.setItem(2, slimeknights.tconstruct.tools.TinkerToolParts.toolHandle.get().withMaterial(woodId));
          ts.setItem(3, slimeknights.tconstruct.tools.TinkerToolParts.toolBinding.get().withMaterial(ironId));
          ItemStack built = ts.calcResult(player);
          // modifier: put the pickaxe in the tool slot and redstone as input
          ts.setItem(1, ItemStack.EMPTY);
          ts.setItem(2, ItemStack.EMPTY);
          ts.setItem(3, ItemStack.EMPTY);
          ts.setItem(slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity.TINKER_SLOT, built.copy());
          ts.setItem(1, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 1));
          ItemStack modified = ts.calcResult(player);
          TConstruct.LOG.info("AUTOTEST: modifier result {} modifiers {}", modified, modified.isEmpty() ? null : slimeknights.tconstruct.library.tools.nbt.ToolStack.from(modified).getModifierList());
          TConstruct.LOG.info("AUTOTEST: tinker station result {} materials {}", built, built.isEmpty() ? null : slimeknights.tconstruct.library.tools.nbt.ToolStack.from(built).getMaterials().getList());
        } else {
          TConstruct.LOG.info("AUTOTEST: no tinker station at {}", tsPos);
        }
        // smeltery data
        var recipeList = server.getRecipeManager().getRecipes();
        long melting = recipeList.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe).count();
        long casting = recipeList.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.casting.ICastingRecipe).count();
        long alloying = recipeList.stream().filter(r -> r.value() instanceof slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe).count();
        TConstruct.LOG.info("AUTOTEST: smeltery recipes melting {} casting {} alloying {}", melting, casting, alloying);
        TConstruct.LOG.info("AUTOTEST: molten iron fluid {} type temperature {} block {} bucket {}", slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(),
          slimeknights.neo.neoforge.fluids.FluidType.of(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get()).getTemperature(),
          slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.getBlock(), slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.asItem());
        var meltRecipe = slimeknights.tconstruct.library.recipe.melting.MeltingRecipeLookup.findResult(net.minecraft.world.item.Items.IRON_INGOT, 1000);
        TConstruct.LOG.info("AUTOTEST: melting iron ingot -> {}", meltRecipe);
        TConstruct.LOG.info("AUTOTEST: melter {} smeltery controller {} casting table {}", slimeknights.tconstruct.smeltery.TinkerSmeltery.melter, slimeknights.tconstruct.smeltery.TinkerSmeltery.smeltery, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedTable);
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: gameplay test failed", t);
      }
    });
  }

  private static void meltDebug(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null || meltPos == null) {
      return;
    }
    server.execute(() -> {
      var level = server.getPlayerList().getPlayers().get(0).level();
      var state = level.getBlockState(meltPos);
      if (level.getBlockEntity(meltPos) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity melter) {
        var fuel = melter.getFuelModule();
        var mod = melter.getItemHandler().getModule(0);
        TConstruct.LOG.info("AUTOTEST: melting module stack {} current {} required {} temp {} tank {}", mod == null ? null : mod.getStack(), mod == null ? -1 : mod.getCurrentTime(), mod == null ? -1 : mod.getRequiredTime(), mod == null ? -1 : mod.getRequiredTemp(), melter.getTank().getFluid());
        TConstruct.LOG.info("AUTOTEST: melter debug state {} hasFuel {} temp {} rate {} below {}", state, fuel.hasFuel(), fuel.getTemperature(), fuel.getRate(), level.getBlockState(meltPos.below()));
      } else {
        TConstruct.LOG.info("AUTOTEST: melter debug: no block entity, state {}", state);
      }
    });
  }

  private static net.minecraft.core.BlockPos castPos;
  private static net.minecraft.core.BlockPos meltPos;

  /** Fills a casting table with molten iron and an ingot cast, the result is read a few seconds later */
  private static void castTest(Minecraft mc, boolean start) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      try {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = player.level();
        if (start) {
          castPos = player.blockPosition().relative(player.getDirection(), 2);
          level.setBlock(castPos, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedTable.get().defaultBlockState(), 3);
          var be = (slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity) level.getBlockEntity(castPos);
          be.setItem(slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity.INPUT, new ItemStack(slimeknights.tconstruct.smeltery.TinkerSmeltery.ingotCast.get()));
          player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(castPos));
          int filled = be.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 90), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
          TConstruct.LOG.info("AUTOTEST: casting table filled {} mB, cast {}, tank {}", filled, be.getItem(0), be.getTank().getFluid());
          // melter on top of a tank full of lava, with iron ingots inside
          meltPos = castPos.relative(player.getDirection().getClockWise(), 2).above(1);
          level.setBlock(meltPos.below(), slimeknights.tconstruct.smeltery.TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
          level.setBlock(meltPos, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.ControllerBlock.IN_STRUCTURE, true), 3);
          var tankBe = (slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity) level.getBlockEntity(meltPos.below());
          tankBe.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
          var melter = (slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity) level.getBlockEntity(meltPos);
          ItemStack left = melter.getItemHandler().insertItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4), false);
          TConstruct.LOG.info("AUTOTEST: fuels known {} lava fuel {} isFuel {}", slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.getAll().size(), slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.findFuel(net.minecraft.world.level.material.Fluids.LAVA), slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.isFuel(net.minecraft.world.level.material.Fluids.LAVA));
          TConstruct.LOG.info("AUTOTEST: melter loaded, remainder {}, fuel tank {}", left, tankBe.getTank().getFluid());
        } else {
          var melterNow = (slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity) level.getBlockEntity(meltPos);
          if (melterNow != null) {
            var handler = melterNow.getFluidHandler(null);
            TConstruct.LOG.info("AUTOTEST: melter fluid {} items {}", handler == null ? null : handler.getFluidInTank(0), melterNow.getItemHandler().getStackInSlot(0));
          }
          var be = (slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity) level.getBlockEntity(castPos);
          TConstruct.LOG.info("AUTOTEST: casting result: input {} output {} tank {}", be.getItem(0), be.getItem(1), be.getTank().getFluid());
        }
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: cast test failed", t);
      }
    });
  }

  /** Iron head, wooden handle, iron binding */
  private static ItemStack testPickaxe() {
    slimeknights.tconstruct.library.materials.definition.MaterialVariant iron = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.iron);
    slimeknights.tconstruct.library.materials.definition.MaterialVariant wood = slimeknights.tconstruct.library.materials.definition.MaterialVariant.of((slimeknights.tconstruct.library.materials.definition.MaterialVariantId) slimeknights.tconstruct.tools.data.material.MaterialIds.wood);
    return slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(TinkerTools.pickaxe.get(), slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(iron, wood, iron));
  }

  static void init() {
    ClientTickEvents.END_CLIENT_TICK.register(DevAutoTest::onTick);
  }

  private static void onTick(Minecraft mc) {
    tick++;
    if (tick % 200 == 0 && mc.level == null) {
      TConstruct.LOG.info("AUTOTEST: tick {} screen {}", tick, mc.gui.screen());
    }
    // snapshots ask before they convert a world of an older version: take a picture of that dialog and accept without backup (test world only)
    if (mc.level == null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen backupScreen && backupScreen != lastBackupScreen) {
      lastBackupScreen = backupScreen;
      TConstruct.LOG.info("AUTOTEST: backup confirm screen shown, taking a picture and accepting");
      Screenshot.grab(mc, false);
      try {
        var field = net.minecraft.client.gui.screens.BackupConfirmScreen.class.getDeclaredField("onProceed");
        field.setAccessible(true);
        ((net.minecraft.client.gui.screens.BackupConfirmScreen.Listener) field.get(backupScreen)).proceed(false, false);
      } catch (ReflectiveOperationException e) {
        TConstruct.LOG.error("AUTOTEST: could not accept the backup dialog", e);
      }
      return;
    }
    if (!opened && mc.level == null && mc.gui.screen() != null && tick > 300) {
      opened = true;
      TConstruct.LOG.info("AUTOTEST: opening world");
      mc.createWorldOpenFlows().openWorld("TestWelt", () -> TConstruct.LOG.error("AUTOTEST: could not open world"));
      return;
    }
    if (mc.player == null || mc.level == null) {
      if (tick > 6000) {
        TConstruct.LOG.error("AUTOTEST: timeout before joining");
        mc.stop();
      }
      return;
    }
    if (TestPlatform.scenario() != null) {
      TestPlatform.tick(mc);
      return;
    }
    inWorldTicks++;
    if (inWorldTicks == 60) {
      TConstruct.LOG.info("AUTOTEST: joined world, running commands");
      var server = mc.getSingleplayerServer();
      if (server != null) {
        server.execute(() -> {
          var player = server.getPlayerList().getPlayers().get(0);
          player.getInventory().add(new ItemStack(TinkerTables.craftingStation.get()));
          player.getInventory().add(new ItemStack(TinkerTables.tinkerStation.get()));
          player.getInventory().add(new ItemStack(TinkerTables.partBuilder.get()));
          player.getInventory().add(testPickaxe());
        });
      }
    }
    if (inWorldTicks == 80) {
      placeTables(mc);
    }
    // open each table in turn through the integrated server and take a screenshot of the opened screen
    if (false && inWorldTicks == 100) {
      openTable(mc, 0);
    }
    if (false && inWorldTicks == 150) {
      TConstruct.LOG.info("AUTOTEST: screen {}", mc.gui.screen());
      Screenshot.grab(mc, false);
    }
    if (false && inWorldTicks == 190) {
      mc.gui.setScreen(null);
      openTable(mc, 1);
    }
    if (false && inWorldTicks == 240) {
      TConstruct.LOG.info("AUTOTEST: screen {}", mc.gui.screen());
      Screenshot.grab(mc, false);
    }
    if (false && inWorldTicks == 280) {
      mc.gui.setScreen(null);
      openTable(mc, 2);
    }
    if (false && inWorldTicks == 330) {
      TConstruct.LOG.info("AUTOTEST: screen {}", mc.gui.screen());
      Screenshot.grab(mc, false);
    }
    if (inWorldTicks == 360) {
      gameplayTest(mc);
    }
    if (inWorldTicks == 395) {
      castTest(mc, true);
    }
    if (inWorldTicks == 440 || inWorldTicks == 520) {
      meltDebug(mc);
    }
    if (inWorldTicks == 900) {
      castTest(mc, false);
    }
    if (inWorldTicks == 420) {
      FluidEffectAutoTest.run(mc);
    }
    if (inWorldTicks == 385) {
      var srv = mc.getSingleplayerServer();
      if (srv != null) {
        srv.execute(() -> srv.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true));
      }
    }
    if (inWorldTicks == 430) {
      mc.getWindow().setGuiScale(4);
      mc.resizeGui();
    }
    if (inWorldTicks == 460) {
      TConstruct.LOG.info("AUTOTEST: zoomed hotbar screenshot, gui scale {}", mc.getWindow().getGuiScale());
      Screenshot.grab(mc, false);
    }
    if (inWorldTicks == 470) {
      mc.getWindow().setGuiScale(2);
      mc.resizeGui();
    }
    if (inWorldTicks == 405) {
      try {
        ItemStack tank = testPickaxe();
        var tool = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(tank);
        tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct:tank"), 2);
        tool.updateStack(tank);
        var handler = slimeknights.neo.neoforge.capabilities.FluidCapabilities.findItem(tank);
        TConstruct.LOG.info("AUTOTEST: tank handler {} capacity {}", handler, handler == null ? -1 : handler.getTankCapacity(0));
        if (handler != null) {
          int filled = handler.fill(new slimeknights.neo.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1500), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
          var after = slimeknights.neo.neoforge.capabilities.FluidCapabilities.findItem(tank);
          TConstruct.LOG.info("AUTOTEST: tank filled {} contents {}", filled, after == null ? null : after.getFluidInTank(0));
          var srv = mc.getSingleplayerServer();
          if (srv != null) {
            srv.execute(() -> {
              var pl = srv.getPlayerList().getPlayers().get(0);
              pl.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tank);
              for (String id : new String[] {"molten_iron_bucket", "molten_gold_bucket", "blazing_blood_bucket", "honey_bucket", "copper_can", "seared_fuel_tank"}) {
                pl.getInventory().add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(TConstruct.getResource(id))));
              }
              java.util.List<ItemStack> tankItems = new java.util.ArrayList<>();
              slimeknights.tconstruct.smeltery.item.TankItem.addFilledVariants(st -> {
                String sub = slimeknights.tconstruct.smeltery.item.TankItem.getSubtype(st);
                String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                if ((path.equals("seared_lantern") && sub.equals("minecraft:lava")) || (path.equals("seared_fuel_tank") && sub.equals("minecraft:lava")) || (path.equals("seared_ingot_tank") && sub.equals("tconstruct:molten_iron"))) tankItems.add(st);
              });
              for (int i = 0; i < tankItems.size() && i < 3; i++) pl.getInventory().setItem(6 + i, tankItems.get(i));
              TConstruct.LOG.info("AUTOTEST: filled tank items {}", tankItems.size());
            });
          }
        }
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: tank test failed", t);
      }
    }
    if (inWorldTicks == 400) {
      mc.gui.setScreen(null);
      var server = mc.getSingleplayerServer();
      if (server != null) {
        server.execute(() -> server.getPlayerList().getPlayers().get(0).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, testPickaxe()));
      }
    }
    if (inWorldTicks == 440) {
      Screenshot.grab(mc, false);
      mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
    }
    if (inWorldTicks == 470) {
      Screenshot.grab(mc, false);
    }
    if (inWorldTicks == 940) {
      SmelteryAutoTest.build(mc);
    }
    if (inWorldTicks == 1040) {
      SmelteryAutoTest.check(mc, true);
    }
    if (inWorldTicks == 1100) {
      SmelteryAutoTest.transfer(mc);
    }
    if (inWorldTicks == 1300) {
      SmelteryAutoTest.pour(mc);
    }
    if (inWorldTicks == 1300 || inWorldTicks == 1700) {
      SmelteryAutoTest.check(mc, false);
    }
    if (inWorldTicks == 1705) {
      mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
      SmelteryAutoTest.lookAtSmeltery(mc);
    }
    if (inWorldTicks == 1715) {
      Screenshot.grab(mc, false);
      SmelteryAutoTest.openScreen(mc);
    }
    if (inWorldTicks == 1735) {
      TConstruct.LOG.info("AUTOTEST: smeltery screen {}", mc.gui.screen());
      SmelteryAutoTest.clientCheck(mc);
      Screenshot.grab(mc, false);
    }
    if (inWorldTicks == 1725) {
      var srv = mc.getSingleplayerServer();
      if (srv != null && SmelteryAutoTest.controllerPos != null) {
        srv.execute(() -> {
          var lvl = srv.getPlayerList().getPlayers().get(0).level();
          if (lvl.getBlockEntity(SmelteryAutoTest.controllerPos) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity sbe) {
            for (var tp : sbe.getStructure().getTanks()) {
              if (lvl.getBlockEntity(tp) instanceof slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity tb) {
                tb.getTank().fill(new slimeknights.neo.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 4000), slimeknights.neo.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                TConstruct.LOG.info("AUTOTEST: refueled {} -> {}", tp, tb.getTank().getFluid());
              }
            }
          }
        });
      }
    }
    if (inWorldTicks == 1740) {
      try {
        org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(mc.getWindow().handle(), 8f, 8f);
      } catch (Throwable t) {
        TConstruct.LOG.warn("AUTOTEST: mouse warp failed {}", t.toString());
      }
    }
    if (inWorldTicks == 1750) {
      SmelteryAutoTest.clientCheck(mc);
      Screenshot.grab(mc, false);
    }
    if (inWorldTicks == 1760) {
      TConstruct.LOG.info("AUTOTEST: done");
      mc.stop();
    }
  }
}
