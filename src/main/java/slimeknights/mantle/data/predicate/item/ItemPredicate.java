package slimeknights.mantle.data.predicate.item;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.data.predicate.RegistryPredicateRegistry;
import slimeknights.mantle.util.RegistryHelper;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Simple serializable item predicate */
public interface ItemPredicate extends IJsonPredicate<Item> {
  /** Predicate that matches all items */
  ItemPredicate ANY = simple(item -> true);
  /** Predicate that matches no items */
  ItemPredicate NONE = simple(item -> false);
  /** Loader for item predicates */
  RegistryPredicateRegistry<Item,Item> LOADER = new RegistryPredicateRegistry<>("Item Predicate", ANY, NONE, Loadables.ITEM, Function.identity(), "items", Loadables.ITEM_TAG, RegistryHelper::contains);

  @Override
  default IJsonPredicate<Item> inverted() {
    return LOADER.invert(this);
  }

  /** Creates a new predicate singleton */
  static ItemPredicate simple(Predicate<Item> predicate) {
    return SingletonLoader.singleton(loader -> new ItemPredicate() {
      @Override
      public boolean matches(Item item) {
        return predicate.test(item);
      }

      @Override
      public RecordLoadable<? extends ItemPredicate> getLoader() {
        return loader;
      }
    });
  }

  /** Predicate matching any items with a remainder after crafting. */
  @SuppressWarnings("deprecation")
  ItemPredicate HAS_CONTAINER = simple(item -> item.getCraftingRemainder() != null);
  /** Registers builtin singleton predicates for serialization. */
  @SuppressWarnings("unused")
  boolean REGISTER_BUILTINS = registerBuiltins();

  /** Registers builtin singleton predicates for serialization. */
  static boolean registerBuiltins() {
    LOADER.register(Mantle.getResource("has_container"), HAS_CONTAINER.getLoader());
    return true;
  }


  /* Helper methods */

  /** Creates an item set predicate */
  static IJsonPredicate<Item> set(Item... items) {
    return LOADER.setOf(items);
  }

  /** Creates a tag predicate */
  static IJsonPredicate<Item> tag(TagKey<Item> tag) {
    return LOADER.tag(tag);
  }

  /** Creates an and predicate */
  @SafeVarargs
  static IJsonPredicate<Item> and(IJsonPredicate<Item>... predicates) {
    return LOADER.and(List.of(predicates));
  }

  /** Creates an or predicate */
  @SafeVarargs
  static IJsonPredicate<Item> or(IJsonPredicate<Item>... predicates) {
    return LOADER.or(List.of(predicates));
  }
}
