package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.tconstruct.tools.modifiers.ModifierLootProcessor;

import java.util.function.Consumer;

/** Stand-in for NeoForge global loot modifiers: lets the tool modifiers process the loot of every table roll. */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
  /** Nested rolls (loot tables inside loot tables) must not process twice, only the outermost one counts */
  @org.spongepowered.asm.mixin.Unique
  private static final ThreadLocal<Boolean> tconstruct$active = ThreadLocal.withInitial(() -> false);

  @WrapMethod(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
  private void tconstruct$processLoot(LootContext context, Consumer<ItemStack> output, Operation<Void> original) {
    if (tconstruct$active.get()) {
      original.call(context, output);
      return;
    }
    tconstruct$active.set(true);
    try {
      ObjectArrayList<ItemStack> loot = new ObjectArrayList<>();
      original.call(context, (Consumer<ItemStack>) loot::add);
      ModifierLootProcessor.apply(loot, context);
      slimeknights.mantle.loot.LootModifierManager.INSTANCE.apply(loot, context);
      for (ItemStack stack : loot) {
        output.accept(stack);
      }
    } finally {
      tconstruct$active.set(false);
    }
  }
}
