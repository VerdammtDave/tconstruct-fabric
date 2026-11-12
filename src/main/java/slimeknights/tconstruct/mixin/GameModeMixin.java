package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import slimeknights.tconstruct.tools.logic.BlockBreaker;

/** Tracks which player breaks a block */
@Mixin(ServerPlayerGameMode.class)
public abstract class GameModeMixin {
  @Shadow
  protected ServerPlayer player;

  @WrapMethod(method = "destroyBlock")
  private boolean tconstruct$breaker(BlockPos pos, Operation<Boolean> original) {
    ServerPlayer previous = BlockBreaker.CURRENT.get();
    BlockBreaker.CURRENT.set(player);
    try {
      return original.call(pos);
    } finally {
      BlockBreaker.CURRENT.set(previous);
    }
  }
}
