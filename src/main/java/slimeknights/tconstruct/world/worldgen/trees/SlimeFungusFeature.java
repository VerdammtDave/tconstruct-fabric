package slimeknights.tconstruct.world.worldgen.trees;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Slime variant of the huge fungus: grows on a block tag instead of one nylium block */
public record SlimeFungusFeature(TagKey<Block> validBase, BlockState stemState, BlockState hatState, BlockState decorState, BlockPredicate replaceableBlocks, boolean planted) implements Feature {
  public static final MapCodec<SlimeFungusFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
    TagKey.codec(Registries.BLOCK).fieldOf("valid_base").forGetter(SlimeFungusFeature::validBase),
    BlockState.CODEC.fieldOf("stem_state").forGetter(SlimeFungusFeature::stemState),
    BlockState.CODEC.fieldOf("hat_state").forGetter(SlimeFungusFeature::hatState),
    BlockState.CODEC.fieldOf("decor_state").forGetter(SlimeFungusFeature::decorState),
    BlockPredicate.CODEC.fieldOf("replaceable_blocks").forGetter(SlimeFungusFeature::replaceableBlocks),
    Codec.BOOL.fieldOf("planted").orElse(false).forGetter(SlimeFungusFeature::planted)
  ).apply(instance, SlimeFungusFeature::new));

  @Override
  public MapCodec<SlimeFungusFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
    // must be on the right ground
    if (!level.getBlockState(pos.below()).is(validBase)) {
      return false;
    }
    // ensure not too tall
    int height = Mth.nextInt(random, 4, 13);
    if (random.nextInt(12) == 0) {
      height *= 2;
    }
    if (!planted && pos.getY() + height + 1 >= generator.getGenDepth()) {
      return false;
    }
    // actual generation
    boolean huge = !planted && random.nextFloat() < 0.06F;
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 4);
    placeStem(level, random, pos, height, huge);
    placeHat(level, random, pos, height, huge);
    return true;
  }

  private boolean isReplaceable(WorldGenLevel level, BlockPos pos, boolean checkNonReplaceablePlants) {
    if (level.isStateAtPosition(pos, BlockBehaviour.BlockStateBase::canBeReplaced)) {
      return true;
    }
    return checkNonReplaceablePlants && replaceableBlocks.test(level, pos);
  }

  private void placeStem(WorldGenLevel level, RandomSource random, BlockPos surfaceOrigin, int totalHeight, boolean isHuge) {
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    int stemRadius = isHuge ? 1 : 0;
    for (int dx = -stemRadius; dx <= stemRadius; dx++) {
      for (int dz = -stemRadius; dz <= stemRadius; dz++) {
        boolean cornerOfHugeStem = isHuge && Mth.abs(dx) == stemRadius && Mth.abs(dz) == stemRadius;
        for (int dy = 0; dy < totalHeight; dy++) {
          blockPos.setWithOffset(surfaceOrigin, dx, dy, dz);
          if (isReplaceable(level, blockPos, true)) {
            if (planted) {
              if (!level.getBlockState(blockPos.below()).isAir()) {
                level.destroyBlock(blockPos, true);
              }
              level.setBlock(blockPos, stemState, 3);
            } else if (cornerOfHugeStem) {
              if (random.nextFloat() < 0.1F) {
                setBlock(level, blockPos, stemState);
              }
            } else {
              setBlock(level, blockPos, stemState);
            }
          }
        }
      }
    }
  }

  private void placeHat(WorldGenLevel level, RandomSource random, BlockPos surfaceOrigin, int totalHeight, boolean isHuge) {
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    boolean placeVines = hatState.is(Blocks.NETHER_WART_BLOCK);
    int hatHeight = Math.min(random.nextInt(1 + totalHeight / 3) + 5, totalHeight);
    int hatStartY = totalHeight - hatHeight;

    for (int dy = hatStartY; dy <= totalHeight; dy++) {
      int radius = dy < totalHeight - random.nextInt(3) ? 2 : 1;
      if (hatHeight > 8 && dy < hatStartY + 4) {
        radius = 3;
      }
      if (isHuge) {
        radius++;
      }
      for (int dx = -radius; dx <= radius; dx++) {
        for (int dz = -radius; dz <= radius; dz++) {
          boolean isEdgeX = dx == -radius || dx == radius;
          boolean isEdgeZ = dz == -radius || dz == radius;
          boolean inside = !isEdgeX && !isEdgeZ && dy != totalHeight;
          boolean corner = isEdgeX && isEdgeZ;
          boolean isHatBottom = dy < hatStartY + 3;
          blockPos.setWithOffset(surfaceOrigin, dx, dy, dz);
          if (isReplaceable(level, blockPos, false)) {
            if (planted && !level.getBlockState(blockPos.below()).isAir()) {
              level.destroyBlock(blockPos, true);
            }
            if (isHatBottom) {
              if (!inside) {
                placeHatDropBlock(level, random, blockPos, placeVines);
              }
            } else if (inside) {
              placeHatBlock(level, random, blockPos, 0.1F, 0.2F, placeVines ? 0.1F : 0.0F);
            } else if (corner) {
              placeHatBlock(level, random, blockPos, 0.01F, 0.7F, placeVines ? 0.083F : 0.0F);
            } else {
              placeHatBlock(level, random, blockPos, 5.0E-4F, 0.98F, placeVines ? 0.07F : 0.0F);
            }
          }
        }
      }
    }
  }

  private void placeHatBlock(LevelAccessor level, RandomSource random, BlockPos.MutableBlockPos blockPos, float decorBlockProbability, float hatBlockProbability, float vinesProbability) {
    if (random.nextFloat() < decorBlockProbability) {
      setBlock(level, blockPos, decorState);
    } else if (random.nextFloat() < hatBlockProbability) {
      setBlock(level, blockPos, hatState);
      if (random.nextFloat() < vinesProbability) {
        tryPlaceWeepingVines(blockPos, level, random);
      }
    }
  }

  private void placeHatDropBlock(LevelAccessor level, RandomSource random, BlockPos blockPos, boolean placeVines) {
    if (level.getBlockState(blockPos.below()).is(hatState.getBlock())) {
      setBlock(level, blockPos, hatState);
    } else if (random.nextFloat() < 0.15) {
      setBlock(level, blockPos, hatState);
      if (placeVines && random.nextInt(11) == 0) {
        tryPlaceWeepingVines(blockPos, level, random);
      }
    }
  }

  /** Hangs a column of weeping vines below a wart block, a small replacement for the vanilla helper */
  private static void tryPlaceWeepingVines(BlockPos hatBlockPos, LevelAccessor level, RandomSource random) {
    BlockPos.MutableBlockPos placePos = hatBlockPos.mutable().move(Direction.DOWN);
    if (level.isEmptyBlock(placePos)) {
      int goalVineHeight = Mth.nextInt(random, 1, 5);
      if (random.nextInt(7) == 0) {
        goalVineHeight *= 2;
      }
      for (int i = 0; i < goalVineHeight && level.isEmptyBlock(placePos); i++) {
        boolean last = i == goalVineHeight - 1 || !level.isEmptyBlock(placePos.below());
        level.setBlock(placePos, (last ? Blocks.WEEPING_VINES : Blocks.WEEPING_VINES_PLANT).defaultBlockState(), 2);
        placePos.move(Direction.DOWN);
      }
    }
  }
}
