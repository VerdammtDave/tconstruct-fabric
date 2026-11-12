package slimeknights.neo.neoforge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Emulation of NeoForge's DeferredHolder: a lazily bound reference that is filled when the owning DeferredRegister
 * registers. Like in NeoForge it is a vanilla {@link Holder} (it extends {@link Holder.Reference}, which is the one
 * permitted extendable holder class), so it can be passed anywhere a Holder is expected. All value dependent queries
 * are delegated to the real holder once the registry entry exists.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class DeferredHolder<R, T extends R> extends Holder.Reference<R> implements Supplier<T> {
  private static final HolderOwner<?> OWNER = new HolderOwner<>() {};

  private Holder.Reference<R> real;

  protected DeferredHolder(ResourceKey<R> key) {
    super(Type.STAND_ALONE, (HolderOwner<R>) OWNER, key, null);
  }

  public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) {
    return new DeferredHolder<>(key);
  }

  public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends net.minecraft.core.Registry<R>> registry, Identifier id) {
    return new DeferredHolder<>(ResourceKey.create((ResourceKey) registry, id));
  }

  /** Called by the register once the value is in the registry */
  void bind(Holder<R> holder) {
    if (holder instanceof Holder.Reference<R> reference) {
      this.real = reference;
    }
  }

  public ResourceKey<R> getKey() {
    return key();
  }

  public Identifier getId() {
    return key().identifier();
  }

  /** The vanilla holder backing this reference (itself, but guaranteed to answer from the registry). */
  public Holder<R> holder() {
    return this;
  }

  private Holder.Reference<R> real() {
    if (real == null) {
      throw new IllegalStateException("Trying to access unbound value: " + key());
    }
    return real;
  }

  @Override
  public T get() {
    return (T) value();
  }

  @Override
  public R value() {
    return real().value();
  }

  @Override
  public boolean isBound() {
    return real != null && real.isBound();
  }

  @Override
  public boolean areComponentsBound() {
    return real != null && real.areComponentsBound();
  }

  @Override
  public boolean is(TagKey<R> tag) {
    return real != null && real.is(tag);
  }

  @Override
  public Stream<TagKey<R>> tags() {
    return real == null ? Stream.empty() : real.tags();
  }

  @Override
  public DataComponentMap components() {
    return real().components();
  }

  @Override
  public boolean canSerializeIn(HolderOwner<R> owner) {
    return true;
  }

  @Override
  public boolean equals(Object obj) {
    return obj instanceof Holder.Reference<?> other && other.key().equals(key());
  }

  @Override
  public int hashCode() {
    return key().hashCode();
  }

  @Override
  public String toString() {
    return "DeferredHolder{" + key() + "}";
  }
}
