package slimeknights.neo.neoforge.common.conditions;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.Collections;

/** Exposes registered {@link ICondition} types to Fabric's resource condition system, so vanilla loaded data can use them. */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class ConditionBridge {
  private ConditionBridge() {}

  /** Registers the condition codec as a Fabric resource condition with the same id */
  public static void register(Identifier id, MapCodec<? extends ICondition> codec) {
    ResourceConditionType<?>[] holder = new ResourceConditionType<?>[1];
    MapCodec<Bridged> bridgedCodec = ((MapCodec<ICondition>) codec).xmap(c -> new Bridged(c, holder), Bridged::inner);
    holder[0] = ResourceConditionType.create(id, bridgedCodec);
    ResourceConditions.register(holder[0]);
  }

  /** A condition that is evaluated against registry tags available at data load time */
  /** Stand-in for the contents of a tag that is populated but not bound yet; it only tells conditions that the tag is not empty */
  public static final class UnboundTag<T> extends java.util.AbstractList<Holder<T>> {
    @Override
    public Holder<T> get(int index) {
      throw new IndexOutOfBoundsException("tag contents are not available while the registries load");
    }

    @Override
    public int size() {
      return 1;
    }

    @Override
    public boolean contains(Object o) {
      return true;
    }

    @Override
    public java.util.Iterator<Holder<T>> iterator() {
      return java.util.Collections.emptyIterator();
    }
  }

  public static IContext contextOf(net.minecraft.core.HolderGetter.Provider lookup) {
    return new IContext(lookup);
  }

  public record Bridged(ICondition inner, ResourceConditionType<?>[] type) implements ResourceCondition {
    @Override
    public ResourceConditionType<?> getType() {
      return type[0];
    }

    @Override
    public boolean test(net.minecraft.core.HolderGetter.Provider lookup) {
      return inner.test(contextOf(lookup));
    }
  }

  private record IContext(net.minecraft.core.HolderGetter.Provider lookup) implements ICondition.IContext {
    @Override
    public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
      HolderGetter<T> getter = lookup.<T>lookup(key.registry()).orElse(null);
      if (getter == null) {
        return Collections.emptyList();
      }
      java.util.Optional<net.minecraft.core.HolderSet.Named<T>> set = getter.get(key);
      if (set.isEmpty()) {
        return Collections.emptyList();
      }
      try {
        return set.get().stream().toList();
      } catch (IllegalStateException e) {
        // while the registries load the tags are not bound yet, ask Fabric's own tag population check, which reads the tag files
        boolean populated = net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions.tagsPopulated(key.registry(), key).test(lookup);
        return populated ? new UnboundTag<T>() : Collections.emptyList();
      }
    }
  }
}
