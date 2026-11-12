package slimeknights.neo.neoforge.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * Emulation of NeoForge's FluidStack: a fluid with an amount and data components.
 * Amounts are in millibuckets, like NeoForge. (Fabric transfer API uses droplets, 81 per mB; convert at that boundary.)
 */
public final class FluidStack {
  public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

  public static final MapCodec<FluidStack> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("id").forGetter(FluidStack::getFluidHolder),
    ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStack::getAmount),
    DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(stack -> stack.components.asPatch())
  ).apply(i, FluidStack::new));

  public static final Codec<FluidStack> CODEC = MAP_CODEC.codec();
  public static final Codec<FluidStack> OPTIONAL_CODEC = Codec.optionalField("fluid_empty_marker", CODEC, false)
    .xmap(opt -> opt.orElse(EMPTY), stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack)).codec();

  public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> STREAM_CODEC = StreamCodec.composite(
    ByteBufCodecs.holderRegistry(Registries.FLUID), FluidStack::getFluidHolder,
    ByteBufCodecs.VAR_INT, FluidStack::getAmount,
    DataComponentPatch.STREAM_CODEC, stack -> stack.components.asPatch(),
    FluidStack::new);

  public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> OPTIONAL_STREAM_CODEC = new StreamCodec<>() {
    @Override
    public FluidStack decode(RegistryFriendlyByteBuf buf) {
      int amount = buf.readVarInt();
      return amount <= 0 ? EMPTY : new FluidStack(ByteBufCodecs.holderRegistry(Registries.FLUID).decode(buf), amount, DataComponentPatch.STREAM_CODEC.decode(buf));
    }

    @Override
    public void encode(RegistryFriendlyByteBuf buf, FluidStack stack) {
      if (stack.isEmpty()) {
        buf.writeVarInt(0);
      } else {
        buf.writeVarInt(stack.getAmount());
        ByteBufCodecs.holderRegistry(Registries.FLUID).encode(buf, stack.getFluidHolder());
        DataComponentPatch.STREAM_CODEC.encode(buf, stack.components.asPatch());
      }
    }
  };

  private final Holder<Fluid> fluid;
  private int amount;
  private final PatchedDataComponentMap components;

  public FluidStack(Fluid fluid, int amount) {
    this(BuiltInRegistries.FLUID.wrapAsHolder(fluid), amount, DataComponentPatch.EMPTY);
  }

  public FluidStack(Holder<Fluid> fluid, int amount) {
    this(fluid, amount, DataComponentPatch.EMPTY);
  }

  public FluidStack(Holder<Fluid> fluid, int amount, DataComponentPatch patch) {
    this.fluid = fluid;
    this.amount = amount;
    this.components = PatchedDataComponentMap.fromPatch(net.minecraft.core.component.DataComponentMap.EMPTY, patch);
  }

  public boolean isEmpty() {
    return fluid.value() == Fluids.EMPTY || amount <= 0;
  }

  public Fluid getFluid() {
    return isEmpty() ? Fluids.EMPTY : fluid.value();
  }

  public Holder<Fluid> getFluidHolder() {
    return fluid;
  }

  public int getAmount() {
    return isEmpty() ? 0 : amount;
  }

  public void setAmount(int amount) {
    this.amount = amount;
  }

  public void grow(int amount) {
    this.amount += amount;
  }

  public void shrink(int amount) {
    this.amount -= amount;
  }

  public FluidStack copy() {
    return new FluidStack(fluid, amount, components.asPatch());
  }

  public FluidStack copyWithAmount(int amount) {
    return new FluidStack(fluid, amount, components.asPatch());
  }

  public boolean is(Fluid other) {
    return fluid.value() == other;
  }

  public boolean is(TagKey<Fluid> tag) {
    return fluid.is(tag);
  }

  public boolean is(Holder<Fluid> other) {
    return fluid.is(other);
  }

  // components
  public boolean isComponentsPatchEmpty() {
    return components.asPatch().isEmpty();
  }


  public DataComponentGetter getComponents() {
    return components;
  }

  public DataComponentPatch getComponentsPatch() {
    return components.asPatch();
  }

  public boolean has(DataComponentType<?> type) {
    return components.has(type);
  }

  @Nullable
  public <T> T get(DataComponentType<? extends T> type) {
    return components.get(type);
  }

  public <T> T getOrDefault(DataComponentType<? extends T> type, T fallback) {
    return components.getOrDefault(type, fallback);
  }

  @Nullable
  public <T> T set(DataComponentType<? super T> type, @Nullable T value) {
    return components.set((DataComponentType<T>) type, value);
  }

  @Nullable
  public <T> T remove(DataComponentType<? extends T> type) {
    return components.remove(type);
  }

  public net.minecraft.network.chat.Component getHoverName() {
    String key = getDescriptionId();
    // vanilla fluids have no fluid.* translation, their block has the name
    if (!net.minecraft.locale.Language.getInstance().has(key)) {
      net.minecraft.world.level.block.Block block = fluid.value().defaultFluidState().createLegacyBlock().getBlock();
      if (block != net.minecraft.world.level.block.Blocks.AIR) {
        return block.getName();
      }
    }
    return net.minecraft.network.chat.Component.translatable(key);
  }

  public String getDescriptionId() {
    net.minecraft.resources.Identifier id = BuiltInRegistries.FLUID.getKey(fluid.value());
    return "fluid." + id.getNamespace() + "." + id.getPath().replace('/', '.');
  }

  /** Same fluid and same components, ignoring amount */
  public static boolean isSameFluid(FluidStack a, FluidStack b) {
    return a.getFluid() == b.getFluid();
  }

  public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) {
    if (a == b) {
      return true;
    }
    return a.is(b.getFluid()) && Objects.equals(a.components, b.components);
  }

  public boolean isSameFluidSameComponents(FluidStack other) {
    return isSameFluidSameComponents(this, other);
  }

  @Override
  public boolean equals(Object obj) {
    return obj instanceof FluidStack other && amount == other.amount && isSameFluidSameComponents(this, other);
  }

  @Override
  public int hashCode() {
    return Objects.hash(fluid.value(), amount, components);
  }

  @Override
  public String toString() {
    return amount + " " + BuiltInRegistries.FLUID.getKey(fluid.value());
  }
}
