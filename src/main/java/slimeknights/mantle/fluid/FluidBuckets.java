package slimeknights.mantle.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

/** Minecraft 26.4 returns the bucket of a fluid as registry key, this resolves it to the item */
public final class FluidBuckets {
  private FluidBuckets() {}

  /** Gets the bucket item of the fluid, air if it has none */
  public static Item get(Fluid fluid) {
    ResourceKey<Item> key = fluid.getBucket();
    if (key == null) {
      return Items.AIR;
    }
    return BuiltInRegistries.ITEM.getValue(key);
  }
}
