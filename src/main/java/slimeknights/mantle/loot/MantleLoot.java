package slimeknights.mantle.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.mantle.Mantle;

import java.util.Optional;
import java.util.Set;

/** Loot condition types that Mantle adds, used by the loot modifier JSON files */
public final class MantleLoot {
  private MantleLoot() {}

  /** Block state condition using a block tag */
  public record BlockTagCondition(TagKey<Block> tag, Optional<StatePropertiesPredicate> properties) implements slimeknights.mantle.loot.SimpleLootCondition {
    public static final MapCodec<BlockTagCondition> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      TagKey.codec(Registries.BLOCK).fieldOf("tag").forGetter(BlockTagCondition::tag),
      StatePropertiesPredicate.CODEC.optionalFieldOf("properties").forGetter(BlockTagCondition::properties)
    ).apply(inst, BlockTagCondition::new));

    @Override
    public boolean test(LootContext context) {
      BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
      return state != null && state.is(tag) && properties.map(p -> p.matches(state)).orElse(true);
    }

    @Override
    public Set<ContextKey<?>> getRequiredParams() {
      return Set.of(LootContextParams.BLOCK_STATE);
    }

    @Override
    public MapCodec<BlockTagCondition> codec() {
      return CODEC;
    }
  }

  /** Passes if every required parameter of the context set is present */
  public record HasContextSetCondition(ContextKeySet set) implements slimeknights.mantle.loot.SimpleLootCondition {
    public static final MapCodec<HasContextSetCondition> CODEC = LootContextParamSets.CODEC.fieldOf("set").xmap(HasContextSetCondition::new, HasContextSetCondition::set);

    @Override
    public boolean test(LootContext context) {
      for (ContextKey<?> key : set.required()) {
        if (!context.hasParameter(key)) {
          return false;
        }
      }
      return true;
    }

    @Override
    public MapCodec<HasContextSetCondition> codec() {
      return CODEC;
    }
  }

  /** Passes if the entity of the loot context is of an entity type in the tag */
  public record EntityTypeTagCondition(TagKey<net.minecraft.world.entity.EntityType<?>> tag) implements slimeknights.mantle.loot.SimpleLootCondition {
    public static final MapCodec<EntityTypeTagCondition> CODEC = TagKey.codec(Registries.ENTITY_TYPE).fieldOf("tag").xmap(EntityTypeTagCondition::new, EntityTypeTagCondition::tag);

    @Override
    public boolean test(LootContext context) {
      return context.getOptional(LootContextParams.THIS_ENTITY) instanceof net.minecraft.world.entity.Entity entity && entity.is(tag);
    }

    @Override
    public Set<ContextKey<?>> getRequiredParams() {
      return Set.of(LootContextParams.THIS_ENTITY);
    }

    @Override
    public MapCodec<EntityTypeTagCondition> codec() {
      return CODEC;
    }
  }

  /** Registers the condition types, call before the registries freeze */
  public static void init() {
    Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Mantle.getResource("block_tag"), BlockTagCondition.CODEC);
    Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Mantle.getResource("has_context_set"), HasContextSetCondition.CODEC);
    Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Mantle.getResource("entity_type_tag"), EntityTypeTagCondition.CODEC);
    LootModifierManager.init();
  }
}
