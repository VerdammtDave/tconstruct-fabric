package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.world.block.StickySlimeBlock;

/** Makes the Tinkers slime blocks sticky for pistons, vanilla hardcodes slime and honey */
@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
  @ModifyReturnValue(method = "isSticky", at = @At("RETURN"))
  private static boolean tconstruct$sticky(boolean original, BlockState state) {
    return original || state.getBlock() instanceof StickySlimeBlock;
  }

  @ModifyReturnValue(method = "canStickToEachOther", at = @At("RETURN"))
  private static boolean tconstruct$canStick(boolean original, BlockState first, BlockState second) {
    boolean firstSticky = first.getBlock() instanceof StickySlimeBlock;
    boolean secondSticky = second.getBlock() instanceof StickySlimeBlock;
    if (!firstSticky && !secondSticky) {
      return original;
    }
    // both have to agree if both are ours, otherwise the one that is ours decides, honey never sticks to our slime
    boolean result = true;
    if (firstSticky) {
      result = ((StickySlimeBlock) first.getBlock()).canStickTo(first, second);
    }
    if (secondSticky) {
      result &= ((StickySlimeBlock) second.getBlock()).canStickTo(second, first);
    }
    return result;
  }
}
