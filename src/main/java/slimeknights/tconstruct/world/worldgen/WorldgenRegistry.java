package slimeknights.tconstruct.world.worldgen;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.worldgen.trees.ExtraRootVariantPlacer;
import slimeknights.tconstruct.world.worldgen.trees.LeaveVineDecorator;
import slimeknights.tconstruct.world.worldgen.trees.SlimeFungusFeature;
import slimeknights.tconstruct.world.worldgen.trees.SlimeTreeFeature;

/** Registers the worldgen types of the mod (feature types, tree parts, structure types) into the vanilla registries */
public final class WorldgenRegistry {
  private WorldgenRegistry() {}

  /** Root placer with extra variants, used by the ender slime trees */
  public static final RootPlacerType<ExtraRootVariantPlacer> EXTRA_ROOT_VARIANT_PLACER = new RootPlacerType<>(ExtraRootVariantPlacer.CODEC);
  /** Decorator hanging vines from leaves */
  public static final TreeDecoratorType<LeaveVineDecorator> LEAVE_VINE_DECORATOR = new TreeDecoratorType<>(LeaveVineDecorator.CODEC);

  /** Structure type and piece of the slime islands */
  public static final net.minecraft.world.level.levelgen.structure.StructureType<slimeknights.tconstruct.world.worldgen.islands.IslandStructure> ISLAND_STRUCTURE = () -> slimeknights.tconstruct.world.worldgen.islands.IslandStructure.CODEC;
  public static final net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType ISLAND_PIECE = slimeknights.tconstruct.world.worldgen.islands.IslandPiece::new;

  /** Registers everything, must run before the registries are frozen */
  public static void init() {
    Registry.register(BuiltInRegistries.ROOT_PLACER_TYPE, TConstruct.getResource("extra_root_variants"), EXTRA_ROOT_VARIANT_PLACER);
    Registry.register(BuiltInRegistries.TREE_DECORATOR_TYPE, TConstruct.getResource("leave_vines"), LEAVE_VINE_DECORATOR);
    Registry.register(BuiltInRegistries.FEATURE_TYPE, TConstruct.getResource("slime_tree"), SlimeTreeFeature.CODEC);
    Registry.register(BuiltInRegistries.FEATURE_TYPE, TConstruct.getResource("slime_fungus"), SlimeFungusFeature.CODEC);
    Registry.register(BuiltInRegistries.STRUCTURE_TYPE, TConstruct.getResource("island"), ISLAND_STRUCTURE);
    Registry.register(BuiltInRegistries.STRUCTURE_PIECE, TConstruct.getResource("island"), ISLAND_PIECE);
  }
}
