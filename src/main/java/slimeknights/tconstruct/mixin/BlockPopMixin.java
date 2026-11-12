package slimeknights.tconstruct.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.level.BlockDropsEvent;
import slimeknights.tconstruct.tools.logic.BlockBreaker;

import java.util.ArrayList;

/** Fires BlockDropsEvent for the experience of blocks broken by a player, so modifiers can scale it */
@Mixin(Block.class)
public abstract class BlockPopMixin {
  @ModifyVariable(method = "popExperience", at = @At("HEAD"), argsOnly = true, ordinal = 0)
  private int tconstruct$xp(int amount, ServerLevel level, BlockPos pos) {
    ServerPlayer breaker = BlockBreaker.CURRENT.get();
    if (breaker == null || amount <= 0) {
      return amount;
    }
    BlockDropsEvent event = NeoForge.EVENT_BUS.post(new BlockDropsEvent(level, pos, level.getBlockState(pos), new ArrayList<>(), breaker, amount));
    return event.isCanceled() ? 0 : event.getDroppedExperience();
  }
}
