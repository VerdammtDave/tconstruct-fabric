package slimeknights.tconstruct.library.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Helpers to play the sounds of a block, 26.4 turned SoundType into the data driven BlockSoundSet */
public final class BlockSounds {
  private BlockSounds() {}

  /** Which sound of the set to play */
  public enum Type { PLACE, BREAK, STEP, HIT, FALL }

  /** Sound of the given type, empty for blocks without that sound */
  public static Optional<Holder<SoundEvent>> sound(BlockSoundSet set, Type type) {
    return switch (type) {
      case PLACE -> set.placeSound();
      case BREAK -> set.breakSound();
      case STEP -> set.stepSound();
      case HIT -> set.hitSound();
      case FALL -> set.fallSound();
    };
  }

  /** Plays a sound of the block state at the position with the given volume and pitch, nothing happens if the block has no such sound */
  public static void play(Level level, BlockPos pos, BlockState state, Type type, float volume, float pitch) {
    sound(state.getSounds(level), type).ifPresent(sound -> level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, volume, pitch));
  }
}
