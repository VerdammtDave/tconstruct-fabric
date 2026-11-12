package slimeknights.tconstruct.world.worldgen;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.TinkerWorld;

import java.util.function.Predicate;

/** Adds the ores, geodes and mob spawns to the vanilla biomes, the replacement for the NeoForge biome modifiers */
public final class WorldgenBiomes {
  private WorldgenBiomes() {}

  private static ResourceKey<PlacedFeature> placed(String name) {
    return ResourceKey.create(Registries.PLACED_FEATURE, TConstruct.getResource(name));
  }

  private static Predicate<BiomeSelectionContext> tag(TagKey<Biome> tag) {
    return BiomeSelectors.tag(tag);
  }

  private static TagKey<Biome> commonTag(String name) {
    return TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", name));
  }

  /** Registers all modifications, call after the entity types are registered */
  public static void init() {
    // cobalt ore in the nether
    for (String name : new String[] {"cobalt_ore_small", "cobalt_ore_large"}) {
      BiomeModifications.addFeature(tag(BiomeTags.IS_NETHER), GenerationStep.Decoration.UNDERGROUND_DECORATION, placed(name));
    }
    // geodes
    BiomeModifications.addFeature(tag(BiomeTags.IS_OVERWORLD), GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("earth_geode"));
    Predicate<BiomeSelectionContext> dry = tag(BiomeTags.IS_OVERWORLD).and(tag(BiomeTags.IS_OCEAN).or(tag(BiomeTags.IS_DEEP_OCEAN)).or(tag(BiomeTags.IS_BEACH)).or(tag(BiomeTags.IS_RIVER)).negate());
    BiomeModifications.addFeature(dry, GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("sky_geode"));
    BiomeModifications.addFeature(tag(BiomeTags.IS_NETHER), GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("ichor_geode"));
    BiomeModifications.addFeature(tag(BiomeTags.IS_END).and(BiomeSelectors.excludeByKey(Biomes.THE_END)), GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("ender_geode"));
    // mob spawns
    BiomeModifications.addSpawn(tag(BiomeTags.IS_END), MobCategory.MONSTER, TinkerWorld.enderSlimeEntity.get(), 10, 2, 4);
    BiomeModifications.addSpawn(tag(BiomeTags.IS_OVERWORLD), MobCategory.MONSTER, TinkerWorld.skySlimeEntity.get(), 100, 2, 4);
    BiomeModifications.addSpawn(tag(BiomeTags.IS_OVERWORLD).and(tag(commonTag("no_default_monsters")).negate()), MobCategory.MONSTER, TinkerWorld.terracubeEntity.get(), 10, 2, 4);
  }
}
