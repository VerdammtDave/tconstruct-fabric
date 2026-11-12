package slimeknights.tconstruct.shared.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Dispenser behavior that places a block
 */
public class PlaceBlockDispenserBehavior extends OptionalDispenseItemBehavior {
  public static PlaceBlockDispenserBehavior INSTANCE = new PlaceBlockDispenserBehavior();

  private PlaceBlockDispenserBehavior() {}

  @Override
  protected ItemStack execute(BlockSource source, ItemStack stack) {
    Level level = source.level();
    BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
    if (level.isEmptyBlock(target) && stack.getItem() instanceof BlockItem blockItem) {
      if (!level.isClientSide()) {
        Block block = blockItem.getBlock();
        // could use getPlacementState, but that requires a context, not worth creating
        BlockState state = block.defaultBlockState();
        level.setBlock(target, state, Block.UPDATE_ALL);
        if (level.getBlockState(target).is(block)) {
          BlockItem.updateCustomBlockEntityTag(level, null, target, stack);
          block.setPlacedBy(level, target, state, null, stack);
        }
        level.gameEvent(null, GameEvent.BLOCK_PLACE, target);
        net.minecraft.world.level.block.sounds.BlockSoundSet soundSet = state.getSounds(level);
        soundSet.placeSound().ifPresent(placeSound -> level.playSound(null, target, placeSound.value(), SoundSource.BLOCKS, (soundSet.volume() + 1.0F) / 2.0F, soundSet.pitch() * 0.8F));
      }
      stack.shrink(1);
      this.setSuccess(true);
    }
    return stack;
  }
}
