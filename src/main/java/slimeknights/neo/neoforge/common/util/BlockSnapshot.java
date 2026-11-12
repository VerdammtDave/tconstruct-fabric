package slimeknights.neo.neoforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/** Snapshot of a block before a change. */
public record BlockSnapshot(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos, BlockState state) {
  public static BlockSnapshot create(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos) {
    return new BlockSnapshot(dimension, level, pos.immutable(), level.getBlockState(pos));
  }

  public BlockState getState() {
    return state;
  }

  public BlockPos getPos() {
    return pos;
  }
}
