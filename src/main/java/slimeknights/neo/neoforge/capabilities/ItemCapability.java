package slimeknights.neo.neoforge.capabilities;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Emulation of NeoForge's item capabilities, providers are registered per item. */
public final class ItemCapability<T, C> {
  private static final Map<Identifier, ItemCapability<?, ?>> ALL = new HashMap<>();

  private final Identifier name;
  private final Class<T> typeClass;
  private final Map<Item, List<ICapabilityProvider<ItemStack, C, T>>> providers = new HashMap<>();

  private ItemCapability(Identifier name, Class<T> typeClass) {
    this.name = name;
    this.typeClass = typeClass;
  }

  @SuppressWarnings("unchecked")
  public static synchronized <T, C> ItemCapability<T, C> create(Identifier name, Class<T> typeClass, Class<C> contextClass) {
    return (ItemCapability<T, C>) ALL.computeIfAbsent(name, n -> new ItemCapability<>(n, typeClass));
  }

  public static <T> ItemCapability<T, Void> createVoid(Identifier name, Class<T> typeClass) {
    return create(name, typeClass, Void.class);
  }

  public Identifier name() {
    return name;
  }

  public Class<T> typeClass() {
    return typeClass;
  }

  void register(Item item, ICapabilityProvider<ItemStack, C, T> provider) {
    providers.computeIfAbsent(item, i -> new ArrayList<>()).add(provider);
  }

  @Nullable
  public T getCapability(ItemStack stack, @Nullable C context) {
    List<ICapabilityProvider<ItemStack, C, T>> list = providers.get(stack.getItem());
    if (list == null) {
      return null;
    }
    for (ICapabilityProvider<ItemStack, C, T> provider : list) {
      T result = provider.getCapability(stack, context);
      if (result != null) {
        return result;
      }
    }
    return null;
  }
}
