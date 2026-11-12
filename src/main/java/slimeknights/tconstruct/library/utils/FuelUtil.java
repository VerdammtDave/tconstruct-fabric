package slimeknights.tconstruct.library.utils;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import java.util.Optional;

/** Burn time of solid fuels, read from the cooking fuel component like the vanilla furnace does */
public final class FuelUtil {
  private FuelUtil() {}

  /** Gets the burn time of the stack in ticks, 0 if it is no fuel or the level is not a server level */
  public static int burnTime(Level level, ItemStack stack) {
    if (stack.isEmpty() || !(level instanceof ServerLevel server)) {
      return 0;
    }
    LootContext context = new LootContext.Builder(new LootParams.Builder(server).create(LootContextParamSets.EMPTY)).create(Optional.empty());
    return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
  }
}
