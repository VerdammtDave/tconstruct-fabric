package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.world.entity.SlimePlacementPredicate;

/** Lets vanilla slimes also spawn on earth slime grass, the replacement for NeoForge's spawn placement OR operation */
@Mixin(Slime.class)
public abstract class SlimeSpawnMixin {
  @ModifyReturnValue(method = "checkSlimeSpawnRules", at = @At("RETURN"))
  private static boolean tconstruct$earthSlimeSpawn(boolean original, EntityType<Slime> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
    if (original || !(level instanceof ServerLevelAccessor serverLevel)) {
      return original;
    }
    return new SlimePlacementPredicate<Slime>(TinkerTags.Blocks.EARTH_SLIME_SPAWN).test(type, serverLevel, reason, pos, random);
  }
}
