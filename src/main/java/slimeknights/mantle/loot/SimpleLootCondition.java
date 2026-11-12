package slimeknights.mantle.loot;

import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;

/**
 * Base for our loot conditions. Minecraft 26.4 added constantValue and moved the context checks to LootContextUser,
 * this keeps the conditions short: override getRequiredParams only if the condition reads context values.
 */
public interface SimpleLootCondition extends LootItemCondition, LootContextUser {
  @Override
  default Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context) {
    return null;
  }

  @Override
  default Set<ContextKey<?>> getRequiredParams() {
    return Set.of();
  }
}
