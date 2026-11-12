package slimeknights.neo.neoforge.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** The few common tags used by the ported code, in the "c" namespace like NeoForge and Fabric. */
public final class Tags {
  private Tags() {}

  public static final class Items {
    public static final TagKey<Item> RODS_WOODEN = tag("rods/wooden");
    public static final TagKey<Item> INGOTS = tag("ingots");
    public static final TagKey<Item> NUGGETS = tag("nuggets");
    public static final TagKey<Item> GEMS = tag("gems");

    private Items() {}

    private static TagKey<Item> tag(String name) {
      return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name));
    }
  }
}
