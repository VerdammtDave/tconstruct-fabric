package slimeknights.neo.neoforge.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/** Replacement for the static create methods of vanilla's tag classes that were removed in newer versions. */
public final class TagFactory {
  private TagFactory() {}

  public static TagKey<Item> item(Identifier name) {
    return TagKey.create(Registries.ITEM, name);
  }

  public static TagKey<Block> block(Identifier name) {
    return TagKey.create(Registries.BLOCK, name);
  }

  public static TagKey<EntityType<?>> entityType(Identifier name) {
    return TagKey.create(Registries.ENTITY_TYPE, name);
  }

  public static TagKey<Fluid> fluid(Identifier name) {
    return TagKey.create(Registries.FLUID, name);
  }
}
