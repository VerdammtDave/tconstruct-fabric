package slimeknights.mantle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.List;

/** Client only lookup of the items in a tag, kept in its own class so servers never load the client classes */
public final class ClientTagLookup {
  private ClientTagLookup() {}

  /** Gets all items of a tag from the registries of the current level */
  public static List<Item> items(TagKey<Item> key) {
    HolderLookup.RegistryLookup<Item> lookup = Minecraft.getInstance().level != null
      ? Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.ITEM)
      : BuiltInRegistries.ITEM;
    return lookup.get(key).map(set -> set.stream().map(holder -> holder.value()).toList()).orElse(List.of());
  }
}
