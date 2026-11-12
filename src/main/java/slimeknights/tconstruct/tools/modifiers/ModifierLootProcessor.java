package slimeknights.tconstruct.tools.modifiers;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.helper.ModifierLootingHandler;
import slimeknights.tconstruct.library.tools.nbt.DummyToolStack;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.List;

/**
 * Replacement for the NeoForge global loot modifier {@code tconstruct:modifier_hook}: runs the process loot hook of the modifiers
 * of the tool (or projectile) responsible for a loot roll. Called from the LootTable mixin, since Fabric has no global loot modifiers.
 */
public final class ModifierLootProcessor {
  private ModifierLootProcessor() {}

  /** Applies the process loot hooks to the generated loot, the list is modified in place. */
  public static void apply(List<ItemStack> generatedLoot, LootContext context) {
    // same condition as BlockOrEntityCondition
    if (!context.hasParameter(LootContextParams.THIS_ENTITY) && !context.hasParameter(LootContextParams.BLOCK_STATE)) {
      return;
    }
    // tool is for harvest
    ItemStack stack = context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool0 ? tool0 : null;

    // if null, try killer entity
    if (stack == null) {
      // if this loot is due to a projectile fired by one of our tools, then use that projectile as the loot source
      if (context.getOptional(LootContextParams.DIRECT_ATTACKING_ENTITY) instanceof Projectile projectile) {
        ModifierNBT modifiers = EntityModifierCapability.getOrEmpty(projectile);
        if (!modifiers.isEmpty()) {
          ModDataNBT persistentData = PersistentDataCapability.CAPABILITY.getCapability(projectile, null);
          if (persistentData == null) {
            persistentData = new ModDataNBT();
          }
          IToolStackView dummyTool = new DummyToolStack(Items.AIR, modifiers, persistentData);
          for (ModifierEntry entry : modifiers) {
            entry.getHook(ModifierHooks.PROCESS_LOOT).processLoot(dummyTool, entry, generatedLoot, context);
          }
        }
        // don't run the held item hook for projectiles
        return;
      }

      // melee damage source with a living attacker, explosions and the like do not count
      DamageSource damageSource = context.getOptional(LootContextParams.DAMAGE_SOURCE);
      if (damageSource != null && damageSource.is(TinkerTags.DamageTypes.LOOT_MODIFIER_WHITELIST)
          && context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity living) {
        stack = living.getItemBySlot(ModifierLootingHandler.getLootingSlot(living));
      }
    }
    if (stack != null && stack.is(TinkerTags.Items.LOOT_CAPABLE_TOOL)) {
      ToolStack tool = ToolStack.from(stack);
      if (!tool.isBroken()) {
        for (ModifierEntry entry : tool.getModifierList()) {
          entry.getHook(ModifierHooks.PROCESS_LOOT).processLoot(tool, entry, generatedLoot, context);
        }
      }
    }
  }
}
