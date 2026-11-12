package slimeknights.tconstruct.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class CrystalClusterBlock extends AmethystClusterBlock {
  private final SoundEvent chimeSound;
  public CrystalClusterBlock(SoundEvent chimeSound, int height, int width, Properties props) {
    super(height, width, props);
    this.chimeSound = chimeSound;
  }

  @Override
  public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
    if (!level.isClientSide()) {
      BlockPos pos = hit.getBlockPos();
      slimeknights.tconstruct.library.utils.BlockSounds.play(level, pos, state, slimeknights.tconstruct.library.utils.BlockSounds.Type.HIT, 1.0F, 0.5F + level.getRandom().nextFloat() * 1.2F);
      level.playSound(null, pos, chimeSound, SoundSource.BLOCKS, 1.0F, 0.5F + level.getRandom().nextFloat() * 1.2F);
    }
  }
}
