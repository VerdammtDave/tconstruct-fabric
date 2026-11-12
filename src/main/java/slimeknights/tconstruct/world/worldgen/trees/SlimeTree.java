package slimeknights.tconstruct.world.worldgen.trees;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.Feature;
import slimeknights.tconstruct.world.TinkerStructures;
import slimeknights.tconstruct.world.block.FoliageType;

/** Tree grower for the slime saplings, the trees themselves are features in the data pack */
public class SlimeTree {
  private final TreeGrower treeGrower;

  public SlimeTree(FoliageType foliageType) {
    this.treeGrower = switch (foliageType) {
      case EARTH -> grower("earth_slime", TinkerStructures.earthSlimeTree);
      case SKY -> grower("sky_slime", TinkerStructures.skySlimeTree);
      case ENDER -> grower("ender_slime", TinkerStructures.enderSlimeTreeTall);
      case BLOOD -> grower("blood_slime", TinkerStructures.bloodSlimeFungus);
      case ICHOR -> grower("ichor_slime", TinkerStructures.ichorSlimeFungus);
    };
  }

  private static TreeGrower grower(String name, ResourceKey<Feature> tree) {
    return new TreeGrower(name, WeightedList.of(tree), WeightedList.of(), WeightedList.of(), tree);
  }

  public TreeGrower getTreeGrower() {
    return treeGrower;
  }
}
