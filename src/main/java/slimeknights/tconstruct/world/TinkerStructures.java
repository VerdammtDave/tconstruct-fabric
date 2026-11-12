package slimeknights.tconstruct.world;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import slimeknights.tconstruct.TConstruct;

/** Keys of all worldgen content: trees (features) and island structures. */
public final class TinkerStructures {
  private TinkerStructures() {}

  private static ResourceKey<Feature> feature(String name) {
    return ResourceKey.create(Registries.FEATURE, TConstruct.getResource(name));
  }

  private static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String name) {
    return ResourceKey.create(registry, TConstruct.getResource(name));
  }

  /* Greenheart trees */
  public static final ResourceKey<Feature> earthSlimeTree = feature("earth_slime_tree");
  public static final ResourceKey<Feature> earthSlimeIslandTree = feature("earth_slime_island_tree");
  /* Skyroot trees */
  public static final ResourceKey<Feature> skySlimeTree = feature("sky_slime_tree");
  public static final ResourceKey<Feature> skySlimeIslandTree = feature("sky_slime_island_tree");
  /* Enderslime trees */
  public static final ResourceKey<Feature> enderSlimeTree = feature("ender_slime_tree");
  public static final ResourceKey<Feature> enderSlimeTreeTall = feature("ender_slime_tree_tall");
  /* Bloodshroom trees */
  public static final ResourceKey<Feature> bloodSlimeFungus = feature("blood_slime_fungus");
  public static final ResourceKey<Feature> bloodSlimeIslandFungus = feature("blood_slime_island_fungus");
  /* Deprecated ichor tree */
  public static final ResourceKey<Feature> ichorSlimeFungus = feature("ichor_slime_fungus");

  /* Island structures */
  public static final ResourceKey<Structure> earthSlimeIsland = key(Registries.STRUCTURE, "earth_slime_island");
  public static final ResourceKey<Structure> skySlimeIsland = key(Registries.STRUCTURE, "sky_slime_island");
  public static final ResourceKey<Structure> oceanSkyslimeIsland = key(Registries.STRUCTURE, "ocean_skyslime_island");
  public static final ResourceKey<Structure> clayIsland = key(Registries.STRUCTURE, "clay_island");
  public static final ResourceKey<Structure> bloodIsland = key(Registries.STRUCTURE, "blood_island");
  public static final ResourceKey<Structure> endSlimeIsland = key(Registries.STRUCTURE, "end_slime_island");

  /* Island structure sets */
  public static final ResourceKey<StructureSet> overworldOceanIsland = key(Registries.STRUCTURE_SET, "overworld_ocean_island");
  public static final ResourceKey<StructureSet> overworldSkyIsland = key(Registries.STRUCTURE_SET, "overworld_sky_island");
  public static final ResourceKey<StructureSet> netherOceanIsland = key(Registries.STRUCTURE_SET, "nether_ocean_island");
  public static final ResourceKey<StructureSet> endSkyIsland = key(Registries.STRUCTURE_SET, "end_sky_island");
}
