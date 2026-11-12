package slimeknights.tconstruct.tools.modifiers.loot;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.tconstruct.tools.modifiers.traits.skull.ChrysophiliteModifier;

import java.util.Set;

/** Condition to check if the enemy has the chrysophilite modifier */
public class ChrysophiliteLootCondition implements slimeknights.mantle.loot.SimpleLootCondition {
  public static final ChrysophiliteLootCondition INSTANCE = new ChrysophiliteLootCondition();

  private ChrysophiliteLootCondition() {}

  @Override
  public boolean test(LootContext context) {
    return ChrysophiliteModifier.getTotalGold(context.getOptional(LootContextParams.THIS_ENTITY)) > 0;
  }

  @Override
  public Set<ContextKey<?>> getRequiredParams() {
    return ImmutableSet.of(LootContextParams.THIS_ENTITY);
  }

  public static final MapCodec<ChrysophiliteLootCondition> CODEC = MapCodec.unit(ChrysophiliteLootCondition.INSTANCE);

  @Override
  public MapCodec<? extends LootItemCondition> codec() {
    return CODEC;
  }
}
