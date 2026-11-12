package slimeknights.tconstruct.common;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import slimeknights.tconstruct.mixin.BlockEntityTypeAccessor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** Lets the mod add valid blocks to vanilla block entity types, replaces NeoForge's BlockEntityTypeAddBlocksEvent */
public final class BlockEntityTypeHelper {
  private BlockEntityTypeHelper() {}

  private static final List<Supplier<?>> PENDING_SIGNS = new ArrayList<>();

  /** Adds blocks to the valid set of the type, the blocks must already be registered */
  public static void addBlocks(BlockEntityType<?> type, Iterable<? extends Block> blocks) {
    BlockEntityTypeAccessor accessor = (BlockEntityTypeAccessor) type;
    Set<Block> merged = new HashSet<>(accessor.tconstruct$getValidBlocks());
    blocks.forEach(merged::add);
    accessor.tconstruct$setValidBlocks(merged);
  }

  /** Remembers sign blocks, applied by {@link #applySigns()} once everything is registered */
  public static void addSignBlocks(Supplier<?>... holders) {
    PENDING_SIGNS.addAll(List.of(holders));
  }

  /** Applies the remembered sign blocks to the sign block entity types */
  public static void applySigns() {
    List<Block> standing = new ArrayList<>();
    List<Block> hanging = new ArrayList<>();
    for (Supplier<?> supplier : PENDING_SIGNS) {
      Block block = (Block) supplier.get();
      if (block instanceof CeilingHangingSignBlock || block instanceof WallHangingSignBlock) {
        hanging.add(block);
      } else {
        standing.add(block);
      }
    }
    addBlocks(net.minecraft.world.level.block.entity.BlockEntityTypes.SIGN, standing);
    addBlocks(net.minecraft.world.level.block.entity.BlockEntityTypes.HANGING_SIGN, hanging);
    PENDING_SIGNS.clear();
  }
}
