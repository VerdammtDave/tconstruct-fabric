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

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Burn time of solid fuels, read from the cooking fuel component like the vanilla furnace does */
public final class FuelUtil {
  private FuelUtil() {}

  /** Burn times the server sent to this client, clients cannot resolve the loot style providers themselves */
  private static volatile Map<Identifier,Integer> clientTimes = Map.of();

  /** Replaces the burn times known to the client */
  public static void setClientTimes(Map<Identifier,Integer> times) {
    clientTimes = Map.copyOf(times);
  }

  /** Drops the burn times of the old connection */
  public static void clearClientTimes() {
    clientTimes = Map.of();
  }

  /** Burn times of every item that is a fuel in the given level, to send them to clients */
  public static Map<Identifier,Integer> collectTimes(ServerLevel level) {
    Map<Identifier,Integer> times = new HashMap<>();
    BuiltInRegistries.ITEM.entrySet().forEach(entry -> {
      int time = burnTime(level, new ItemStack(entry.getValue()));
      if (time > 0) {
        times.put(entry.getKey().identifier(), time);
      }
    });
    return times;
  }

  /** Gets the burn time of the stack in ticks, 0 if it is no fuel. Client levels use the times sent by the server, ignoring stack specific overrides */
  public static int burnTime(Level level, ItemStack stack) {
    if (stack.isEmpty() || level == null) {
      return 0;
    }
    if (!(level instanceof ServerLevel server)) {
      return level.isClientSide() ? clientTimes.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()), 0) : 0;
    }
    LootContext context = new LootContext.Builder(new LootParams.Builder(server).create(LootContextParamSets.EMPTY)).create(Optional.empty());
    return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
  }
}
