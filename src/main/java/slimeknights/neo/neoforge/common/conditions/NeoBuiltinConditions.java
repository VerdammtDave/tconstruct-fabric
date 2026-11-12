package slimeknights.neo.neoforge.common.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import slimeknights.neo.neoforge.registries.NeoForgeRegistries;

import java.util.List;

/** The condition types NeoForge ships itself (neoforge:and, neoforge:or, ...). Registered once at startup. */
public final class NeoBuiltinConditions {
  private static boolean done = false;

  private NeoBuiltinConditions() {}

  public record ModLoaded(String modid) implements ICondition {
    public static final MapCodec<ModLoaded> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("modid").forGetter(ModLoaded::modid)).apply(i, ModLoaded::new));

    @Override public boolean test(IContext context) { return FabricLoader.getInstance().isModLoaded(modid); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
  }

  public record And(List<ICondition> values) implements ICondition {
    public static final MapCodec<And> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ICondition.LIST_CODEC.fieldOf("values").forGetter(And::values)).apply(i, And::new));

    @Override public boolean test(IContext context) { return values.stream().allMatch(c -> c.test(context)); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
  }

  public record Or(List<ICondition> values) implements ICondition {
    public static final MapCodec<Or> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ICondition.LIST_CODEC.fieldOf("values").forGetter(Or::values)).apply(i, Or::new));

    @Override public boolean test(IContext context) { return values.stream().anyMatch(c -> c.test(context)); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
  }

  public record Not(ICondition value) implements ICondition {
    public static final MapCodec<Not> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ICondition.CODEC.fieldOf("value").forGetter(Not::value)).apply(i, Not::new));

    @Override public boolean test(IContext context) { return !value.test(context); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
  }

  /** Registers the built-in types in the shim registry. Does not bridge to Fabric, since Fabric has its own equivalents. */
  public static synchronized void register() {
    if (done) {
      return;
    }
    done = true;
    Registry<MapCodec<? extends ICondition>> registry = NeoForgeRegistries.CONDITION_SERIALIZERS;
    add(registry, "always", AlwaysCondition.CODEC);
    add(registry, "never", NeverCondition.CODEC);
    add(registry, "mod_loaded", ModLoaded.CODEC);
    add(registry, "and", And.CODEC);
    add(registry, "or", Or.CODEC);
    add(registry, "not", Not.CODEC);
  }

  private static void add(Registry<MapCodec<? extends ICondition>> registry, String name, MapCodec<? extends ICondition> codec) {
    Registry.register(registry, Identifier.fromNamespaceAndPath("neoforge", name), codec);
  }
}
