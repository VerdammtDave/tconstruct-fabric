package slimeknights.tconstruct.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

/** Access to the valid blocks of a block entity type */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {
  @Accessor("validBlocks")
  Set<Block> tconstruct$getValidBlocks();

  @Mutable
  @Accessor("validBlocks")
  void tconstruct$setValidBlocks(Set<Block> blocks);
}
